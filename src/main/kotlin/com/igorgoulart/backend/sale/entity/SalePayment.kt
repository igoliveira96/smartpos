package com.igorgoulart.backend.sale.entity

import com.igorgoulart.backend.payment.entity.PaymentMethod
import jakarta.persistence.*
import org.hibernate.annotations.Immutable
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Immutable
@Table(name = "sale_payments")
class SalePayment(
    @Id
    val id: UUID = UUID.randomUUID(),

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_id", nullable = false, updatable = false)
    val sale: Sale,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_method_id", nullable = false, updatable = false)
    val paymentMethod: PaymentMethod,

    @Column(nullable = false, precision = 14, scale = 2, updatable = false)
    val amount: BigDecimal,

    @Column(name = "received_amount", precision = 14, scale = 2, updatable = false)
    val receivedAmount: BigDecimal? = null,

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now()
)
