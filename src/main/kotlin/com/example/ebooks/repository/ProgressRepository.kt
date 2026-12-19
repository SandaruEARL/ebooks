package com.example.ebooks.repository

import com.example.ebooks.entity.ReadingProgress
import org.springframework.data.jpa.repository.JpaRepository

interface ProgressRepository : JpaRepository<ReadingProgress, Long> {
    fun findByUserIdAndBookId(userId: Long, bookId: Long): ReadingProgress?
}
