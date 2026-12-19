package com.example.ebooks.service

import com.example.ebooks.entity.RefreshToken
import com.example.ebooks.repository.RefreshTokenRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Duration
import java.time.Instant
import java.util.Base64

@Service
class RefreshTokenService(private val repository: RefreshTokenRepository) {
    private val random = SecureRandom()

    fun create(userId: Long): String {
        val bytes = ByteArray(32).also { random.nextBytes(it) }
        val token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        repository.save(RefreshToken(userId = userId, tokenHash = hash(token),
            expiresAt = Instant.now().plus(Duration.ofDays(30))))
        return token
    }

    /** Uses up the token. Returns the user ID, or null if it is not valid. */
    @Transactional
    fun consume(token: String): Long? {
        val stored = repository.findByTokenHash(hash(token)) ?: return null
        if (repository.remove(stored.id) != 1) return null
        return stored.userId.takeIf { stored.expiresAt.isAfter(Instant.now()) }
    }

    private fun hash(token: String): String =
        MessageDigest.getInstance("SHA-256").digest(token.toByteArray())
            .joinToString("") { "%02x".format(it) }
}
