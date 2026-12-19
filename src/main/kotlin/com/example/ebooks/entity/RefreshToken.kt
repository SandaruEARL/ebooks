package com.example.ebooks.entity

import jakarta.persistence.*
import java.time.Instant

@Entity
@Table(name = "refresh_tokens")
class RefreshToken(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    @Column(name = "user_id") val userId: Long,
    @Column(name = "token_hash") val tokenHash: String,
    @Column(name = "expires_at") val expiresAt: Instant,
)
