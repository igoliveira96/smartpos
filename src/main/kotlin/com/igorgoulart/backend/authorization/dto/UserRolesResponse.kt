package com.igorgoulart.backend.authorization.dto

import io.swagger.v3.oas.annotations.media.Schema
import java.util.UUID

@Schema(description = "User roles and effective permissions. Inactive users have no effective permissions.")
data class UserRolesResponse(
    @field:Schema(
        description = "User identifier.",
        example = "3fa85f64-5717-4562-b3fc-2c963f66afa6"
    )
    val userId: UUID,

    @field:Schema(
        description = "Role names assigned to the user.",
        example = "[\"MANAGER\", \"OPERATOR\"]"
    )
    val roles: Set<String>,

    @field:Schema(
        description = "Effective permission names. Empty when the user is inactive.",
        example = "[\"PRODUCT_READ\", \"ORDER_CREATE\"]"
    )
    val permissions: Set<String>
)
