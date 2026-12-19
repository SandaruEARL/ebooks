package com.example.ebooks.repository

import com.example.ebooks.entity.Book
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.transaction.annotation.Transactional

interface BookRepository : JpaRepository<Book, Long> {
    fun findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCaseOrCategoryContainingIgnoreCase(
        title: String, author: String, category: String, pageable: Pageable
    ): Page<Book>

    /** Insert-or-update keyed by gutenberg_id, so re-running the import never duplicates books. */
    @Transactional
    @Modifying
    @Query(
        """
        INSERT INTO books (gutenberg_id, title, author, language, description, epub_url, cover_url, category)
        VALUES (:gutenbergId, :title, :author, :language, NULLIF(CAST(:description AS text), ''),
                :epubUrl, NULLIF(CAST(:coverUrl AS text), ''), :category)
        ON CONFLICT (gutenberg_id) DO UPDATE SET
          title = EXCLUDED.title, author = EXCLUDED.author, language = EXCLUDED.language,
          description = EXCLUDED.description, epub_url = EXCLUDED.epub_url,
          cover_url = EXCLUDED.cover_url,
          category = COALESCE(books.category, EXCLUDED.category)
        """,
        nativeQuery = true
    )
    fun upsertFromCatalog(
        @Param("gutenbergId") gutenbergId: Long,
        @Param("title") title: String,
        @Param("author") author: String,
        @Param("language") language: String,
        @Param("description") description: String,
        @Param("epubUrl") epubUrl: String,
        @Param("coverUrl") coverUrl: String,
        @Param("category") category: String,
    ): Int
}
