package com.igorgoulart.backend.authorization.repository

import com.igorgoulart.backend.authorization.entity.Permission
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface PermissionRepository :
    JpaRepository<Permission, UUID> {

    fun findByName(name: String): Permission?

    fun findAllByNameIn(
        names: Collection<String>
    ): List<Permission>
}
