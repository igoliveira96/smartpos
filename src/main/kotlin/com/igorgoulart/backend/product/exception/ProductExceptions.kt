package com.igorgoulart.backend.product.exception

import com.igorgoulart.backend.shared.exception.ErrorCode
import com.igorgoulart.backend.shared.exception.InventoryException
import org.springframework.http.HttpStatus

class ProductNotFoundException : InventoryException(
    ErrorCode.PRODUCT_NOT_FOUND, HttpStatus.NOT_FOUND, "Product not found"
)

class ProductConflictException(field: String) : InventoryException(
    ErrorCode.PRODUCT_ALREADY_EXISTS, HttpStatus.CONFLICT, "Product $field already exists"
)

class UnitProductNotFoundException : InventoryException(
    ErrorCode.UNIT_PRODUCT_NOT_FOUND, HttpStatus.NOT_FOUND, "Product is not assigned to this unit"
)

class UnitProductConflictException : InventoryException(
    ErrorCode.UNIT_PRODUCT_ALREADY_EXISTS, HttpStatus.CONFLICT, "Product is already assigned to this unit"
)
