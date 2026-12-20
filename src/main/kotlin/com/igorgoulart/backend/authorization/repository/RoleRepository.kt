package com.igorgoulart.backend.authorization.repository

import com.igorgoulart.backend.authorization.entity.Role
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface RoleRepository : JpaRepository<Role, UUID> {

    fun findByName(name: String): Role?

    fun existsByName(name: String): Boolean

    @EntityGraph(attributePaths = ["permissions"])
    fun findAllByNameIn(
        names: Collection<String>
    ): List<Role>

    @EntityGraph(attributePaths = ["permissions"])
    fun findAllByOrderByNameAsc(): List<Role>
}
