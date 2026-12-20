package com.igorgoulart.backend.authorization.dto

import io.swagger.v3.oas.annotations.media.Schema
import java.util.UUID

@Schema(description = "System role and its permissions.")
data class RoleResponse(
    @field:Schema(
        description = "Unique identifier.",
        example = "3fa85f64-5717-4562-b3fc-2c963f66afa6"
    )
    val id: UUID,

    @field:Schema(
        description = "Role name.",
        example = "MANAGER"
    )
    val name: String,

    @field:Schema(
        description = "Optional human-readable description.",
        example = "Store manager"
    )
    val description: String?,

    @field:Schema(
        description = "Permission names granted by this role.",
        example = "[\"PRODUCT_READ\", \"ORDER_CREATE\"]"
    )
    val permissions: Set<String>
)
