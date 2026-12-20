package com.igorgoulart.backend.product.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Digits
import java.math.BigDecimal

@Schema(description = "Replace the selling price and active status of an existing unit product.")
data class UpdateUnitProductRequest(
    @field:DecimalMin("0.00")
    @field:Digits(integer = 10, fraction = 2)
    @field:Schema(description = "Selling price in this unit, with at most two decimal places.", example = "19.90")
    val price: BigDecimal,

    @field:Schema(description = "Whether the product is active in this unit.", example = "true")
    val active: Boolean
)
