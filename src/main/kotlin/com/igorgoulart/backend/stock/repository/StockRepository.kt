package com.igorgoulart.backend.stock.repository

import com.igorgoulart.backend.assistant.dto.LowStockItem
import com.igorgoulart.backend.stock.entity.Stock
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.math.BigDecimal
import java.util.UUID

interface StockRepository : JpaRepository<Stock, UUID> {
    @EntityGraph(attributePaths = ["unitProduct", "unitProduct.product", "unitProduct.unit"])
    fun findByUnitProductUnitIdAndUnitProductProductId(unitId: UUID, productId: UUID): Stock?

    @Query("""
        SELECT new com.igorgoulart.backend.assistant.dto.LowStockItem(
            p.name, s.quantity
        )
        FROM Stock s
        JOIN s.unitProduct up
        JOIN up.product p
        JOIN up.unit u
        WHERE u.id = :unitId
          AND s.quantity < :threshold
          AND up.active = true
          AND p.active = true
          AND u.active = true
        ORDER BY s.quantity ASC
    """)
    fun findLowStock(
        @Param("unitId") unitId: UUID,
        @Param("threshold") threshold: BigDecimal
    ): List<LowStockItem>

    @EntityGraph(attributePaths = ["unitProduct", "unitProduct.product"])
    fun findAllByUnitProductUnitIdAndUnitProductProductNameIgnoreCase(
        unitId: UUID,
        productName: String
    ): List<Stock>
}
