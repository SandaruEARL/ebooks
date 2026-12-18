// Imports public domain book details from the Project Gutenberg catalog CSV into the books table.
package main

import (
	"context"
	"encoding/csv"
	"flag"
	"fmt"
	"io"
	"log"
	"net/http"
	"os"
	"path/filepath"
	"regexp"
	"strconv"
	"strings"
	"time"

	"github.com/jackc/pgx/v5"
)

const (
	catalogURL  = "https://www.gutenberg.org/cache/epub/feeds/pg_catalog.csv"
	catalogFile = ".cache/pg_catalog.csv"
)

const upsert = `
INSERT INTO books (gutenberg_id, title, author, language, description, epub_url, cover_url, category)
VALUES ($1, $2, $3, $4, NULLIF($5, ''), $6, NULLIF($7, ''), $8)
ON CONFLICT (gutenberg_id) DO UPDATE SET
  title = EXCLUDED.title, author = EXCLUDED.author, language = EXCLUDED.language,
  description = EXCLUDED.description, epub_url = EXCLUDED.epub_url,
  cover_url = EXCLUDED.cover_url,
  category = COALESCE(books.category, EXCLUDED.category)`

// categories maps the category name stored in the DB to the Gutenberg
// subject / bookshelf phrases matched for it. Edit freely.
var categories = []struct {
	name   string
	topics []string
}{
	{"science", []string{"science"}},
	{"music", []string{"music"}},
	{"math", []string{"mathematics"}},
	{"programming", []string{"computer programming", "computers"}},
	{"animals", []string{"animals"}},
	{"astronomy", []string{"astronomy"}},
	{"universe", []string{"cosmology", "universe"}},
	{"cars", []string{"automobiles"}},
	{"bikes", []string{"bicycles", "motorcycles"}},
	{"sex education", []string{"sex"}},
	{"books", []string{"books and reading"}},
}

type row struct {
	id          int64
	title       string
	authors     string
	subjects    string
	bookshelves string
}

func main() {
	limit := flag.Int("limit", 40, "maximum number of books to import per category")
	only := flag.String("category", "", "import only this category (default: all)")
	fresh := flag.Bool("fresh", false, "re-download the catalog CSV")
	flag.Parse()

	dsn := os.Getenv("DATABASE_URL")
	if dsn == "" {
		dsn = "postgres://ebooks:ebooks@localhost:5432/ebooks" // local only
	}

	ctx := context.Background()
	db, err := pgx.Connect(ctx, dsn)
	if err != nil {
		log.Fatalf("database: %v", err)
	}
	defer db.Close(ctx)

	if err := ensureCatalog(*fresh); err != nil {
		log.Fatalf("catalog: %v", err)
	}
	rows, err := loadCatalog(catalogFile)
	if err != nil {
		log.Fatalf("read catalog: %v", err)
	}
	log.Printf("catalog: %d English text books", len(rows))

	found := false
	for _, c := range categories {
		if *only != "" && c.name != *only {
			continue
		}
		found = true

		var res []*regexp.Regexp
		for _, t := range c.topics {
			res = append(res, regexp.MustCompile(`(?i)\b`+regexp.QuoteMeta(t)+`\b`))
		}

		saved := 0
		for _, r := range rows {
			if saved >= *limit {
				break
			}
			if !matches(res, r) {
				continue
			}
			_, err := db.Exec(ctx, upsert, r.id, r.title, author(r.authors), "en", "",
				fmt.Sprintf("https://www.gutenberg.org/cache/epub/%d/pg%d.epub", r.id, r.id),
				fmt.Sprintf("https://www.gutenberg.org/cache/epub/%d/pg%d.cover.medium.jpg", r.id, r.id),
				c.name)
			if err != nil {
				log.Fatalf("save book %d: %v", r.id, err)
			}
			saved++
		}
		log.Printf("category %q: saved %d books", c.name, saved)
	}
	if !found {
		log.Fatalf("unknown category %q", *only)
	}
}

func matches(res []*regexp.Regexp, r row) bool {
	for _, re := range res {
		if re.MatchString(r.subjects) || re.MatchString(r.bookshelves) {
			return true
		}
	}
	return false
}

func ensureCatalog(fresh bool) error {
	if st, err := os.Stat(catalogFile); err == nil && !fresh && st.Size() > 0 {
		return nil
	}
	_ = os.MkdirAll(filepath.Dir(catalogFile), 0o755)
	log.Printf("downloading %s", catalogURL)

	client := &http.Client{Timeout: 10 * time.Minute}
	var lastErr error
	for attempt := 1; attempt <= 5; attempt++ {
		res, err := client.Get(catalogURL)
		if err == nil && res.StatusCode == http.StatusOK {
			tmp := catalogFile + ".tmp"
			f, ferr := os.Create(tmp)
			if ferr != nil {
				res.Body.Close()
				return ferr
			}
			_, cerr := io.Copy(f, res.Body)
			res.Body.Close()
			f.Close()
			if cerr == nil {
				return os.Rename(tmp, catalogFile)
			}
			lastErr = cerr
		} else if err != nil {
			lastErr = err
		} else {
			res.Body.Close()
			lastErr = fmt.Errorf("unexpected status %s", res.Status)
		}
		log.Printf("download attempt %d/5 failed: %v", attempt, lastErr)
		time.Sleep(time.Duration(attempt) * 5 * time.Second)
	}
	return lastErr
}

// loadCatalog returns English "Text" entries, in catalog order.
func loadCatalog(path string) ([]row, error) {
	f, err := os.Open(path)
	if err != nil {
		return nil, err
	}
	defer f.Close()

	r := csv.NewReader(f)
	r.LazyQuotes = true
	r.FieldsPerRecord = -1

	head, err := r.Read()
	if err != nil {
		return nil, err
	}
	col := map[string]int{}
	for i, h := range head {
		col[strings.TrimSpace(strings.TrimPrefix(h, "\ufeff"))] = i
	}
	get := func(rec []string, name string) string {
		if i, ok := col[name]; ok && i < len(rec) {
			return rec[i]
		}
		return ""
	}

	var out []row
	for {
		rec, err := r.Read()
		if err == io.EOF {
			break
		}
		if err != nil {
			continue
		}
		if get(rec, "Type") != "Text" || strings.TrimSpace(get(rec, "Language")) != "en" {
			continue
		}
		id, err := strconv.ParseInt(strings.TrimSpace(get(rec, "Text#")), 10, 64)
		if err != nil {
			continue
		}
		title := strings.TrimSpace(strings.ReplaceAll(get(rec, "Title"), "\n", " "))
		if title == "" {
			continue
		}
		out = append(out, row{
			id:          id,
			title:       title,
			authors:     get(rec, "Authors"),
			subjects:    get(rec, "Subjects"),
			bookshelves: get(rec, "Bookshelves"),
		})
	}
	return out, nil
}

// author turns "Austen, Jane, 1775-1817; Other, Person" into "Jane Austen".
func author(s string) string {
	first := strings.TrimSpace(strings.Split(s, ";")[0])
	if first == "" {
		return "Unknown"
	}
	parts := strings.Split(first, ", ")
	if len(parts) >= 2 {
		return strings.TrimSpace(parts[1]) + " " + strings.TrimSpace(parts[0])
	}
	return first
}