package com.example.ebooks.reading

import com.example.ebooks.book.BookRepository
import jakarta.validation.Valid
import jakarta.validation.constraints.*
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.*
import org.springframework.web.server.ResponseStatusException

data class ProgressRequest(
    @field:NotBlank @field:Size(max = 500) val location: String,
    @field:DecimalMin("0") @field:DecimalMax("100") val percent: Double,
)

data class BookmarkRequest(
    val bookId: Long,
    @field:NotBlank @field:Size(max = 500) val location: String,
    @field:Size(max = 1000) val note: String? = null,
)

data class ProgressResponse(val bookId: Long, val location: String, val percent: Double)
data class BookmarkResponse(val id: Long, val bookId: Long, val location: String, val note: String?)

private val Jwt.userId get() = subject!!.toLong()
private fun ReadingProgress.toResponse() = ProgressResponse(bookId, location, percent)
private fun Bookmark.toResponse() = BookmarkResponse(id, bookId, location, note)
private fun notFound(what: String) = ResponseStatusException(HttpStatus.NOT_FOUND, "$what not found")

@RestController
@RequestMapping("/api/v1/me")
class ReadingController(
    private val progress: ProgressRepository,
    private val bookmarks: BookmarkRepository,
    private val books: BookRepository,
) {
    @PutMapping("/progress/{bookId}")
    fun save(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable bookId: Long,
        @Valid @RequestBody body: ProgressRequest,
    ): ProgressResponse {
        requireBook(bookId)
        val entry = progress.findByUserIdAndBookId(jwt.userId, bookId)
            ?.apply { location = body.location; percent = body.percent }
            ?: ReadingProgress(userId = jwt.userId, bookId = bookId,
                location = body.location, percent = body.percent)
        return progress.save(entry).toResponse()
    }

    @GetMapping("/progress/{bookId}")
    fun get(@AuthenticationPrincipal jwt: Jwt, @PathVariable bookId: Long): ProgressResponse =
        progress.findByUserIdAndBookId(jwt.userId, bookId)?.toResponse()
            ?: throw notFound("Progress")

    @PostMapping("/bookmarks")
    @ResponseStatus(HttpStatus.CREATED)
    fun add(
        @AuthenticationPrincipal jwt: Jwt,
        @Valid @RequestBody body: BookmarkRequest,
    ): BookmarkResponse {
        requireBook(body.bookId)
        return bookmarks.save(Bookmark(userId = jwt.userId, bookId = body.bookId,
            location = body.location, note = body.note)).toResponse()
    }

    @GetMapping("/bookmarks")
    fun list(@AuthenticationPrincipal jwt: Jwt): List<BookmarkResponse> =
        bookmarks.findByUserIdOrderById(jwt.userId).map { it.toResponse() }

    @DeleteMapping("/bookmarks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: Long) {
        val bookmark = bookmarks.findByIdAndUserId(id, jwt.userId) ?: throw notFound("Bookmark")
        bookmarks.delete(bookmark)
    }

    private fun requireBook(bookId: Long) {
        if (!books.existsById(bookId)) throw notFound("Book")
    }
}
