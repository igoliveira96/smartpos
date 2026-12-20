package com.igorgoulart.backend.stock.entity

import com.igorgoulart.backend.product.entity.UnitProduct
import jakarta.persistence.*
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "stocks", uniqueConstraints = [
    UniqueConstraint(name = "uk_stocks_unit_product", columnNames = ["unit_product_id"])
])
class Stock(
    @Id
    val id: UUID = UUID.randomUUID(),

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "unit_product_id", nullable = false, updatable = false)
    val unitProduct: UnitProduct,

    @Column(nullable = false, precision = 14, scale = 3)
    var quantity: BigDecimal = BigDecimal("0.000"),

    @Version
    @Column(nullable = false)
    var version: Long = 0L,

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
