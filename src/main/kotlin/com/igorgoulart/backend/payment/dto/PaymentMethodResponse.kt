package com.igorgoulart.backend.payment.dto

import com.igorgoulart.backend.payment.entity.PaymentMethod
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant
import java.util.UUID

@Schema(description = "A configured payment method.")
data class PaymentMethodResponse(
    @field:Schema(description = "Payment method identifier.")
    val id: UUID,
    @field:Schema(description = "Unique uppercase code.")
    val code: String,
    @field:Schema(description = "Display name.")
    val name: String,
    @field:Schema(description = "Whether the method accepts new payments.")
    val active: Boolean,
    @field:Schema(description = "Creation timestamp in UTC.")
    val createdAt: Instant,
    @field:Schema(description = "Last update timestamp in UTC.")
    val updatedAt: Instant
)

fun PaymentMethod.toResponse() = PaymentMethodResponse(id, code, name, active, createdAt, updatedAt)
