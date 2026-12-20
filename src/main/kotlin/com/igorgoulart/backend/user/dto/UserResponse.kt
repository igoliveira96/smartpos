package com.igorgoulart.backend.user.dto

import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant
import java.util.UUID

@Schema(description = "User profile without password information.")
data class UserResponse(
    @field:Schema(
        description = "Unique identifier.",
        example = "3fa85f64-5717-4562-b3fc-2c963f66afa6"
    )
    val id: UUID,

    @field:Schema(
        description = "User full name.",
        example = "John Smith"
    )
    val name: String,

    @field:Schema(
        description = "User email address.",
        example = "john@example.com",
        format = "email"
    )
    val email: String,

    @field:Schema(
        description = "Whether this record is active.",
        example = "true"
    )
    val active: Boolean,

    @field:Schema(
        description = "Creation timestamp in UTC.",
        example = "2026-12-14T12:00:00Z"
    )
    val createdAt: Instant,

    @field:Schema(
        description = "Last update timestamp in UTC.",
        example = "2026-12-14T12:00:00Z"
    )
    val updatedAt: Instant
)
