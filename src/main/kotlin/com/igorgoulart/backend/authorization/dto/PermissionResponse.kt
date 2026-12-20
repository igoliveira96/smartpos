package com.igorgoulart.backend.authorization.dto

import io.swagger.v3.oas.annotations.media.Schema
import java.util.UUID

@Schema(description = "System permission.")
data class PermissionResponse(
    @field:Schema(
        description = "Unique identifier.",
        example = "3fa85f64-5717-4562-b3fc-2c963f66afa6"
    )
    val id: UUID,

    @field:Schema(
        description = "Permission name.",
        example = "USER_READ"
    )
    val name: String,

    @field:Schema(
        description = "Optional human-readable description.",
        example = "View users"
    )
    val description: String?
)
