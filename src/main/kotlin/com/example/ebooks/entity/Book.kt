package com.example.ebooks.entity

import jakarta.persistence.*

@Entity
@Table(name = "books")
class Book(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    val title: String,
    val author: String,
    val language: String,
    val description: String? = null,
    @Column(name = "epub_url") val epubUrl: String? = null,
    @Column(name = "cover_url") val coverUrl: String? = null,
    val category: String? = null,
)
