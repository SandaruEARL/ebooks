package com.example.ebooks.service

import com.example.ebooks.entity.Bookmark
import com.example.ebooks.entity.ReadingProgress
import com.example.ebooks.exception.NotFoundException
import com.example.ebooks.repository.BookRepository
import com.example.ebooks.repository.BookmarkRepository
import com.example.ebooks.repository.ProgressRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ReadingService(
    private val progress: ProgressRepository,
    private val bookmarks: BookmarkRepository,
    private val books: BookRepository,
) {
    @Transactional
    fun saveProgress(userId: Long, bookId: Long, location: String, percent: Double): ReadingProgress {
        requireBook(bookId)
        val entry = progress.findByUserIdAndBookId(userId, bookId)
            ?.apply { this.location = location; this.percent = percent }
            ?: ReadingProgress(userId = userId, bookId = bookId, location = location, percent = percent)
        return progress.save(entry)
    }

    fun getProgress(userId: Long, bookId: Long): ReadingProgress =
        progress.findByUserIdAndBookId(userId, bookId) ?: throw NotFoundException("Progress not found")

    @Transactional
    fun addBookmark(userId: Long, bookId: Long, location: String, note: String?): Bookmark {
        requireBook(bookId)
        return bookmarks.save(Bookmark(userId = userId, bookId = bookId, location = location, note = note))
    }

    fun listBookmarks(userId: Long): List<Bookmark> = bookmarks.findByUserIdOrderById(userId)

    @Transactional
    fun deleteBookmark(userId: Long, id: Long) {
        val bookmark = bookmarks.findByIdAndUserId(id, userId) ?: throw NotFoundException("Bookmark not found")
        bookmarks.delete(bookmark)
    }

    private fun requireBook(bookId: Long) {
        if (!books.existsById(bookId)) throw NotFoundException("Book not found")
    }
}
