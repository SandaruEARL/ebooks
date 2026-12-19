package com.example.ebooks.controller

import com.example.ebooks.dto.*
import com.example.ebooks.security.userId
import com.example.ebooks.service.AuthService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1")
class AuthController(private val auth: AuthService) {

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    fun register(@Valid @RequestBody body: Credentials): UserResponse =
        auth.register(body.email, body.password).toResponse()

    @PostMapping("/auth/login")
    fun login(@Valid @RequestBody body: Credentials): TokenResponse =
        auth.login(body.email, body.password).toResponse()

    @PostMapping("/auth/refresh")
    fun refresh(@Valid @RequestBody body: RefreshRequest): TokenResponse =
        auth.refresh(body.refreshToken).toResponse()

    @PostMapping("/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun logout(@Valid @RequestBody body: RefreshRequest) {
        auth.logout(body.refreshToken)
    }

    @GetMapping("/me")
    fun me(@AuthenticationPrincipal jwt: Jwt): UserResponse =
        auth.me(jwt.userId).toResponse()
}
