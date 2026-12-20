package com.igorgoulart.backend.unit.service

import com.igorgoulart.backend.unit.dto.AssignUnitsRequest
import com.igorgoulart.backend.unit.entity.StoreUnit
import com.igorgoulart.backend.unit.exception.UnitInactiveException
import com.igorgoulart.backend.unit.exception.UnitNotFoundException
import com.igorgoulart.backend.unit.repository.UnitRepository
import com.igorgoulart.backend.user.entity.User
import com.igorgoulart.backend.user.exception.UserNotFoundException
import com.igorgoulart.backend.user.repository.UserRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class UnitServiceTest {

    private val unitRepository = mockk<UnitRepository>()
    private val userRepository = mockk<UserRepository>()
    private val service = UnitService(unitRepository, userRepository)

    private fun user(vararg units: StoreUnit) = User(
        name = "John Smith",
        email = "john@example.com",
        passwordHash = "encoded-password",
        units = units.toMutableSet()
    )

    @Test
    fun `should return user units as DTOs`() {
        val unit = StoreUnit(name = "Centro", code = "CENTRO")
        val user = user(unit)
        every { userRepository.findWithUnitsById(user.id) } returns user

        val response = service.findByUserId(user.id)

        assertEquals(user.id, response.userId)
        val actual = response.units.single()
        assertEquals(unit.id, actual.id)
        assertEquals(unit.name, actual.name)
        assertEquals(unit.code, actual.code)
        assertEquals(unit.active, actual.active)
        assertEquals(unit.createdAt, actual.createdAt)
        assertEquals(unit.updatedAt, actual.updatedAt)
    }

    @Test
    fun `should return an empty list for user without units`() {
        val user = user()
        every { userRepository.findWithUnitsById(user.id) } returns user

        assertTrue(service.findByUserId(user.id).units.isEmpty())
    }

    @Test
    fun `should reject lookup for nonexistent user`() {
        val userId = UUID.randomUUID()
        every { userRepository.findWithUnitsById(userId) } returns null

        assertFailsWith<UserNotFoundException> { service.findByUserId(userId) }
    }

    @Test
    fun `should replace existing units and return assigned units`() {
        val previous = StoreUnit(name = "Anterior", code = "ANTERIOR")
        val center = StoreUnit(name = "Centro", code = "CENTRO")
        val north = StoreUnit(name = "Norte", code = "NORTE")
        val user = user(previous)
        val request = AssignUnitsRequest(setOf(center.id, north.id))
        every { userRepository.findWithUnitsById(user.id) } returns user
        every { unitRepository.findAllById(request.unitIds) } returns listOf(center, north)

        val response = service.assignUnits(user.id, request)

        assertEquals(setOf(center, north), user.units)
        assertEquals(user.id, response.userId)
        assertEquals(request.unitIds, response.units.map { it.id }.toSet())
    }

    @Test
    fun `should clear all units when assignment is empty`() {
        val user = user(StoreUnit(name = "Centro", code = "CENTRO"))
        every { userRepository.findWithUnitsById(user.id) } returns user
        every { unitRepository.findAllById(emptySet<UUID>()) } returns emptyList()

        val response = service.assignUnits(user.id, AssignUnitsRequest(emptySet()))

        assertTrue(user.units.isEmpty())
        assertTrue(response.units.isEmpty())
    }

    @Test
    fun `should reject assignment for nonexistent user before querying units`() {
        val userId = UUID.randomUUID()
        every { userRepository.findWithUnitsById(userId) } returns null

        assertFailsWith<UserNotFoundException> {
            service.assignUnits(userId, AssignUnitsRequest(setOf(UUID.randomUUID())))
        }

        verify(exactly = 0) { unitRepository.findAllById(any()) }
    }

    @Test
    fun `should preserve existing units when a requested unit does not exist`() {
        val previous = StoreUnit(name = "Anterior", code = "ANTERIOR")
        val center = StoreUnit(name = "Centro", code = "CENTRO")
        val missingId = UUID.randomUUID()
        val user = user(previous)
        val request = AssignUnitsRequest(setOf(center.id, missingId))
        every { userRepository.findWithUnitsById(user.id) } returns user
        every { unitRepository.findAllById(request.unitIds) } returns listOf(center)

        val exception = assertFailsWith<UnitNotFoundException> {
            service.assignUnits(user.id, request)
        }

        assertEquals(setOf(missingId), exception.unitIds)
        assertEquals(setOf(previous), user.units)
    }

    @Test
    fun `should preserve existing units when a requested unit is inactive`() {
        val previous = StoreUnit(name = "Anterior", code = "ANTERIOR")
        val center = StoreUnit(name = "Centro", code = "CENTRO")
        val inactive = StoreUnit(name = "Inativa", code = "INATIVA", active = false)
        val user = user(previous)
        val request = AssignUnitsRequest(setOf(center.id, inactive.id))
        every { userRepository.findWithUnitsById(user.id) } returns user
        every { unitRepository.findAllById(request.unitIds) } returns listOf(center, inactive)

        val exception = assertFailsWith<UnitInactiveException> {
            service.assignUnits(user.id, request)
        }

        assertEquals(setOf(inactive.id), exception.unitIds)
        assertEquals(setOf(previous), user.units)
    }
}
