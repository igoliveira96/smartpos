package com.igorgoulart.backend.user.repository

import com.igorgoulart.backend.user.entity.User
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface UserRepository : JpaRepository<User, UUID> {

    fun findByEmailIgnoreCase(email: String): User?

    fun existsByEmailIgnoreCase(email: String): Boolean

    @EntityGraph(
        attributePaths = ["roles", "roles.permissions"]
    )
    fun findWithRolesByEmailIgnoreCase(email: String): User?

    @Query(
        """
        SELECT DISTINCT p.name
        FROM User u
        JOIN u.roles r
        JOIN r.permissions p
        WHERE u.id = :userId
        AND u.active = true
        """
    )
    fun findPermissionsByUserId(
        @Param("userId") userId: UUID
    ): Set<String>

    @EntityGraph(attributePaths = ["roles", "roles.permissions"])
    fun findWithRolesById(id: UUID): User?

    @EntityGraph(attributePaths = ["units"])
    fun findWithUnitsById(id: UUID): User?
}
