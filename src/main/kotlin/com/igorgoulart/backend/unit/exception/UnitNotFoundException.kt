package com.igorgoulart.backend.unit.exception

import java.util.UUID

class UnitNotFoundException(
    val unitIds: Set<UUID>
) : RuntimeException("One or more units were not found")
