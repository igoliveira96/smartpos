package com.igorgoulart.backend.sale.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.Valid
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Digits
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.util.UUID

@Schema(description = "Create a pending sale. Prices and totals are calculated from the unit catalog.")
data class CreateSaleRequest(
    @field:NotBlank
    @field:Size(max = 100)
    @field:Schema(description = "Key scoped to the unit. Reuse only with the same items and discounts.")
    val idempotencyKey: String,

    @field:Valid
    @field:NotEmpty
    @field:Size(min = 1, max = 100)
    @field:Schema(description = "Items to sell. Each catalog product must occur only once.")
    val items: List<CreateSaleItemRequest>,

    @field:DecimalMin("0.00")
    @field:Digits(integer = 12, fraction = 2)
    @field:Schema(description = "Additional sale discount, applied after individual item discounts.", example = "0.00")
    val discount: BigDecimal = BigDecimal("0.00")
)

@Schema(description = "Product quantity and optional item discount.")
data class CreateSaleItemRequest(
    @field:Schema(description = "Shared catalog product identifier, resolved within the sale unit.")
    val productId: UUID,

    @field:DecimalMin(value = "0.000", inclusive = false)
    @field:Digits(integer = 11, fraction = 3)
    @field:Schema(description = "Positive quantity with up to three decimal places.", example = "1.000")
    val quantity: BigDecimal,

    @field:DecimalMin("0.00")
    @field:Digits(integer = 12, fraction = 2)
    @field:Schema(description = "Discount for this entire item line.", example = "0.00")
    val discount: BigDecimal = BigDecimal("0.00")
)
