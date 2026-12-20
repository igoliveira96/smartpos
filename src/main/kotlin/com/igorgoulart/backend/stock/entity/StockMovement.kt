package com.igorgoulart.backend.stock.entity

import com.igorgoulart.backend.user.entity.User
import jakarta.persistence.*
import org.hibernate.annotations.Immutable
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Immutable
@Table(name = "stock_movements")
class StockMovement(
    @Id
    val id: UUID = UUID.randomUUID(),

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stock_id", nullable = false, updatable = false)
    val stock: Stock,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    val type: StockMovementType,

    @Column(nullable = false, precision = 14, scale = 3, updatable = false)
    val quantity: BigDecimal,

    @Column(nullable = false, length = 500, updatable = false)
    val reason: String,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false, updatable = false)
    val createdBy: User,

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now()
)
