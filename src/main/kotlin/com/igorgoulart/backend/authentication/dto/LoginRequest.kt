package com.igorgoulart.backend.authentication.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

@Schema(description = "Credentials used to authenticate a user.")
data class LoginRequest(
    @field:NotBlank
    @field:Email
    @field:Size(max = 255)
    @field:Schema(
        description = "User email address.",
        example = "john@example.com",
        format = "email"
    )
    val email: String,

    @field:NotBlank
    @field:Size(max = 72)
    @field:Schema(
        description = "User password.",
        example = "StrongPassword123",
        format = "password",
        accessMode = Schema.AccessMode.WRITE_ONLY
    )
    val password: String
)
