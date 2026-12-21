package com.igorgoulart.backend.assistant.dto

import java.math.BigDecimal

data class LowStockItem(
    val name: String,
    val quantity: BigDecimal
)
