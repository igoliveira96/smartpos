package com.igorgoulart.backend.shared.exception

import org.springframework.http.HttpStatus

abstract class InventoryException(
    val code: ErrorCode,
    val status: HttpStatus,
    message: String
) : RuntimeException(message)
