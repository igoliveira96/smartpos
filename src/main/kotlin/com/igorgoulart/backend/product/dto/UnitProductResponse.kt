package com.igorgoulart.backend.product.dto

import com.igorgoulart.backend.product.entity.UnitProduct
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Schema(description = "Product assignment with the selling price and active status for one unit.")
data class UnitProductResponse(
    @field:Schema(description = "Unit product identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    val id: UUID,
    @field:Schema(description = "Store unit identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    val unitId: UUID,
    @field:Schema(description = "Shared product details.")
    val product: ProductResponse,
    @field:Schema(description = "Selling price in this unit.", example = "19.90")
    val price: BigDecimal,
    @field:Schema(description = "Whether this assignment is active.", example = "true")
    val active: Boolean,
    @field:Schema(description = "Creation timestamp in UTC.", example = "2026-12-14T12:00:00Z")
    val createdAt: Instant,
    @field:Schema(description = "Last update timestamp in UTC.", example = "2026-12-14T12:00:00Z")
    val updatedAt: Instant
)

fun UnitProduct.toResponse() = UnitProductResponse(id, unit.id, product.toResponse(), price, active, createdAt, updatedAt)
