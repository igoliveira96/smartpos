package com.igorgoulart.backend.stock.repository

import com.igorgoulart.backend.stock.entity.StockMovement
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface StockMovementRepository : JpaRepository<StockMovement, UUID> {
    fun findAllByStockId(stockId: UUID, pageable: Pageable): Page<StockMovement>
}
