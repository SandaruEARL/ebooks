package com.example.ebooks.reading

import jakarta.persistence.*
import org.springframework.data.jpa.repository.JpaRepository

@Entity
@Table(name = "reading_progress")
class ReadingProgress(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    @Column(name = "user_id") val userId: Long,
    @Column(name = "book_id") val bookId: Long,
    var location: String,
    var percent: Double,
)

@Entity
@Table(name = "bookmarks")
class Bookmark(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    @Column(name = "user_id") val userId: Long,
    @Column(name = "book_id") val bookId: Long,
    val location: String,
    val note: String? = null,
)

interface ProgressRepository : JpaRepository<ReadingProgress, Long> {
    fun findByUserIdAndBookId(userId: Long, bookId: Long): ReadingProgress?
}

interface BookmarkRepository : JpaRepository<Bookmark, Long> {
    fun findByUserIdOrderById(userId: Long): List<Bookmark>
    fun findByIdAndUserId(id: Long, userId: Long): Bookmark?
}
