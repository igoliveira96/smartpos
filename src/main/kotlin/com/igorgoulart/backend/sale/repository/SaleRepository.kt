package com.igorgoulart.backend.sale.repository

import com.igorgoulart.backend.sale.entity.Sale
import jakarta.persistence.LockModeType
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface SaleRepository : JpaRepository<Sale, UUID> {
    fun findAllByUnitId(unitId: UUID, pageable: Pageable): Page<Sale>
    fun findByIdAndUnitId(id: UUID, unitId: UUID): Sale?
    fun findByUnitIdAndIdempotencyKey(unitId: UUID, idempotencyKey: String): Sale?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Sale s WHERE s.id = :saleId AND s.unit.id = :unitId")
    fun findForUpdate(@Param("unitId") unitId: UUID, @Param("saleId") saleId: UUID): Sale?
}
