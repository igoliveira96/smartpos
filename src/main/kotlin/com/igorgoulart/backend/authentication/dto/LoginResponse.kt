package com.igorgoulart.backend.authentication.dto

import io.swagger.v3.oas.annotations.media.Schema
@Schema(description = "Access token generated for an authenticated user.")
data class LoginResponse(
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
    val expiresIn: Long
)
