// Imports public domain book details from Gutendex into the books table.
package main

import (
	"context"
	"encoding/json"
	"flag"
	"fmt"
	"log"
	"net/http"
	"os"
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
INSERT INTO books (gutenberg_id, title, author, language, description, epub_url, cover_url)
VALUES ($1, $2, $3, $4, NULLIF($5, ''), $6, NULLIF($7, ''))
ON CONFLICT (gutenberg_id) DO UPDATE SET
  title = EXCLUDED.title, author = EXCLUDED.author, language = EXCLUDED.language,
  description = EXCLUDED.description, epub_url = EXCLUDED.epub_url,
  cover_url = EXCLUDED.cover_url`

func main() {
	limit := flag.Int("limit", 50, "maximum number of books to import")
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

	client := &http.Client{Timeout: 3 * time.Minute}
	url := "https://gutendex.com/books/?languages=en&copyright=false"
	saved := 0

	for url != "" && saved < *limit {
		p, err := fetchWithRetry(client, url)
		if err != nil {
			log.Fatalf("fetch: %v", err)
		}
		for _, b := range p.Results {
			if saved >= *limit {
				break
			}
			epub := b.Formats["application/epub+zip"]
			if epub == "" || len(b.Languages) == 0 {
				continue
			}
			_, err := db.Exec(ctx, upsert, b.ID, b.Title, author(b), b.Languages[0],
				strings.Join(b.Summaries, "\n"), epub, b.Formats["image/jpeg"])
			if err != nil {
				log.Fatalf("save book %d: %v", b.ID, err)
			}
			saved++
		}
		log.Printf("saved %d books", saved)
		url = p.Next
		time.Sleep(time.Second) // be polite to the free service
	}
}

func fetch(client *http.Client, url string) (page, error) {
	var p page
	res, err := client.Get(url)
	if err != nil {
		return p, err
	}
	defer res.Body.Close()
	if res.StatusCode != http.StatusOK {
		return p, fmt.Errorf("unexpected status %s", res.Status)
	}
	err = json.NewDecoder(res.Body).Decode(&p)
	return p, err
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

func fetchWithRetry(client *http.Client, url string) (p page, err error) {
	for attempt := 1; attempt <= 3; attempt++ {
		if p, err = fetch(client, url); err == nil {
			return p, nil
		}
		log.Printf("attempt %d failed: %v", attempt, err)
		time.Sleep(time.Duration(attempt) * 5 * time.Second)
	}
	return p, err
}
