package com.example.ebooks.service

import com.example.ebooks.entity.User
import com.example.ebooks.exception.BadRequestException
import com.example.ebooks.exception.ConflictException
import com.example.ebooks.exception.NotFoundException
import com.example.ebooks.exception.UnauthorizedException
import com.example.ebooks.repository.UserRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service

data class TokenPair(val accessToken: String, val refreshToken: String)

@Service
class AuthService(
    private val users: UserRepository,
    private val encoder: PasswordEncoder,
    private val tokens: TokenService,
    private val refreshTokens: RefreshTokenService,
) {
    fun register(email: String, password: String): User {
        // BCrypt accepts at most 72 bytes
        if (password.toByteArray().size > 72) throw BadRequestException("Password too long")
        val normalized = email.lowercase()
        if (users.existsByEmail(normalized)) throw ConflictException("Email already registered")
        return users.save(User(email = normalized, passwordHash = encoder.encode(password)!!))
    }

    fun login(email: String, password: String): TokenPair {
        val user = users.findByEmail(email.lowercase())
        if (user == null || !encoder.matches(password, user.passwordHash))
            throw UnauthorizedException("Wrong email or password")
        return issue(user.id)
    }

    fun refresh(refreshToken: String): TokenPair {
        val userId = refreshTokens.consume(refreshToken)
            ?: throw UnauthorizedException("Invalid refresh token")
        return issue(userId)
    }

    fun logout(refreshToken: String) {
        refreshTokens.consume(refreshToken)
    }

    fun me(userId: Long): User =
        users.findByIdOrNull(userId) ?: throw NotFoundException("User not found")

    private fun issue(userId: Long) =
        TokenPair(tokens.create(userId), refreshTokens.create(userId))
}
