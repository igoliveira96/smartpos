package com.igorgoulart.backend.payment.exception

import com.igorgoulart.backend.shared.exception.ErrorCode
import com.igorgoulart.backend.shared.exception.InventoryException
import org.springframework.http.HttpStatus

class PaymentMethodNotFoundException : InventoryException(
    ErrorCode.PAYMENT_METHOD_NOT_FOUND, HttpStatus.NOT_FOUND, "Payment method not found"
)

class PaymentMethodConflictException : InventoryException(
    ErrorCode.PAYMENT_METHOD_ALREADY_EXISTS, HttpStatus.CONFLICT, "Payment method code already exists"
)

class InactivePaymentMethodException : InventoryException(
    ErrorCode.INACTIVE_PAYMENT_METHOD, HttpStatus.CONFLICT, "Payment method is inactive"
)
