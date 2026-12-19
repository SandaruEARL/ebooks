package com.example.ebooks.infrastructure

import com.example.ebooks.exception.BadGatewayException
import com.example.ebooks.exception.NotFoundException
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
import java.util.concurrent.ConcurrentHashMap

/**
 * Downloads EPUBs from Project Gutenberg once and keeps them on disk,
 * so clients only ever talk to this server (no internet needed on the phone).
 */
@Component
class EpubCache(
    @Value("\${app.epub.cache-dir:./.cache/epubs}") cacheDir: String,
    @Value("\${app.epub.max-bytes:104857600}") private val maxBytes: Long,
) {
    private val root: Path = Path.of(cacheDir).toAbsolutePath().also { Files.createDirectories(it) }

    private val http: HttpClient = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NORMAL)
        .connectTimeout(Duration.ofSeconds(15))
        .build()

    private val locks = ConcurrentHashMap<Long, Any>()

    /** Returns the cached EPUB for [bookId], downloading it from [sourceUrl] on first use. */
    fun get(bookId: Long, sourceUrl: String): Path {
        val target = root.resolve("$bookId.epub")
        if (Files.isRegularFile(target)) return target

        // one download per book at a time; concurrent callers wait, then reuse the file
        synchronized(locks.computeIfAbsent(bookId) { Any() }) {
            if (Files.isRegularFile(target)) return target
            download(sourceUrl, target)
        }
        return target
    }

    private fun download(sourceUrl: String, target: Path) {
        val uri = URI.create(sourceUrl)
        val host = uri.host?.lowercase()
        if (uri.scheme != "https" || host == null || !(host == "gutenberg.org" || host.endsWith(".gutenberg.org"))) {
            throw NotFoundException("Download not available")
        }

        val tmp = Files.createTempFile(root, "dl-", ".part")
        try {
            val req = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofMinutes(2))
                .header("User-Agent", "ebooks-backend/1.0")
                .GET().build()
            val res = http.send(req, HttpResponse.BodyHandlers.ofFile(tmp))

            if (res.statusCode() != 200) {
                throw BadGatewayException("Source returned ${res.statusCode()}")
            }
            val size = Files.size(tmp)
            if (size == 0L || size > maxBytes) {
                throw BadGatewayException("Unexpected file size")
            }
            // EPUBs are zip files: must start with "PK"
            Files.newInputStream(tmp).use { ins ->
                if (ins.read() != 'P'.code || ins.read() != 'K'.code) {
                    throw BadGatewayException("Source is not an EPUB")
                }
            }
            Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } catch (e: IOException) {
            throw BadGatewayException("Could not fetch book from source", e)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            throw BadGatewayException("Interrupted while fetching book", e)
        } finally {
            Files.deleteIfExists(tmp)
        }
    }
}