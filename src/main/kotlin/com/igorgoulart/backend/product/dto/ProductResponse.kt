package com.igorgoulart.backend.product.dto

import com.igorgoulart.backend.product.entity.Product
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant
import java.util.UUID

@Schema(description = "Shared product catalog details.")
data class ProductResponse(
    @field:Schema(description = "Product identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    val id: UUID,
    @field:Schema(description = "Product name.", example = "Coffee 500g")
    val name: String,
    @field:Schema(description = "Unique SKU stored in uppercase.", example = "COFFEE-500")
    val sku: String,
    @field:Schema(description = "Optional unique barcode.", example = "7891234567895")
    val barcode: String?,
    @field:Schema(description = "Optional product description.", example = "Roasted ground coffee")
    val description: String?,
    @field:Schema(description = "Whether the product is active in the shared catalog.", example = "true")
    val active: Boolean,
    @field:Schema(description = "Creation timestamp in UTC.", example = "2026-12-14T12:00:00Z")
    val createdAt: Instant,
    @field:Schema(description = "Last update timestamp in UTC.", example = "2026-12-14T12:00:00Z")
    val updatedAt: Instant
)

fun Product.toResponse() = ProductResponse(id, name, sku, barcode, description, active, createdAt, updatedAt)
