package com.example.ebooks.exception

import com.example.ebooks.dto.ApiError
import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.time.Instant

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(ApiException::class)
    fun handle(e: ApiException, request: HttpServletRequest): ResponseEntity<ApiError> =
        ResponseEntity.status(e.status).body(
            ApiError(
                timestamp = Instant.now().toString(),
                status = e.status.value(),
                error = e.status.reasonPhrase,
                message = e.message,
                path = request.requestURI,
            )
        )
}
