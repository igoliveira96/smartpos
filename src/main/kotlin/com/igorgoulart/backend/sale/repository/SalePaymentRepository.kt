package com.igorgoulart.backend.sale.repository

import com.igorgoulart.backend.sale.entity.SalePayment
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface SalePaymentRepository : JpaRepository<SalePayment, UUID> {
    @EntityGraph(attributePaths = ["paymentMethod"])
    fun findAllBySaleIdOrderById(saleId: UUID): List<SalePayment>
}
