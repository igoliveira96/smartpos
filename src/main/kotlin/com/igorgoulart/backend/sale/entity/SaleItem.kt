package com.igorgoulart.backend.sale.entity

import com.igorgoulart.backend.product.entity.UnitProduct
import jakarta.persistence.*
import org.hibernate.annotations.Immutable
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Immutable
@Table(name = "sale_items")
class SaleItem(
    @Id
    val id: UUID = UUID.randomUUID(),

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_id", nullable = false, updatable = false)
    val sale: Sale,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "unit_product_id", nullable = false, updatable = false)
    val unitProduct: UnitProduct,

    @Column(name = "product_name", nullable = false, length = 150, updatable = false)
    val productName: String,

    @Column(name = "product_sku", nullable = false, length = 50, updatable = false)
    val productSku: String,

    @Column(nullable = false, precision = 14, scale = 3, updatable = false)
    val quantity: BigDecimal,

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2, updatable = false)
    val unitPrice: BigDecimal,

    @Column(nullable = false, precision = 14, scale = 2, updatable = false)
    val discount: BigDecimal = BigDecimal("0.00"),

    @Column(nullable = false, precision = 14, scale = 2, updatable = false)
    val total: BigDecimal,

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now()
)
