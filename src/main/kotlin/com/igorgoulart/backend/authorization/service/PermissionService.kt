package com.igorgoulart.backend.authorization.service

import com.igorgoulart.backend.authorization.dto.PermissionResponse
import com.igorgoulart.backend.authorization.repository.PermissionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class PermissionService(
    private val permissionRepository: PermissionRepository
) {

    @Transactional(readOnly = true)
    fun findAll(): List<PermissionResponse> {
        return permissionRepository.findAll()
            .sortedBy { it.name }
            .map { permission ->
                PermissionResponse(
                    id = permission.id,
                    name = permission.name,
                    description = permission.description
                )
            }
    }
}
