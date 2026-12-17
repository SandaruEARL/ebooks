package com.example.ebooks.user

import com.example.ebooks.security.RefreshTokenService
import com.example.ebooks.security.TokenService
import jakarta.validation.Valid
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.*
import org.springframework.web.server.ResponseStatusException

data class Credentials(
    @field:NotBlank @field:Email @field:Size(max = 254) val email: String,
    @field:Size(min = 8, max = 72) val password: String,
)

data class RefreshRequest(@field:NotBlank val refreshToken: String)
data class UserResponse(val id: Long, val email: String)
data class TokenResponse(val accessToken: String, val refreshToken: String)

@RestController
@RequestMapping("/api/v1")
class AuthController(
    private val users: UserRepository,
    private val encoder: PasswordEncoder,
    private val tokens: TokenService,
    private val refreshTokens: RefreshTokenService,
) {
    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    fun register(@Valid @RequestBody body: Credentials): UserResponse {
        // BCrypt accepts at most 72 bytes
        if (body.password.toByteArray().size > 72)
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Password too long")
        val email = body.email.lowercase()
        if (users.existsByEmail(email))
            throw ResponseStatusException(HttpStatus.CONFLICT, "Email already registered")
        val user = users.save(User(email = email, passwordHash = encoder.encode(body.password)!!))
        return UserResponse(user.id, user.email)
    }

    @PostMapping("/auth/login")
    fun login(@Valid @RequestBody body: Credentials): TokenResponse {
        val user = users.findByEmail(body.email.lowercase())
        if (user == null || !encoder.matches(body.password, user.passwordHash))
            throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong email or password")
        return issue(user.id)
    }

    @PostMapping("/auth/refresh")
    fun refresh(@Valid @RequestBody body: RefreshRequest): TokenResponse {
        val userId = refreshTokens.consume(body.refreshToken)
            ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token")
        return issue(userId)
    }

    @PostMapping("/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun logout(@Valid @RequestBody body: RefreshRequest) {
        refreshTokens.consume(body.refreshToken)
    }

    @GetMapping("/me")
    fun me(@AuthenticationPrincipal jwt: Jwt): UserResponse {
        val user = users.findByIdOrNull(jwt.subject!!.toLong())
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "User not found")
        return UserResponse(user.id, user.email)
    }

    private fun issue(userId: Long) =
        TokenResponse(tokens.create(userId), refreshTokens.create(userId))
}
