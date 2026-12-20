package com.igorgoulart.backend.unit.dto

import io.swagger.v3.oas.annotations.media.Schema
import java.util.UUID

@Schema(description = "Units assigned to a user.")
data class UserUnitsResponse(
    @field:Schema(
        description = "User identifier.",
        example = "3fa85f64-5717-4562-b3fc-2c963f66afa6"
    )
    val userId: UUID,

    @field:Schema(
        description = "Units assigned to the user."
    )
    val units: List<UnitResponse>
)
