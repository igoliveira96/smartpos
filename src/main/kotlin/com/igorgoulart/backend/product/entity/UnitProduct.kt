package com.igorgoulart.backend.product.entity

import com.igorgoulart.backend.unit.entity.StoreUnit
import jakarta.persistence.*
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(
    name = "unit_products",
    uniqueConstraints = [
        UniqueConstraint(
            name = "uk_unit_products_unit_product",
            columnNames = ["unit_id", "product_id"]
        )
    ]
)
class UnitProduct(

    @Id
    val id: UUID = UUID.randomUUID(),

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "unit_id", nullable = false)
    var unit: StoreUnit,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    var product: Product,

    @Column(nullable = false, precision = 12, scale = 2)
    var price: BigDecimal,

    @Column(nullable = false)
    var active: Boolean = true,

    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()

) {

    @PreUpdate
    fun onUpdate() {
        updatedAt = Instant.now()
    }
}
