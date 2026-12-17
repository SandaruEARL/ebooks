package com.example.ebooks.security

import jakarta.persistence.*
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Duration
import java.time.Instant
import java.util.Base64

@Entity
@Table(name = "refresh_tokens")
class RefreshToken(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    @Column(name = "user_id") val userId: Long,
    @Column(name = "token_hash") val tokenHash: String,
    @Column(name = "expires_at") val expiresAt: Instant,
)

interface RefreshTokenRepository : JpaRepository<RefreshToken, Long> {
    fun findByTokenHash(tokenHash: String): RefreshToken?

    // returns 1 only for the request that actually removed the token
    @Modifying
    @Query("delete from RefreshToken t where t.id = :id")
    fun remove(id: Long): Int
}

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
