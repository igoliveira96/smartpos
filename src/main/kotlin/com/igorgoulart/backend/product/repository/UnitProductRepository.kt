package com.igorgoulart.backend.product.repository

import com.igorgoulart.backend.product.entity.UnitProduct
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface UnitProductRepository : JpaRepository<UnitProduct, UUID> {
    @EntityGraph(attributePaths = ["product", "unit"])
    fun findByUnitIdAndProductId(unitId: UUID, productId: UUID): UnitProduct?

    @EntityGraph(attributePaths = ["product", "unit"])
    fun findAllByUnitId(unitId: UUID, pageable: Pageable): Page<UnitProduct>
}
