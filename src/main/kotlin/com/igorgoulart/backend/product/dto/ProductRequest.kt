package com.igorgoulart.backend.product.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

@Schema(description = "Product data. PUT replaces all fields, including optional fields and active status.")
data class ProductRequest(
    @field:NotBlank
    @field:Size(max = 150)
    @field:Schema(description = "Product name, trimmed before storage.", example = "Coffee 500g")
    val name: String,

    @field:NotBlank
    @field:Size(max = 50)
    @field:Schema(description = "Unique SKU, trimmed and stored in uppercase.", example = "COFFEE-500")
    val sku: String,

    @field:Size(max = 50)
    @field:Pattern(regexp = ".*\\S.*", message = "Must not be blank when provided")
    @field:Schema(description = "Optional unique barcode, trimmed before storage.", example = "7891234567895")
    val barcode: String? = null,

    @field:Size(max = 1000)
    @field:Schema(description = "Optional product description.", example = "Roasted ground coffee")
    val description: String? = null,

    @field:Schema(description = "Whether the product is active in the shared catalog.", example = "true")
    val active: Boolean = true
)
