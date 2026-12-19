package com.example.ebooks.service

import com.example.ebooks.infrastructure.GutenbergCatalog
import com.example.ebooks.repository.BookRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

/** Maps the category name stored in the DB to the Gutenberg subject / bookshelf phrases matched for it. */
data class CategoryRule(val name: String, val topics: List<String>)

val IMPORT_CATEGORIES = listOf(
    CategoryRule("science", listOf("science")),
    CategoryRule("music", listOf("music")),
    CategoryRule("math", listOf("mathematics")),
    CategoryRule("programming", listOf("computer programming", "computers")),
    CategoryRule("animals", listOf("animals")),
    CategoryRule("astronomy", listOf("astronomy")),
    CategoryRule("universe", listOf("cosmology", "universe")),
    CategoryRule("cars", listOf("automobiles")),
    CategoryRule("bikes", listOf("bicycles", "motorcycles")),
    CategoryRule("sex education", listOf("sex")),
    CategoryRule("books", listOf("books and reading")),
)

data class ImportResult(val category: String, val saved: Int)

/** Imports public-domain book details from the Gutenberg catalog into the books table (idempotent). */
@Service
class BookImportService(
    private val catalog: GutenbergCatalog,
    private val books: BookRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun importBooks(limit: Int, onlyCategory: String? = null, fresh: Boolean = false): List<ImportResult> {
        val rules = IMPORT_CATEGORIES.filter { onlyCategory == null || it.name == onlyCategory }
        require(rules.isNotEmpty()) { "Unknown category \"$onlyCategory\"" }

        catalog.ensureDownloaded(fresh)
        val entries = catalog.load()
        log.info("catalog: {} English text books", entries.size)

        return rules.map { rule ->
            val patterns = rule.topics.map {
                Regex("\\b" + Regex.escape(it) + "\\b", RegexOption.IGNORE_CASE)
            }
            var saved = 0
            for (e in entries) {
                if (saved >= limit) break
                if (patterns.none { it.containsMatchIn(e.subjects) || it.containsMatchIn(e.bookshelves) }) continue
                books.upsertFromCatalog(
                    gutenbergId = e.id,
                    title = e.title,
                    author = displayAuthor(e.authors),
                    language = "en",
                    description = "",
                    epubUrl = "https://www.gutenberg.org/cache/epub/${e.id}/pg${e.id}.epub",
                    coverUrl = "https://www.gutenberg.org/cache/epub/${e.id}/pg${e.id}.cover.medium.jpg",
                    category = rule.name,
                )
                saved++
            }
            log.info("category \"{}\": saved {} books", rule.name, saved)
            ImportResult(rule.name, saved)
        }
    }
}

/** "Austen, Jane, 1775-1817; Other, Person" -> "Jane Austen". */
internal fun displayAuthor(raw: String): String {
    val first = raw.substringBefore(';').trim()
    if (first.isEmpty()) return "Unknown"
    val parts = first.split(", ")
    return if (parts.size >= 2) parts[1].trim() + " " + parts[0].trim() else first
}
