package com.example.ebooks.book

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
)
