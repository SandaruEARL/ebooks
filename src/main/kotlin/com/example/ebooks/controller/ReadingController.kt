package com.example.ebooks.controller

import com.example.ebooks.dto.*
import com.example.ebooks.security.userId
import com.example.ebooks.service.ReadingService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/me")
class ReadingController(private val reading: ReadingService) {

    @PutMapping("/progress/{bookId}")
    fun save(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable bookId: Long,
        @Valid @RequestBody body: ProgressRequest,
    ): ProgressResponse =
        reading.saveProgress(jwt.userId, bookId, body.location, body.percent).toResponse()

    @GetMapping("/progress/{bookId}")
    fun get(@AuthenticationPrincipal jwt: Jwt, @PathVariable bookId: Long): ProgressResponse =
        reading.getProgress(jwt.userId, bookId).toResponse()

    @PostMapping("/bookmarks")
    @ResponseStatus(HttpStatus.CREATED)
    fun add(
        @AuthenticationPrincipal jwt: Jwt,
        @Valid @RequestBody body: BookmarkRequest,
    ): BookmarkResponse =
        reading.addBookmark(jwt.userId, body.bookId, body.location, body.note).toResponse()

    @GetMapping("/bookmarks")
    fun list(@AuthenticationPrincipal jwt: Jwt): List<BookmarkResponse> =
        reading.listBookmarks(jwt.userId).map { it.toResponse() }

    @DeleteMapping("/bookmarks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: Long) {
        reading.deleteBookmark(jwt.userId, id)
    }
}
