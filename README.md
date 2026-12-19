# EbookApp Backend

[![](https://img.shields.io/badge/-Contents:-696969.svg)](#contents) [![](https://img.shields.io/badge/-Special%20Credit-F5F5F5.svg)](#special-credit) [![](https://img.shields.io/badge/-Function-F5F5F5.svg)](#function) [![](https://img.shields.io/badge/-Setup-F5F5F5.svg)](#setup) [![](https://img.shields.io/badge/-Import-F5F5F5.svg)](#import-books) [![](https://img.shields.io/badge/-Configuration-F5F5F5.svg)](#configuration) [![](https://img.shields.io/badge/-API-F5F5F5.svg)](#api) [![](https://img.shields.io/badge/-Security-F5F5F5.svg)](#security) [![](https://img.shields.io/badge/-Other-F5F5F5.svg)](#other) [![](https://img.shields.io/badge/-Grateful-F5F5F5.svg)](#grateful)

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-6DB33F?logo=springboot&logoColor=white) ![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?logo=postgresql&logoColor=white) ![JDK](https://img.shields.io/badge/JDK-21-orange)

REST API behind the [EbookApp Android client](https://github.com/SandaruEARL/ebookapp). It serves a searchable catalogue of public-domain books imported from Project Gutenberg, caches and serves EPUB files, and handles authentication, reading progress and bookmarks.

Android client: [SandaruEARL/ebookapp](https://github.com/SandaruEARL/ebookapp)

## Special Credit

<table>
<tr>
<td>

### 📚 Project Gutenberg

Every book, cover and piece of catalogue data in this project comes from **[Project Gutenberg](https://www.gutenberg.org)**, the volunteer-run library of free ebooks.

The catalogue is imported from Gutenberg's official catalogue feed, and EPUB files and covers are served from its public URLs. Without the decades of work by its volunteers, who transcribe, proofread and publish public-domain titles for anyone to read, this project would have nothing to serve. Thank you.

**[Visit gutenberg.org](https://www.gutenberg.org)** · **[Donate / volunteer](https://www.gutenberg.org/about/background/)**

</td>
</tr>
</table>

> This project is not affiliated with or endorsed by Project Gutenberg. "Project Gutenberg" is a registered trademark of the Project Gutenberg Literary Archive Foundation. If you redistribute Project Gutenberg texts, follow the [Project Gutenberg License](https://www.gutenberg.org/policy/license.html).

## Function

1. Paged book catalogue with search across title, author and category.
2. Catalogue import from the official Project Gutenberg feed, by topic category, as a one-shot command.
3. EPUB cache: each book is downloaded from Gutenberg once, stored on disk, then served to clients from this server.
4. Accounts: register, log in, refresh, log out.
5. Per-user reading progress and bookmarks.
6. Stateless JWT authentication with rotating single-use refresh tokens.
7. Versioned database schema (Flyway) and request validation.

## Setup

### Requirements

- JDK **21**
- PostgreSQL 14+
- Git

### 1. Clone

```bash
git clone https://github.com/SandaruEARL/ebooks.git
cd ebooks
```

### 2. Start PostgreSQL

```bash
docker run -d --name ebooks-db \
  -e POSTGRES_DB=ebooks \
  -e POSTGRES_USER=ebooks \
  -e POSTGRES_PASSWORD=<choose-a-password> \
  -p 5432:5432 \
  postgres:16
```

### 3. Configure

Set the JWT signing secret (32+ random characters) and the database password:

```bash
export JWT_SECRET="$(openssl rand -base64 48)"
export SPRING_DATASOURCE_PASSWORD="<the-password-you-chose>"
```

Windows (PowerShell):

```powershell
$env:JWT_SECRET="<32+ random characters>"
$env:SPRING_DATASOURCE_PASSWORD="<the-password-you-chose>"
```

### 4. Run

```bash
./gradlew bootRun        # Windows: gradlew.bat bootRun
```

Flyway creates the schema on startup. The API listens on `http://localhost:8080`.

### Build and test

```bash
./gradlew test           # needs the PostgreSQL instance above
./gradlew bootJar
java -jar build/libs/*.jar
```

## Import books

The catalogue starts with 3 demo rows. Import real books with the importer profile. It runs once and exits, without starting the web server.

```bash
# up to 40 books per category (default)
./gradlew bootRun --args="--spring.profiles.active=import"

# custom limit
./gradlew bootRun --args="--spring.profiles.active=import --limit=100"

# one category, re-download the Gutenberg catalogue feed first
./gradlew bootRun --args="--spring.profiles.active=import --category=science --fresh"
```

| Option | Meaning |
|---|---|
| `--limit=N` | Max books per category (default 40) |
| `--category=NAME` | Import only this category |
| `--fresh` | Re-download the catalogue CSV |

Categories: `science`, `music`, `math`, `programming`, `animals`, `astronomy`, `universe`, `cars`, `bikes`, `sex education`, `books`. The import is idempotent: re-running updates existing rows.

## Configuration

Spring Boot reads `src/main/resources/application.properties`. Any property can be overridden with an environment variable.

| Property | Environment variable | Notes |
|---|---|---|
| `spring.datasource.url` | `SPRING_DATASOURCE_URL` | Default `jdbc:postgresql://localhost:5432/ebooks` |
| `spring.datasource.username` | `SPRING_DATASOURCE_USERNAME` | |
| `spring.datasource.password` | `SPRING_DATASOURCE_PASSWORD` | |
| `app.jwt.secret` | `JWT_SECRET` | HS256 signing key. **Always set in production.** |
| `app.epub.cache-dir` | `EPUB_CACHE_DIR` | Default `./.cache/epubs` |
| `app.epub.max-bytes` | `APP_EPUB_MAX_BYTES` | Default 104857600 (100 MiB) |
| `app.import.catalog-url` | `APP_IMPORT_CATALOG_URL` | Gutenberg catalogue CSV |
| `app.import.catalog-file` | `APP_IMPORT_CATALOG_FILE` | Local copy of the CSV |
| `server.port` | `SERVER_PORT` | Default 8080 |

## API

Base path: `/api/v1`

### Auth

| Method | Path | Auth | Body | Result |
|---|---|---|---|---|
| POST | `/auth/register` | Public | `{email, password}` (password 8–72 chars) | `201` user |
| POST | `/auth/login` | Public | `{email, password}` | `{accessToken, refreshToken}` |
| POST | `/auth/refresh` | Public | `{refreshToken}` | New `{accessToken, refreshToken}` |
| POST | `/auth/logout` | Public | `{refreshToken}` | `204` |
| GET | `/me` | Bearer | | Current user |

### Books

| Method | Path | Auth | Description |
|---|---|---|---|
| GET | `/books?q=&page=&size=` | Public | Search and paginate (`size` max 100, default 20, sorted by title) |
| GET | `/books/{id}` | Public | Book details |
| GET | `/books/{id}/download` | Public | Warms the cache, returns `{url}` of this server's copy |
| GET | `/books/{id}/file` | Public | The EPUB file (`application/epub+zip`) |

### Reading (per user)

| Method | Path | Auth | Description |
|---|---|---|---|
| PUT | `/me/progress/{bookId}` | Bearer | Save `{location, percent}` (percent 0–100) |
| GET | `/me/progress/{bookId}` | Bearer | Get saved progress |
| POST | `/me/bookmarks` | Bearer | Add `{bookId, location, note}` |
| GET | `/me/bookmarks` | Bearer | List bookmarks |
| DELETE | `/me/bookmarks/{id}` | Bearer | Remove a bookmark |

Public routes must be called **without** a token: the server rejects an expired token even on public routes.

## Security

- **Access tokens:** JWT (HS256), 15-minute lifetime, stateless sessions, no cookies.
- **Refresh tokens:** 32 random bytes, stored only as a SHA-256 hash, 30-day expiry, **single use**. Consumption is an atomic delete, so a token can be exchanged only once.
- **Passwords:** BCrypt. Registration rejects passwords over 72 bytes, the BCrypt limit.
- **Authorization:** Only `POST /auth/**` and `GET /books/**` are public. Everything else requires a valid token.
- **EPUB cache hardening:** downloads are HTTPS-only and restricted to `gutenberg.org` hosts, capped by size, checked for the zip signature, written to a temp file and moved atomically, with one download per book at a time.
- **Safe filenames:** download names are sanitised.
- **Validation:** request bodies are validated (email format, length limits).

### Production checklist

- Set `JWT_SECRET` explicitly. Do not run on the default fallback value in `application.properties`.
- Provide database credentials through the environment.
- Put the API behind an HTTPS reverse proxy.
- Rate-limit `/auth/login`, `/auth/register` and `/books/{id}/download` at the proxy.

## Other

### Tech stack

- Kotlin, Spring Boot 4, Spring MVC
- Spring Data JPA, PostgreSQL, Flyway
- Spring Security with OAuth2 resource server (JWT)
- Gradle (Kotlin DSL), JDK 21

### Database

Flyway migrations (`src/main/resources/db/migration`):

| Version | Change |
|---|---|
| V1 | `books` (with demo rows) |
| V2 | `users` |
| V3 | `reading_progress`, `bookmarks` |
| V4 | `refresh_tokens` |
| V5 | Gutenberg fields (EPUB and cover URLs) |
| V6 | `category` column and index |

### Project structure

```
src/main/kotlin/com/example/ebooks/
├── controller/       # Auth, Book, Reading
├── service/          # Auth, Book, Reading, Token, RefreshToken, BookImport
├── repository/       # JPA repositories
├── entity/           # Book, User, RefreshToken, ReadingProgress, Bookmark
├── dto/              # request/response models
├── config/           # SecurityConfig
├── security/         # JWT helpers
├── infrastructure/   # EpubCache, GutenbergCatalog, CsvReader
├── job/              # BookImportRunner (profile "import")
└── exception/        # ApiException, GlobalExceptionHandler
```

### Disclaimer

Books are public-domain works sourced from Project Gutenberg. Public-domain status can differ by country; check the rules where you live before redistributing.

### Author

Sandaru Lashan, [EarlixLabs](https://github.com/SandaruEARL)

## Grateful

- **[Project Gutenberg](https://www.gutenberg.org)**: all book content, covers and catalogue data
- [Spring Boot](https://spring.io/projects/spring-boot)
- [Kotlin](https://kotlinlang.org)
- [PostgreSQL](https://www.postgresql.org)
- [Flyway](https://flywaydb.org)
