package com.igorgoulart.backend.stock.dto

import com.igorgoulart.backend.stock.entity.Stock
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Schema(description = "Current stock balance for a product in one unit.")
data class StockResponse(
    @field:Schema(description = "Stock identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    val id: UUID,
    @field:Schema(description = "Unit product identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    val unitProductId: UUID,
    @field:Schema(description = "Nonnegative stock balance.", example = "10.000")
    val quantity: BigDecimal,
    @field:Schema(description = "Version used internally for optimistic concurrency control.", example = "1")
    val version: Long,
    @field:Schema(description = "Creation timestamp in UTC.", example = "2026-12-14T12:00:00Z")
    val createdAt: Instant,
    @field:Schema(description = "Last balance update timestamp in UTC.", example = "2026-12-14T12:00:00Z")
    val updatedAt: Instant
)

fun Stock.toResponse() = StockResponse(id, unitProduct.id, quantity, version, createdAt, updatedAt)
