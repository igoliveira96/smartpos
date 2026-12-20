package com.igorgoulart.backend.payment.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

@Schema(description = "Payment method data. Updates replace all fields.")
data class PaymentMethodRequest(
    @field:NotBlank
    @field:Size(max = 50)
    @field:Schema(description = "Unique code, trimmed and stored in uppercase.", example = "CASH")
    val code: String,

    @field:NotBlank
    @field:Size(max = 100)
    @field:Schema(description = "Display name.", example = "Cash")
    val name: String,

    @field:Schema(description = "Whether this method accepts new payments.", example = "true")
    val active: Boolean = true
)
