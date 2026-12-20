package com.igorgoulart.backend.unit.repository

import com.igorgoulart.backend.unit.entity.StoreUnit
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface UnitRepository : JpaRepository<StoreUnit, UUID> {

    fun existsByCodeIgnoreCase(code: String): Boolean
}