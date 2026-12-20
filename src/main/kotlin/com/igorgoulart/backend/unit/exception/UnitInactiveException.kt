package com.igorgoulart.backend.unit.exception

import java.util.UUID

class UnitInactiveException(
    val unitIds: Set<UUID>
) : RuntimeException("One or more units are inactive")
