package com.igorgoulart.backend.sale.entity

import com.igorgoulart.backend.unit.entity.StoreUnit
import com.igorgoulart.backend.user.entity.User
import jakarta.persistence.*
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(
    name = "sales",
    uniqueConstraints = [
        UniqueConstraint(
            name = "uk_sales_unit_idempotency_key",
            columnNames = ["unit_id", "idempotency_key"]
        )
    ]
)
class Sale(
    @Id
    val id: UUID = UUID.randomUUID(),

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "unit_id", nullable = false, updatable = false)
    val unit: StoreUnit,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false, updatable = false)
    val createdBy: User,

    @Column(name = "idempotency_key", nullable = false, length = 100, updatable = false)
    val idempotencyKey: String,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var status: SaleStatus = SaleStatus.COMPLETED,

    @Column(nullable = false, precision = 14, scale = 2, updatable = false)
    val subtotal: BigDecimal,

    @Column(nullable = false, precision = 14, scale = 2, updatable = false)
    val discount: BigDecimal = BigDecimal("0.00"),

    @Column(nullable = false, precision = 14, scale = 2, updatable = false)
    val total: BigDecimal,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "canceled_by")
    var canceledBy: User? = null,

    @Column(name = "canceled_at")
    var canceledAt: Instant? = null,

    @Column(name = "cancellation_reason", length = 500)
    var cancellationReason: String? = null,

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()
) {
    @PreUpdate
    fun onUpdate() {
        updatedAt = Instant.now()
    }
}

enum class SaleStatus {
    COMPLETED,
    PENDING,
    REFUNDED,
    CANCELED
}
