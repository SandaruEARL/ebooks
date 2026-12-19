package com.example.ebooks.dto

import com.example.ebooks.entity.User
import com.example.ebooks.service.TokenPair
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class Credentials(
    @field:NotBlank @field:Email @field:Size(max = 254) val email: String,
    @field:Size(min = 8, max = 72) val password: String,
)

data class RefreshRequest(@field:NotBlank val refreshToken: String)
data class UserResponse(val id: Long, val email: String)
data class TokenResponse(val accessToken: String, val refreshToken: String)

fun User.toResponse() = UserResponse(id, email)
fun TokenPair.toResponse() = TokenResponse(accessToken, refreshToken)
