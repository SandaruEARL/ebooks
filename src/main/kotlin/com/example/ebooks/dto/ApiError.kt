package com.example.ebooks.dto

data class ApiError(
    val timestamp: String,
    val status: Int,
    val error: String,
    val message: String?,
    val path: String,
)
