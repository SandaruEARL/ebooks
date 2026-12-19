package com.example.ebooks.entity

import jakarta.persistence.*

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
