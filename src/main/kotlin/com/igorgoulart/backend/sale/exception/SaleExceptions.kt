package com.igorgoulart.backend.sale.exception

import com.igorgoulart.backend.sale.entity.SaleStatus
import com.igorgoulart.backend.shared.exception.ErrorCode
import com.igorgoulart.backend.shared.exception.InventoryException
import org.springframework.http.HttpStatus

class SaleNotFoundException : InventoryException(
    ErrorCode.SALE_NOT_FOUND, HttpStatus.NOT_FOUND, "Sale not found in this unit"
)

class InvalidSaleException(message: String) : InventoryException(
    ErrorCode.INVALID_SALE, HttpStatus.BAD_REQUEST, message
)

class InvalidSaleStatusException(current: SaleStatus, target: SaleStatus) : InventoryException(
    ErrorCode.INVALID_SALE_STATUS, HttpStatus.CONFLICT, "Cannot change sale status from $current to $target"
)

class InvalidSalePaymentException(message: String) : InventoryException(
    ErrorCode.INVALID_SALE_PAYMENT, HttpStatus.CONFLICT, message
)

class SaleIdempotencyConflictException : InventoryException(
    ErrorCode.SALE_IDEMPOTENCY_CONFLICT, HttpStatus.CONFLICT,
    "Sale idempotency key already exists. Retry the same request or use a new key for a different sale"
)

class SaleAccessDeniedException : InventoryException(
    ErrorCode.SALE_ACCESS_DENIED, HttpStatus.FORBIDDEN, "An active user with access to this unit is required"
)
