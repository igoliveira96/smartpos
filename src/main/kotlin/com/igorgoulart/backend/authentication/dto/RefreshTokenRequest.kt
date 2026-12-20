package com.igorgoulart.backend.authentication.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern

@Schema(description = "Refresh token used to renew tokens or revoke its session.")
data class RefreshTokenRequest(
    @field:NotBlank
    @field:Pattern(regexp = "[A-Za-z0-9_-]{43}")
    @field:Schema(
        description = "Opaque refresh token. Each successful renewal replaces it; store the latest value securely.",
        example = "abcdefghijklmnopqrstuvwxyz0123456789ABCDEFG",
        accessMode = Schema.AccessMode.WRITE_ONLY
    )
    val refreshToken: String
)
