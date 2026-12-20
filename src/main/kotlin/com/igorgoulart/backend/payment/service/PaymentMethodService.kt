package com.igorgoulart.backend.payment.service

import com.igorgoulart.backend.payment.dto.PaymentMethodRequest
import com.igorgoulart.backend.payment.dto.PaymentMethodResponse
import com.igorgoulart.backend.payment.dto.toResponse
import com.igorgoulart.backend.payment.entity.PaymentMethod
import com.igorgoulart.backend.payment.exception.PaymentMethodConflictException
import com.igorgoulart.backend.payment.exception.PaymentMethodNotFoundException
import com.igorgoulart.backend.payment.repository.PaymentMethodRepository
import com.igorgoulart.backend.shared.dto.toPageResponse
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.hibernate.exception.ConstraintViolationException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.validation.annotation.Validated
import java.util.Locale
import java.util.UUID

@Service
@Validated
class PaymentMethodService(private val methods: PaymentMethodRepository) {
    @Transactional
    fun create(@Valid request: PaymentMethodRequest): PaymentMethodResponse {
        val method = PaymentMethod(code = request.code.trim().uppercase(Locale.ROOT), name = request.name.trim())
        applyRequest(method, request)
        return save(method).toResponse()
    }

    @Transactional(readOnly = true)
    fun findAll(@Min(0) page: Int, @Min(1) @Max(100) size: Int) = methods.findAll(
        PageRequest.of(page, size, Sort.by("name", "id"))
    ).map { it.toResponse() }.toPageResponse()

    @Transactional(readOnly = true)
    fun findById(methodId: UUID): PaymentMethodResponse = getMethod(methodId).toResponse()

    @Transactional
    fun update(methodId: UUID, @Valid request: PaymentMethodRequest): PaymentMethodResponse {
        val method = getMethod(methodId)
        applyRequest(method, request)
        return save(method).toResponse()
    }

    private fun getMethod(id: UUID) = methods.findById(id).orElseThrow { PaymentMethodNotFoundException() }

    private fun applyRequest(method: PaymentMethod, request: PaymentMethodRequest) {
        val code = request.code.trim().uppercase(Locale.ROOT)
        if (methods.existsByCodeIgnoreCaseAndIdNot(code, method.id)) throw PaymentMethodConflictException()
        method.code = code
        method.name = request.name.trim()
        method.active = request.active
    }

    private fun save(method: PaymentMethod): PaymentMethod = try {
        methods.saveAndFlush(method)
    } catch (exception: DataIntegrityViolationException) {
        val duplicated = generateSequence<Throwable>(exception) { it.cause }
            .filterIsInstance<ConstraintViolationException>()
            .any { it.constraintName == "uk_payment_methods_code" }
        if (duplicated) throw PaymentMethodConflictException()
        throw exception
    }
}
