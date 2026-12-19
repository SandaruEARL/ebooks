package com.example.ebooks.dto

import com.example.ebooks.entity.Bookmark
import com.example.ebooks.entity.ReadingProgress
import jakarta.validation.constraints.DecimalMax
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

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

fun ReadingProgress.toResponse() = ProgressResponse(bookId, location, percent)
fun Bookmark.toResponse() = BookmarkResponse(id, bookId, location, note)
