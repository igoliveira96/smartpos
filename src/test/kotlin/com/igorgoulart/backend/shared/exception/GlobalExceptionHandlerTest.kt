package com.igorgoulart.backend.shared.exception

import com.igorgoulart.backend.unit.exception.UnitInactiveException
import com.igorgoulart.backend.unit.exception.UnitNotFoundException
import com.igorgoulart.backend.user.exception.EmailAlreadyExistsException
import com.igorgoulart.backend.user.exception.InvalidPasswordException
import org.junit.jupiter.api.Test
import org.springframework.orm.ObjectOptimisticLockingFailureException
import com.igorgoulart.backend.stock.entity.Stock
import java.util.UUID
import kotlin.test.assertEquals

class GlobalExceptionHandlerTest {

    private val handler = GlobalExceptionHandler()

    @Test
    fun `should return conflict for a concurrent stock update`() {
        val response = handler.handleConcurrentStockUpdate(
            ObjectOptimisticLockingFailureException(Stock::class.java, UUID.randomUUID())
        )
        assertEquals(409, response.status)
        assertEquals(ErrorCode.CONCURRENT_STOCK_UPDATE.name, response.properties?.get("code"))
    }

    @Test
    fun `should identify nonexistent units in bad request response`() {
        val unitIds = setOf(UUID.randomUUID())
        val response = handler.handleUnitNotFound(UnitNotFoundException(unitIds))

        assertEquals(400, response.status)
        assertEquals(ErrorCode.UNIT_NOT_FOUND.name, response.properties?.get("code"))
        assertEquals(unitIds, response.properties?.get("unitIds"))
    }

    @Test
    fun `should identify inactive units in bad request response`() {
        val unitIds = setOf(UUID.randomUUID())
        val response = handler.handleUnitInactive(UnitInactiveException(unitIds))

        assertEquals(400, response.status)
        assertEquals(ErrorCode.UNIT_INACTIVE.name, response.properties?.get("code"))
        assertEquals(unitIds, response.properties?.get("unitIds"))
    }

    @Test
    fun `should return conflict when email already exists`() {
        val response = handler.handleEmailAlreadyExists(
            EmailAlreadyExistsException()
        )

        assertEquals(409, response.status)

        assertEquals(
            "Email already exists",
            response.detail
        )

        assertEquals(
            ErrorCode.EMAIL_ALREADY_EXISTS.name,
            response.properties?.get("code")
        )
    }

    @Test
    fun `should return bad request when password is invalid`() {
        val response = handler.handleInvalidPassword(
            InvalidPasswordException()
        )

        assertEquals(400, response.status)

        assertEquals(
            ErrorCode.INVALID_PASSWORD.name,
            response.properties?.get("code")
        )
    }
}
