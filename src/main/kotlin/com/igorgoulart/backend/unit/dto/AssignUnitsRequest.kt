package com.igorgoulart.backend.unit.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Size
import java.util.UUID

@Schema(description = "Replacement set of active units for a user. An empty set removes all assignments.")
data class AssignUnitsRequest(
    @field:Size(max = 100)
    @field:Schema(
        description = "Identifiers of active units to assign. An empty set removes all assignments.",
        example = "[\"3fa85f64-5717-4562-b3fc-2c963f66afa6\"]"
    )
    val unitIds: Set<UUID>
)
