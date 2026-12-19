package com.example.ebooks.exception

import org.springframework.http.HttpStatus

/** Base class for errors the API reports to clients. Services throw these; the web layer maps them to HTTP. */
open class ApiException(
    val status: HttpStatus,
    message: String,
    cause: Throwable? = null,
) : RuntimeException(message, cause)

class BadRequestException(message: String) : ApiException(HttpStatus.BAD_REQUEST, message)
class UnauthorizedException(message: String) : ApiException(HttpStatus.UNAUTHORIZED, message)
class NotFoundException(message: String) : ApiException(HttpStatus.NOT_FOUND, message)
class ConflictException(message: String) : ApiException(HttpStatus.CONFLICT, message)
class BadGatewayException(message: String, cause: Throwable? = null) :
    ApiException(HttpStatus.BAD_GATEWAY, message, cause)
