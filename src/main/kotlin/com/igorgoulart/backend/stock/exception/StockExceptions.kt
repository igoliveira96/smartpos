package com.igorgoulart.backend.stock.exception

import com.igorgoulart.backend.shared.exception.ErrorCode
import com.igorgoulart.backend.shared.exception.InventoryException
import org.springframework.http.HttpStatus

class StockNotFoundException : InventoryException(
    ErrorCode.STOCK_NOT_FOUND, HttpStatus.NOT_FOUND, "Stock not found for this unit product"
)

class InsufficientStockException : InventoryException(
    ErrorCode.INSUFFICIENT_STOCK, HttpStatus.CONFLICT, "Movement would make stock negative"
)

class InvalidStockMovementException : InventoryException(
    ErrorCode.INVALID_STOCK_MOVEMENT, HttpStatus.BAD_REQUEST,
    "Quantity must be positive for ENTRY, negative for EXIT, and nonzero for ADJUSTMENT"
)

class StockCapacityExceededException : InventoryException(
    ErrorCode.STOCK_CAPACITY_EXCEEDED, HttpStatus.CONFLICT, "Resulting stock exceeds the supported quantity"
)

class InactiveInventoryException : InventoryException(
    ErrorCode.INACTIVE_INVENTORY, HttpStatus.CONFLICT, "Unit, product and unit product must be active"
)
