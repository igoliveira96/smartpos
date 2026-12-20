package com.igorgoulart.backend.stock.dto

import com.igorgoulart.backend.stock.entity.StockMovementType
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Digits
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.math.BigDecimal

@Schema(description = "Append a stock movement and atomically update the balance. Zero quantities are rejected.")
data class CreateStockMovementRequest(
    @field:Schema(description = "ENTRY requires a positive quantity; EXIT a negative quantity; ADJUSTMENT either sign.", example = "ENTRY")
    val type: StockMovementType,

    @field:Digits(integer = 11, fraction = 3)
    @field:Schema(description = "Signed change in stock, with at most three decimal places. Adjustments are differences, not absolute balances.", example = "10.000")
    val quantity: BigDecimal,

    @field:NotBlank
    @field:Size(max = 500)
    @field:Schema(description = "Reason for the movement.", example = "Initial inventory receipt")
    val reason: String
)
