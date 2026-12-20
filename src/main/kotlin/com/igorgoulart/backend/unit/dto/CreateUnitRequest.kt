package com.igorgoulart.backend.unit.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

@Schema(description = "Data required to create a store unit.")
data class CreateUnitRequest(

    @field:NotBlank
    @field:Size(max = 150)
    @field:Schema(
        description = "Unit name.",
        example = "Loja Centro"
    )
    val name: String,

    @field:NotBlank
    @field:Size(max = 50)
    @field:Pattern(
        regexp = "[A-Za-z0-9_-]+",
        message = "Must contain only letters, numbers, underscores or hyphens"
    )
    @field:Schema(
        description = "Unique unit code stored in uppercase.",
        example = "CENTRO"
    )
    val code: String
)
