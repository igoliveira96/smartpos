package com.igorgoulart.backend.sale.dto

import com.igorgoulart.backend.sale.entity.Sale
import com.igorgoulart.backend.sale.entity.SaleItem
import com.igorgoulart.backend.sale.entity.SalePayment
import com.igorgoulart.backend.sale.entity.SaleStatus
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Schema(description = "Sale header, including original totals and cancellation metadata.")
data class SaleSummaryResponse(
    @field:Schema(description = "Sale identifier.")
    val id: UUID,
    @field:Schema(description = "Store unit identifier.")
    val unitId: UUID,
    @field:Schema(description = "User who created the sale.")
    val createdBy: UUID,
    @field:Schema(description = "Current sale status.")
    val status: SaleStatus,
    @field:Schema(description = "Sum of rounded line subtotals, before all discounts.")
    val subtotal: BigDecimal,
    @field:Schema(description = "Combined item discounts and additional sale discount.")
    val discount: BigDecimal,
    @field:Schema(description = "Subtotal minus combined discounts.")
    val total: BigDecimal,
    @field:Schema(description = "User who canceled the sale, if canceled.")
    val canceledBy: UUID?,
    @field:Schema(description = "Cancellation timestamp in UTC.")
    val canceledAt: Instant?,
    @field:Schema(description = "Cancellation reason.")
    val cancellationReason: String?,
    @field:Schema(description = "Creation timestamp in UTC.")
    val createdAt: Instant,
    @field:Schema(description = "Last update timestamp in UTC.")
    val updatedAt: Instant
)

@Schema(description = "Sale header with immutable item and original payment records.")
data class SaleResponse(
    @field:Schema(description = "Sale header.")
    val sale: SaleSummaryResponse,
    @field:Schema(description = "Product snapshots and prices agreed when the pending sale was created.")
    val items: List<SaleItemResponse>,
    @field:Schema(description = "Original payments. Preserved after cancellation or refund.")
    val payments: List<SalePaymentResponse>
)

@Schema(description = "An immutable sale item snapshot.")
data class SaleItemResponse(
    @field:Schema(description = "Sale item identifier.")
    val id: UUID,
    @field:Schema(description = "Shared catalog product identifier.")
    val productId: UUID,
    @field:Schema(description = "Unit product assignment identifier.")
    val unitProductId: UUID,
    @field:Schema(description = "Product name at sale creation.")
    val productName: String,
    @field:Schema(description = "SKU at sale creation.")
    val productSku: String,
    @field:Schema(description = "Sold quantity.")
    val quantity: BigDecimal,
    @field:Schema(description = "Unit price at sale creation.")
    val unitPrice: BigDecimal,
    @field:Schema(description = "Discount applied to the entire line.")
    val discount: BigDecimal,
    @field:Schema(description = "Rounded line subtotal minus item discount.")
    val total: BigDecimal
)

@Schema(description = "An original manually confirmed payment.")
data class SalePaymentResponse(
    @field:Schema(description = "Sale payment identifier.")
    val id: UUID,
    @field:Schema(description = "Payment method identifier.")
    val paymentMethodId: UUID,
    @field:Schema(description = "Amount applied to the sale.")
    val amount: BigDecimal,
    @field:Schema(description = "Optional amount tendered.")
    val receivedAmount: BigDecimal?,
    @field:Schema(description = "Change due when an amount tendered was provided.")
    val change: BigDecimal?,
    @field:Schema(description = "Payment registration timestamp in UTC.")
    val createdAt: Instant
)

fun Sale.toSummaryResponse() = SaleSummaryResponse(
    id, unit.id, createdBy.id, status, subtotal, discount, total,
    canceledBy?.id, canceledAt, cancellationReason, createdAt, updatedAt
)

fun SaleItem.toResponse() = SaleItemResponse(
    id, unitProduct.product.id, unitProduct.id, productName, productSku, quantity, unitPrice, discount, total
)

fun SalePayment.toResponse() = SalePaymentResponse(
    id, paymentMethod.id, amount, receivedAmount, receivedAmount?.subtract(amount), createdAt
)
