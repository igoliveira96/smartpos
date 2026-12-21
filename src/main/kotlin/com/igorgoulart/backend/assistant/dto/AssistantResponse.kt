package com.igorgoulart.backend.assistant.dto

import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "The assistant's answer to the question.")
data class AssistantResponse(
    @field:Schema(description = "Answer in English.", example = "There are 2 products with fewer than 5 units in stock.")
    val answer: String
)
