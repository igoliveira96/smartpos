package com.igorgoulart.backend.authorization.service

import com.igorgoulart.backend.authorization.entity.Permission
import com.igorgoulart.backend.authorization.repository.PermissionRepository
import io.mockk.*
import org.junit.jupiter.api.Test
import kotlin.test.*

class PermissionServiceTest {

    private val repository = mockk<PermissionRepository>()
    private val service = PermissionService(repository)

    @Test
    fun `should return permissions ordered by name`() {
        // Given
        val permissions = listOf(
            Permission(name = "USER_CREATE"),
            Permission(name = "ORDER_CREATE")
        )

        every {
            repository.findAll()
        } returns permissions

        // When
        val response = service.findAll()

        // Then
        assertEquals(
            listOf("ORDER_CREATE", "USER_CREATE"),
            response.map { it.name }
        )
    }

    @Test
    fun `should return empty list when no permissions exist`() {
        every {
            repository.findAll()
        } returns emptyList()

        assertTrue(service.findAll().isEmpty())
    }
}
