package com.igorgoulart.backend.stock.entity

import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "Stock movement direction: positive ENTRY, negative EXIT, or signed ADJUSTMENT.")
enum class StockMovementType {
    ENTRY,
    EXIT,
    ADJUSTMENT
}
