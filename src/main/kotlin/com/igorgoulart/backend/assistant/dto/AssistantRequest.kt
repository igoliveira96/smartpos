package com.igorgoulart.backend.assistant.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

@Schema(description = "A question for the SmartPOS assistant.")
data class AssistantRequest(
    @field:NotBlank
    @field:Size(max = 2000)
    @field:Schema(description = "Question in natural language.", example = "Quais produtos estão com estoque abaixo de 5 unidades?")
    val message: String
)
