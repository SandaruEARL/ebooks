package com.example.ebooks.book

import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import org.springframework.web.server.ResponseStatusException

data class BookResponse(
    val id: Long, val title: String, val author: String,
    val language: String, val description: String?,
    val coverUrl: String?
)

data class DownloadResponse(val url: String)

data class BookPage(
    val items: List<BookResponse>, val page: Int,
    val size: Int, val totalItems: Long
)

private fun Book.toResponse() = BookResponse(id, title, author, language, description, coverUrl)

@RestController
@RequestMapping("/api/v1/books")
class BookController(private val books: BookRepository) {

    @GetMapping
    fun list(
        @RequestParam(defaultValue = "") q: String,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): BookPage {
        val pageable = PageRequest.of(
            page.coerceAtLeast(0), size.coerceIn(1, 100), Sort.by("title", "id")
        )
        val result = books.findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(q, q, pageable)
        return BookPage(
            result.content.map { it.toResponse() },
            result.number, result.size, result.totalElements
        )
    }

    @GetMapping("/{id}")
    fun get(@PathVariable id: Long): BookResponse =
        books.findByIdOrNull(id)?.toResponse()
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found")

    @GetMapping("/{id}/download")
    fun download(@PathVariable id: Long): DownloadResponse =
        books.findByIdOrNull(id)?.epubUrl?.let { DownloadResponse(it) }
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Download not available")
}
