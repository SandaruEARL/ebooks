package com.example.ebooks.service

import com.example.ebooks.entity.Book
import com.example.ebooks.exception.NotFoundException
import com.example.ebooks.infrastructure.EpubCache
import com.example.ebooks.repository.BookRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import java.nio.file.Path

/** A cached EPUB on disk, with a safe download file name. */
data class EpubFile(val path: Path, val filename: String)

@Service
class BookService(
    private val books: BookRepository,
    private val epubs: EpubCache,
) {
    fun list(q: String, page: Int, size: Int): Page<Book> {
        val pageable = PageRequest.of(
            page.coerceAtLeast(0), size.coerceIn(1, 100), Sort.by("title", "id")
        )
        return books.findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCaseOrCategoryContainingIgnoreCase(q, q, q, pageable)
    }

    fun get(id: Long): Book =
        books.findByIdOrNull(id) ?: throw NotFoundException("Book not found")

    /** Warms the server-side cache so the file endpoint can serve it immediately. */
    fun prepareDownload(id: Long) {
        cachedEpub(id)
    }

    fun openEpub(id: Long): EpubFile {
        val (book, path) = cachedEpub(id)
        val name = book.title.replace(Regex("[^A-Za-z0-9._ -]"), "").trim().ifEmpty { "book-$id" }
        return EpubFile(path, "$name.epub")
    }

    private fun cachedEpub(id: Long): Pair<Book, Path> {
        val book = books.findByIdOrNull(id)
        val sourceUrl = book?.epubUrl ?: throw NotFoundException("Download not available")
        return book to epubs.get(id, sourceUrl)
    }
}
