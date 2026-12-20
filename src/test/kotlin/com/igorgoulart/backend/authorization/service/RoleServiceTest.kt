package com.igorgoulart.backend.authorization.service

import com.igorgoulart.backend.authorization.entity.Permission
import com.igorgoulart.backend.authorization.entity.Role
import com.igorgoulart.backend.authorization.repository.RoleRepository
import io.mockk.*
import org.junit.jupiter.api.Test
import kotlin.test.*

class RoleServiceTest {

    private val repository = mockk<RoleRepository>()
    private val service = RoleService(repository)

    @Test
    fun `should return roles with their permissions`() {
        // Given
        val role = Role(
            name = "OPERATOR",
            permissions = mutableSetOf(
                Permission(name = "ORDER_CREATE")
            )
        )

        every {
            repository.findAllByOrderByNameAsc()
        } returns listOf(role)

        // When
        val response = service.findAll()

        // Then
        assertEquals(1, response.size)
        assertEquals(role.id, response.first().id)
        assertEquals("OPERATOR", response.first().name)

        assertEquals(
            setOf("ORDER_CREATE"),
            response.first().permissions
        )
    }

    @Test
    fun `should return empty list when no roles exist`() {
        every {
            repository.findAllByOrderByNameAsc()
        } returns emptyList()

        assertTrue(service.findAll().isEmpty())
    }
}
