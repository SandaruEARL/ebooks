package com.example.ebooks.dto

import com.example.ebooks.entity.Book
import org.springframework.data.domain.Page

data class BookResponse(
    val id: Long, val title: String, val author: String,
    val language: String, val description: String?,
    val coverUrl: String?, val category: String?
)

data class DownloadResponse(val url: String)

data class BookPage(
    val items: List<BookResponse>, val page: Int,
    val size: Int, val totalItems: Long
)

fun Book.toResponse() = BookResponse(id, title, author, language, description, coverUrl, category)

fun Page<Book>.toResponse() = BookPage(content.map { it.toResponse() }, number, size, totalElements)
