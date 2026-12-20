package com.igorgoulart.backend.sale.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.Valid
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Digits
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.util.UUID

@Schema(description = "Complete a pending sale and record manually confirmed payments. No provider is charged.")
data class CompleteSaleRequest(
    @field:Valid
    @field:Size(max = 100)
    @field:Schema(description = "Payments whose applied amounts must equal the sale total. May be empty for a zero total.")
    val payments: List<CreateSalePaymentRequest>
)

@Schema(description = "A manually confirmed payment applied to the sale.")
data class CreateSalePaymentRequest(
    @field:Schema(description = "Active payment method identifier.")
    val paymentMethodId: UUID,

    @field:DecimalMin(value = "0.00", inclusive = false)
    @field:Digits(integer = 12, fraction = 2)
    @field:Schema(description = "Amount applied to the sale, excluding change.", example = "20.00")
    val amount: BigDecimal,

    @field:DecimalMin("0.00")
    @field:Digits(integer = 12, fraction = 2)
    @field:Schema(description = "Optional amount tendered; must cover the applied amount. Change is the difference.", example = "50.00")
    val receivedAmount: BigDecimal? = null
)
