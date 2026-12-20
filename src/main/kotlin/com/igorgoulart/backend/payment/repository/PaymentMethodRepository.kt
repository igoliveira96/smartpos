package com.igorgoulart.backend.payment.repository

import com.igorgoulart.backend.payment.entity.PaymentMethod
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface PaymentMethodRepository : JpaRepository<PaymentMethod, UUID> {
    fun existsByCodeIgnoreCaseAndIdNot(code: String, id: UUID): Boolean
}
