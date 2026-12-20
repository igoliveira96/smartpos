package com.igorgoulart.backend.user.exception

import java.util.UUID

class UserNotFoundException(
    userId: UUID
) : RuntimeException("User not found: $userId")
