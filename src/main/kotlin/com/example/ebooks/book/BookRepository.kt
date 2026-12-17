package com.example.ebooks.book

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository

interface BookRepository : JpaRepository<Book, Long> {
    fun findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(
        title: String, author: String, pageable: Pageable
    ): Page<Book>
}
