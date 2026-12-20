package com.igorgoulart.backend.stock.repository

import com.igorgoulart.backend.stock.entity.Stock
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface StockRepository : JpaRepository<Stock, UUID> {
    @EntityGraph(attributePaths = ["unitProduct", "unitProduct.product", "unitProduct.unit"])
    fun findByUnitProductUnitIdAndUnitProductProductId(unitId: UUID, productId: UUID): Stock?
}
