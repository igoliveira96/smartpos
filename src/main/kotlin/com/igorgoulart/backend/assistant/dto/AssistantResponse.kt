package com.igorgoulart.backend.assistant.dto

import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "The assistant's answer to the question.")
data class AssistantResponse(
    @field:Schema(description = "Answer in Portuguese.", example = "Há 2 produtos com estoque abaixo de 5 unidades.")
    val answer: String
)
