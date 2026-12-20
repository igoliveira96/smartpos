package com.igorgoulart.backend.stock.dto

import com.igorgoulart.backend.stock.entity.StockMovement
import com.igorgoulart.backend.stock.entity.StockMovementType
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Schema(description = "An append-only stock movement attributed to the authenticated user.")
data class StockMovementResponse(
    @field:Schema(description = "Movement identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    val id: UUID,
    @field:Schema(description = "Stock identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    val stockId: UUID,
    @field:Schema(description = "Movement type.", example = "ENTRY")
    val type: StockMovementType,
    @field:Schema(description = "Signed change applied to the stock balance.", example = "10.000")
    val quantity: BigDecimal,
    @field:Schema(description = "Reason for the movement.", example = "Initial inventory receipt")
    val reason: String,
    @field:Schema(description = "Identifier of the user responsible for the movement, taken from the access token.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    val createdBy: UUID,
    @field:Schema(description = "Creation timestamp in UTC.", example = "2026-12-14T12:00:00Z")
    val createdAt: Instant
)

fun StockMovement.toResponse() = StockMovementResponse(id, stock.id, type, quantity, reason, createdBy.id, createdAt)
