package com.igorgoulart.backend.sale.repository

import com.igorgoulart.backend.sale.entity.SaleItem
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface SaleItemRepository : JpaRepository<SaleItem, UUID> {
    @EntityGraph(attributePaths = ["unitProduct", "unitProduct.product", "unitProduct.unit"])
    fun findAllBySaleIdOrderById(saleId: UUID): List<SaleItem>
}
