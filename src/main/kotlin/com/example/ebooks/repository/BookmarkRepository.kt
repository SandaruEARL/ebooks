package com.example.ebooks.repository

import com.example.ebooks.entity.Bookmark
import org.springframework.data.jpa.repository.JpaRepository

interface BookmarkRepository : JpaRepository<Bookmark, Long> {
    fun findByUserIdOrderById(userId: Long): List<Bookmark>
    fun findByIdAndUserId(id: Long, userId: Long): Bookmark?
}
