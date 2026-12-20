package com.igorgoulart.backend.unit.service

import com.igorgoulart.backend.unit.dto.AssignUnitsRequest
import com.igorgoulart.backend.unit.dto.CreateUnitRequest
import com.igorgoulart.backend.unit.dto.UnitResponse
import com.igorgoulart.backend.unit.dto.UserUnitsResponse
import com.igorgoulart.backend.unit.entity.StoreUnit
import com.igorgoulart.backend.unit.exception.UnitCodeAlreadyExistsException
import com.igorgoulart.backend.unit.exception.UnitInactiveException
import com.igorgoulart.backend.unit.exception.UnitNotFoundException
import com.igorgoulart.backend.unit.repository.UnitRepository
import com.igorgoulart.backend.user.entity.User
import com.igorgoulart.backend.user.exception.UserNotFoundException
import com.igorgoulart.backend.user.repository.UserRepository
import org.hibernate.exception.ConstraintViolationException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.Locale
import java.util.UUID

@Service
class UnitService(
    private val unitRepository: UnitRepository,
    private val userRepository: UserRepository,
) {

    @Transactional
    fun create(request: CreateUnitRequest): UnitResponse {

        val code = request.code.uppercase(Locale.ROOT)

        if (unitRepository.existsByCodeIgnoreCase(code)) {
            throw UnitCodeAlreadyExistsException()
        }

        val unit = StoreUnit(
            name = request.name.trim(),
            code = code
        )

        val savedUnit = try {
            unitRepository.saveAndFlush(unit)
        } catch (exception: DataIntegrityViolationException) {

            val duplicatedCode = generateSequence<Throwable>(exception) {
                it.cause
            }
                .filterIsInstance<ConstraintViolationException>()
                .any { it.constraintName == "uk_units_code" }

            if (duplicatedCode) {
                throw UnitCodeAlreadyExistsException()
            }

            throw exception
        }

        return savedUnit.toResponse()
    }

    @Transactional(readOnly = true)
    fun findByUserId(userId: UUID): UserUnitsResponse {
        val user = userRepository.findWithUnitsById(userId)
            ?: throw UserNotFoundException(userId)
        return user.toResponse()
    }

    @Transactional
    fun assignUnits(
        userId: UUID,
        request: AssignUnitsRequest
    ): UserUnitsResponse {
        val user = userRepository.findWithUnitsById(userId)
            ?: throw UserNotFoundException(userId)

        val units = unitRepository.findAllById(request.unitIds)
        val foundIds = units.map { it.id }.toSet()
        val missingIds = request.unitIds - foundIds

        if (missingIds.isNotEmpty()) {
            throw UnitNotFoundException(missingIds)
        }

        val inactiveIds = units.filter { !it.active }.map { it.id }.toSet()

        if (inactiveIds.isNotEmpty()) {
            throw UnitInactiveException(inactiveIds)
        }

        user.units.clear()
        user.units.addAll(units)

        return user.toResponse()
    }

    private fun StoreUnit.toResponse() = UnitResponse(
        id = id,
        name = name,
        code = code,
        active = active,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun User.toResponse() = UserUnitsResponse(
        userId = id,
        units = units.map { it.toResponse() }
    )
}
