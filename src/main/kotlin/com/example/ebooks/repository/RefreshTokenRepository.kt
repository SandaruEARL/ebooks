package com.example.ebooks.repository

import com.example.ebooks.entity.RefreshToken
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query

interface RefreshTokenRepository : JpaRepository<RefreshToken, Long> {
    fun findByTokenHash(tokenHash: String): RefreshToken?

    // returns 1 only for the request that actually removed the token
    @Modifying
    @Query("delete from RefreshToken t where t.id = :id")
    fun remove(id: Long): Int
}
