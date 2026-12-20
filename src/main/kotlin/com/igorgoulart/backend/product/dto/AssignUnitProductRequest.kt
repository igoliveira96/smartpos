package com.igorgoulart.backend.product.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Digits
import java.math.BigDecimal
import java.util.UUID

@Schema(description = "Assign a shared product to a unit and initialize its stock at zero.")
data class AssignUnitProductRequest(
    @field:Schema(description = "Identifier of an active product.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    val productId: UUID,

    @field:DecimalMin("0.00")
    @field:Digits(integer = 10, fraction = 2)
    @field:Schema(description = "Selling price in this unit, with at most two decimal places.", example = "19.90")
    val price: BigDecimal
)
