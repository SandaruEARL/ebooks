// Imports public domain book details from Gutendex into the books table.
package main

import (
	"context"
	"crypto/sha1"
	"encoding/json"
	"flag"
	"fmt"
	"io"
	"log"
	"math/rand"
	"net/http"
	neturl "net/url"
	"os"
	"path/filepath"
	"strconv"
	"strings"
	"time"

	"github.com/jackc/pgx/v5"
)

type page struct {
	Next    string `json:"next"`
	Results []book `json:"results"`
}

type book struct {
	ID      int64  `json:"id"`
	Title   string `json:"title"`
	Authors []struct {
		Name string `json:"name"`
	} `json:"authors"`
	Languages []string          `json:"languages"`
	Summaries []string          `json:"summaries"`
	Formats   map[string]string `json:"formats"`
}

const upsert = `
INSERT INTO books (gutenberg_id, title, author, language, description, epub_url, cover_url, category)
VALUES ($1, $2, $3, $4, NULLIF($5, ''), $6, NULLIF($7, ''), $8)
ON CONFLICT (gutenberg_id) DO UPDATE SET
  title = EXCLUDED.title, author = EXCLUDED.author, language = EXCLUDED.language,
  description = EXCLUDED.description, epub_url = EXCLUDED.epub_url,
  cover_url = EXCLUDED.cover_url,
  category = COALESCE(books.category, EXCLUDED.category)`

// categories maps the category name stored in the DB to the Gutenberg
// subject / bookshelf phrases that are searched for it. Edit freely.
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

const (
	cacheDir    = ".cache"
	maxAttempts = 8
)

func main() {
	limit := flag.Int("limit", 40, "maximum number of books to import per category")
	only := flag.String("category", "", "import only this category (default: all)")
	fresh := flag.Bool("fresh", false, "ignore the on-disk page cache")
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

	client := &http.Client{Timeout: 60 * time.Second}
	found := false

	for _, c := range categories {
		if *only != "" && c.name != *only {
			continue
		}
		found = true
		saved := 0
		for _, topic := range c.topics {
			if saved >= *limit {
				break
			}
			saved += importTopic(ctx, db, client, c.name, topic, *limit-saved, *fresh)
		}
		log.Printf("category %q: saved %d books", c.name, saved)
	}
	if !found {
		log.Fatalf("unknown category %q", *only)
	}
}

// importTopic saves up to remaining books for one search phrase and returns how many it saved.
func importTopic(ctx context.Context, db *pgx.Conn, client *http.Client, category, topic string, remaining int, fresh bool) int {
	next := "https://gutendex.com/books/?languages=en&copyright=false&topic=" + neturl.QueryEscape(topic)
	saved := 0

	for pages := 0; next != "" && saved < remaining && pages < 10; pages++ {
		p, cached, err := fetchWithRetry(ctx, client, next, fresh)
		if err != nil {
			log.Printf("fetch topic %q: %v (skipping)", topic, err)
			break
		}
		for _, b := range p.Results {
			if saved >= remaining {
				break
			}
			epub := b.Formats["application/epub+zip"]
			if epub == "" || len(b.Languages) == 0 {
				continue
			}
			_, err := db.Exec(ctx, upsert, b.ID, b.Title, author(b), b.Languages[0],
				strings.Join(b.Summaries, "\n"), epub, b.Formats["image/jpeg"], category)
			if err != nil {
				log.Fatalf("save book %d: %v", b.ID, err)
			}
			saved++
		}
		log.Printf("%s / %s: %d saved", category, topic, saved)
		next = p.Next
		if !cached {
			time.Sleep(2 * time.Second) // be polite to the free service
		}
	}
	return saved
}

// fetchWithRetry returns the page, whether it came from the disk cache, and any error.
// Retries 429/5xx/network errors with exponential backoff + jitter, honoring Retry-After.
func fetchWithRetry(ctx context.Context, client *http.Client, url string, fresh bool) (page, bool, error) {
	var p page
	path := filepath.Join(cacheDir, fmt.Sprintf("%x.json", sha1.Sum([]byte(url))))

	if !fresh {
		if b, err := os.ReadFile(path); err == nil && json.Unmarshal(b, &p) == nil {
			return p, true, nil
		}
	}
	_ = os.MkdirAll(cacheDir, 0o755)

	var lastErr error
	for attempt := 1; attempt <= maxAttempts; attempt++ {
		wait := time.Duration(1<<attempt) * time.Second // 2s, 4s, 8s ...
		if wait > 90*time.Second {
			wait = 90 * time.Second
		}
		wait += time.Duration(rand.Intn(1000)) * time.Millisecond

		req, err := http.NewRequestWithContext(ctx, http.MethodGet, url, nil)
		if err != nil {
			return p, false, err
		}
		req.Header.Set("User-Agent", "earlix-ebook-importer/1.0")

		res, err := client.Do(req)
		if err != nil {
			lastErr = err
		} else {
			body, rerr := io.ReadAll(res.Body)
			res.Body.Close()
			switch {
			case rerr != nil:
				lastErr = rerr
			case res.StatusCode == http.StatusOK:
				if err := json.Unmarshal(body, &p); err != nil {
					return p, false, err
				}
				_ = os.WriteFile(path, body, 0o644)
				return p, false, nil
			case res.StatusCode == http.StatusTooManyRequests || res.StatusCode >= 500:
				lastErr = fmt.Errorf("unexpected status %s", res.Status)
				if s, e := strconv.Atoi(res.Header.Get("Retry-After")); e == nil {
					wait = time.Duration(s) * time.Second
				}
			default:
				return p, false, fmt.Errorf("unexpected status %s", res.Status) // other 4xx: don't retry
			}
		}

		if attempt == maxAttempts {
			break
		}
		log.Printf("attempt %d/%d failed: %v (retry in %s)", attempt, maxAttempts, lastErr, wait.Round(time.Second))
		select {
		case <-time.After(wait):
		case <-ctx.Done():
			return p, false, ctx.Err()
		}
	}
	return p, false, lastErr
}

// author turns "Austen, Jane" into "Jane Austen".
func author(b book) string {
	if len(b.Authors) == 0 {
		return "Unknown"
	}
	parts := strings.Split(b.Authors[0].Name, ", ")
	if len(parts) == 2 {
		return parts[1] + " " + parts[0]
	}
	return b.Authors[0].Name
}