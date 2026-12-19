package com.example.ebooks.entity

import jakarta.persistence.*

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
