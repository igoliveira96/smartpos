package com.igorgoulart.backend.sale.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

@Schema(description = "Reason for cancellation or a full refund with all sold quantities returned to stock.")
data class ReverseSaleRequest(
    @field:NotBlank
    @field:Size(max = 400)
    @field:Schema(description = "Reason recorded in the inventory history, including the sale identifier.")
    val reason: String
)
