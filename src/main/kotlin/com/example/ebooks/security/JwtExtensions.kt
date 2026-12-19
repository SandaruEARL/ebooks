package com.example.ebooks.security

import org.springframework.security.oauth2.jwt.Jwt

/** The authenticated user's id (the token subject). */
val Jwt.userId: Long get() = subject!!.toLong()
