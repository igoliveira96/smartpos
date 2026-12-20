package com.igorgoulart.backend.shared.exception

import com.igorgoulart.backend.authentication.exception.InvalidRefreshTokenException
import com.igorgoulart.backend.user.exception.EmailAlreadyExistsException
import com.igorgoulart.backend.user.exception.InvalidPasswordException
import com.igorgoulart.backend.authorization.exception.RoleNotFoundException
import com.igorgoulart.backend.unit.exception.UnitCodeAlreadyExistsException
import com.igorgoulart.backend.unit.exception.UnitInactiveException
import com.igorgoulart.backend.unit.exception.UnitNotFoundException
import com.igorgoulart.backend.user.exception.UserNotFoundException
import jakarta.validation.ConstraintViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.dao.OptimisticLockingFailureException
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.security.authentication.BadCredentialsException
import org.springframework.security.authentication.DisabledException
import org.springframework.security.core.AuthenticationException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.HandlerMethodValidationException
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(InventoryException::class)
    fun handleInventory(exception: InventoryException): ProblemDetail = createProblemDetail(
        status = exception.status,
        code = exception.code,
        detail = exception.message ?: "Inventory operation failed"
    )

    @ExceptionHandler(OptimisticLockingFailureException::class)
    fun handleConcurrentStockUpdate(exception: OptimisticLockingFailureException): ProblemDetail = createProblemDetail(
        status = HttpStatus.CONFLICT,
        code = ErrorCode.CONCURRENT_STOCK_UPDATE,
        detail = "Stock changed concurrently. Reload the balance before retrying the movement."
    )

    @ExceptionHandler(
        HttpMessageNotReadableException::class,
        MethodArgumentTypeMismatchException::class,
        HandlerMethodValidationException::class,
        ConstraintViolationException::class
    )
    fun handleMalformedRequest(exception: Exception): ProblemDetail = createProblemDetail(
        status = HttpStatus.BAD_REQUEST,
        code = ErrorCode.VALIDATION_ERROR,
        detail = "Invalid request body or parameter"
    )

    @ExceptionHandler(EmailAlreadyExistsException::class)
    fun handleEmailAlreadyExists(
        exception: EmailAlreadyExistsException
    ): ProblemDetail {
        return createProblemDetail(
            status = HttpStatus.CONFLICT,
            code = ErrorCode.EMAIL_ALREADY_EXISTS,
            detail = "Email already exists"
        )
    }

    @ExceptionHandler(InvalidPasswordException::class)
    fun handleInvalidPassword(
        exception: InvalidPasswordException
    ): ProblemDetail {
        return createProblemDetail(
            status = HttpStatus.BAD_REQUEST,
            code = ErrorCode.INVALID_PASSWORD,
            detail = "Invalid password length"
        )
    }

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(
        exception: MethodArgumentNotValidException
    ): ProblemDetail {

        val errors = exception.bindingResult.fieldErrors.map {
            mapOf(
                "field" to it.field,
                "message" to (it.defaultMessage ?: "Invalid value")
            )
        }

        return createProblemDetail(
            status = HttpStatus.BAD_REQUEST,
            code = ErrorCode.VALIDATION_ERROR,
            detail = "Request validation failed"
        ).apply {
            setProperty("errors", errors)
        }
    }

    @ExceptionHandler(UserNotFoundException::class)
    fun handleUserNotFound(
        exception: UserNotFoundException
    ): ProblemDetail {
        return createProblemDetail(
            status = HttpStatus.NOT_FOUND,
            code = ErrorCode.USER_NOT_FOUND,
            detail = "User not found"
        )
    }

    @ExceptionHandler(RoleNotFoundException::class)
    fun handleRoleNotFound(
        exception: RoleNotFoundException
    ): ProblemDetail {
        return createProblemDetail(
            status = HttpStatus.BAD_REQUEST,
            code = ErrorCode.ROLE_NOT_FOUND,
            detail = "One or more roles were not found"
        ).apply {
            setProperty("roles", exception.roles)
        }
    }

    @ExceptionHandler(
        BadCredentialsException::class,
        DisabledException::class
    )
    fun handleInvalidCredentials(
        exception: AuthenticationException
    ): ProblemDetail {
        return createProblemDetail(
            status = HttpStatus.UNAUTHORIZED,
            code = ErrorCode.INVALID_CREDENTIALS,
            detail = "Invalid credentials"
        )
    }

    @ExceptionHandler(InvalidRefreshTokenException::class)
    fun handleInvalidRefreshToken(
        exception: InvalidRefreshTokenException
    ): ProblemDetail {
        return createProblemDetail(
            status = HttpStatus.UNAUTHORIZED,
            code = ErrorCode.INVALID_REFRESH_TOKEN,
            detail = "Invalid refresh token"
        )
    }

    @ExceptionHandler(UnitCodeAlreadyExistsException::class)
    fun handleUnitCodeAlreadyExists(
        exception: UnitCodeAlreadyExistsException
    ): ProblemDetail {
        return createProblemDetail(
            status = HttpStatus.CONFLICT,
            code = ErrorCode.UNIT_CODE_ALREADY_EXISTS,
            detail = "Unit code already exists"
        )
    }

    @ExceptionHandler(UnitNotFoundException::class)
    fun handleUnitNotFound(exception: UnitNotFoundException): ProblemDetail {
        return createProblemDetail(
            status = HttpStatus.BAD_REQUEST,
            code = ErrorCode.UNIT_NOT_FOUND,
            detail = "One or more units were not found"
        ).apply {
            setProperty("unitIds", exception.unitIds)
        }
    }

    @ExceptionHandler(UnitInactiveException::class)
    fun handleUnitInactive(exception: UnitInactiveException): ProblemDetail {
        return createProblemDetail(
            status = HttpStatus.BAD_REQUEST,
            code = ErrorCode.UNIT_INACTIVE,
            detail = "One or more units are inactive"
        ).apply {
            setProperty("unitIds", exception.unitIds)
        }
    }

    private fun createProblemDetail(
        status: HttpStatus,
        code: ErrorCode,
        detail: String
    ): ProblemDetail {

        return ProblemDetail
            .forStatusAndDetail(status, detail)
            .apply {
                setProperty("code", code.name)
            }
    }
}
