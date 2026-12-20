package com.igorgoulart.backend.authorization.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

@Schema(description = "Replacement set of roles for a user.")
data class AssignRolesRequest(

    @field:Size(min = 1, max = 20)
    @field:Schema(
        description = "Role names to assign, trimmed and converted to uppercase. Provide 1 to 20 roles.",
        example = "[\"MANAGER\", \"OPERATOR\"]"
    )
    val roles: Set<@NotBlank String>
)
