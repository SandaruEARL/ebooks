package com.example.ebooks.infrastructure

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.Duration

/** One English "Text" row of the Project Gutenberg catalog. */
data class CatalogEntry(
    val id: Long,
    val title: String,
    val authors: String,
    val subjects: String,
    val bookshelves: String,
)

/** Downloads (and caches on disk) the official Gutenberg catalog feed and parses it. */
@Component
class GutenbergCatalog(
    @Value("\${app.import.catalog-url:https://www.gutenberg.org/cache/epub/feeds/pg_catalog.csv}")
    private val catalogUrl: String,
    @Value("\${app.import.catalog-file:./.cache/pg_catalog.csv}") catalogFile: String,
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val file: Path = Path.of(catalogFile).toAbsolutePath()
    private val http: HttpClient = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NORMAL)
        .connectTimeout(Duration.ofSeconds(15))
        .build()

    fun ensureDownloaded(fresh: Boolean) {
        if (!fresh && Files.isRegularFile(file) && Files.size(file) > 0) return
        Files.createDirectories(file.parent)
        log.info("downloading {}", catalogUrl)

        var last: Exception? = null
        for (attempt in 1..5) {
            try {
                download()
                return
            } catch (e: IOException) {
                last = e
                log.warn("download attempt {}/5 failed: {}", attempt, e.message)
            }
            Thread.sleep(attempt * 5_000L)
        }
        throw IllegalStateException("Could not download the Gutenberg catalog", last)
    }

    private fun download() {
        val tmp = Files.createTempFile(file.parent, "catalog-", ".part")
        try {
            val req = HttpRequest.newBuilder(URI.create(catalogUrl))
                .timeout(Duration.ofMinutes(10))
                .header("User-Agent", "ebooks-backend/1.0")
                .GET().build()
            val res = http.send(req, HttpResponse.BodyHandlers.ofFile(tmp))
            if (res.statusCode() != 200) throw IOException("unexpected status ${res.statusCode()}")
            Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(tmp)
        }
    }

    /** English "Text" entries, in catalog order. */
    fun load(): List<CatalogEntry> =
        Files.newInputStream(file).reader(Charsets.UTF_8).use { reader ->
            val records = reader.csvRecords().iterator()
            if (!records.hasNext()) return emptyList()

            val col = records.next().withIndex()
                .associate { (i, h) -> h.removePrefix("\uFEFF").trim() to i }
            fun List<String>.column(name: String): String = col[name]?.let { getOrNull(it) } ?: ""

            val out = ArrayList<CatalogEntry>()
            for (rec in records) {
                if (rec.column("Type") != "Text" || rec.column("Language").trim() != "en") continue
                val id = rec.column("Text#").trim().toLongOrNull() ?: continue
                val title = rec.column("Title").replace(Regex("\\s*[\\r\\n]+\\s*"), " ").trim()
                if (title.isEmpty()) continue
                out += CatalogEntry(id, title, rec.column("Authors"),
                    rec.column("Subjects"), rec.column("Bookshelves"))
            }
            out
        }
}
