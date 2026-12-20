package com.igorgoulart.backend.authentication.dto

import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

@Schema(description = "Access token and rotating refresh token for a session.")
data class TokenPairResponse(
    @field:Schema(
        description = "JWT access token sent in the Authorization header as Bearer <token>."
    )
    val accessToken: String,

    @field:Schema(
        description = "Authorization scheme for the access token.",
        example = "Bearer"
    )
    val tokenType: String = "Bearer",

    @field:Schema(
        description = "Access token lifetime in seconds.",
        example = "900"
    )
    val expiresIn: Long,

    @field:Schema(
        description = "Opaque refresh token. Each successful renewal replaces it; store the latest value securely.",
        example = "abcdefghijklmnopqrstuvwxyz0123456789ABCDEFG"
    )
    val refreshToken: String,

    @field:Schema(
        description = "Absolute refresh session expiration in UTC; token renewal does not extend it.",
        example = "2027-01-13T12:00:00Z"
    )
    val refreshExpiresAt: Instant
)
