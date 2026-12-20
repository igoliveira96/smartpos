package com.igorgoulart.backend.authorization.exception

class RoleNotFoundException(
    val roles: Set<String>
) : RuntimeException("One or more roles were not found")
