# EbookApp Backend

[![](https://img.shields.io/badge/-Contents:-696969.svg)](#contents) [![](https://img.shields.io/badge/-Special%20Credit-F5F5F5.svg)](#special-credit) [![](https://img.shields.io/badge/-Function-F5F5F5.svg)](#function) [![](https://img.shields.io/badge/-Setup-F5F5F5.svg)](#setup) [![](https://img.shields.io/badge/-Configuration-F5F5F5.svg)](#configuration) [![](https://img.shields.io/badge/-API-F5F5F5.svg)](#api) [![](https://img.shields.io/badge/-Other-F5F5F5.svg)](#other) [![](https://img.shields.io/badge/-Grateful-F5F5F5.svg)](#grateful)

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-6DB33F?logo=springboot&logoColor=white) ![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?logo=postgresql&logoColor=white) ![JDK](https://img.shields.io/badge/JDK-21-orange)

REST API that powers the [EbookApp Android client](https://github.com/SandaruEARL/ebookapp). It serves a searchable catalogue of public-domain books and handles authentication for user-scoped features.

Android client: [SandaruEARL/ebookapp](https://github.com/SandaruEARL/ebookapp)

## Special Credit

<table>
<tr>
<td>

### 📚 Project Gutenberg

Every book, cover and piece of catalogue data in this project comes from **[Project Gutenberg](https://www.gutenberg.org)**, the volunteer-run library of free ebooks.

Without the decades of work by its volunteers, who transcribe, proofread and publish public-domain titles for anyone to read, this project would have nothing to serve. Thank you.

**[Visit gutenberg.org](https://www.gutenberg.org)** · **[Donate / volunteer](https://www.gutenberg.org/about/background/)**

</td>
</tr>
</table>

> This project is not affiliated with or endorsed by Project Gutenberg. "Project Gutenberg" is a registered trademark of the Project Gutenberg Literary Archive Foundation. If you redistribute Project Gutenberg texts, follow the [Project Gutenberg License](https://www.gutenberg.org/policy/license.html).

## Function

1. Book catalogue with title, author and cover.
2. Search by title or author.
3. EPUB files cached locally under `.cache/epubs`.
4. Stateless JWT authentication (Spring Security OAuth2 resource server).
5. Public endpoints for guests, protected endpoints under `/api/v1/me/**`.
6. Versioned database schema via Flyway migrations.
7. Input validation on requests.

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

With Docker:

```bash
docker run -d --name ebooks-db \
  -e POSTGRES_DB=ebooks \
  -e POSTGRES_USER=ebooks \
  -e POSTGRES_PASSWORD=change-me \
  -p 5432:5432 \
  postgres:16
```

### 3. Configure

Set the datasource (see [Configuration](#configuration)):

```bash
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/ebooks
export SPRING_DATASOURCE_USERNAME=ebooks
export SPRING_DATASOURCE_PASSWORD=change-me
```

Windows (PowerShell):

```powershell
$env:SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/ebooks"
$env:SPRING_DATASOURCE_USERNAME="ebooks"
$env:SPRING_DATASOURCE_PASSWORD="change-me"
```

### 4. Run

```bash
./gradlew bootRun
```

Windows: `gradlew.bat bootRun`

Flyway creates and migrates the schema automatically on startup.

### Build and test

```bash
./gradlew test
./gradlew bootJar
java -jar build/libs/*.jar
```

## Configuration

Spring Boot reads `src/main/resources/application.properties` (or `.yml`). Any property can be overridden with an environment variable.

| Property | Environment variable |
|---|---|
| `spring.datasource.url` | `SPRING_DATASOURCE_URL` |
| `spring.datasource.username` | `SPRING_DATASOURCE_USERNAME` |
| `spring.datasource.password` | `SPRING_DATASOURCE_PASSWORD` |
| `server.port` | `SERVER_PORT` |

JWT signing and validation settings are defined in the security configuration. Never commit real secrets; keep them in environment variables.

## API

| Group | Auth | Description |
|---|---|---|
| Books | Public | List, search and fetch catalogue entries |
| Auth | Public | Sign up and sign in, returns an access token |
| `/api/v1/me/**` | `Authorization: Bearer <token>` | User-scoped resources |

The server rejects an expired token even on public routes, so clients must send a token **only** to protected routes. The [Android client](https://github.com/SandaruEARL/ebookapp) does this with a single OkHttp interceptor.

## Other

### Tech stack

- Kotlin 2, Spring Boot 4, Spring MVC
- Spring Data JPA, PostgreSQL, Flyway
- Spring Security, OAuth2 resource server (JWT)
- Gradle (Kotlin DSL)

### Project structure

```
ebooks/
├── .cache/epubs/    # cached EPUB files
├── gradle/wrapper/
├── src/
│   ├── main/
│   └── test/
├── build.gradle.kts
└── settings.gradle.kts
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
- [Jackson](https://github.com/FasterXML/jackson)
