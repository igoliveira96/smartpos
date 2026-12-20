package com.igorgoulart.backend.authorization.service

import com.igorgoulart.backend.authorization.dto.RoleResponse
import com.igorgoulart.backend.authorization.repository.RoleRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class RoleService(
    private val roleRepository: RoleRepository
) {

    @Transactional(readOnly = true)
    fun findAll(): List<RoleResponse> {
        return roleRepository
            .findAllByOrderByNameAsc()
            .map { role ->
                RoleResponse(
                    id = role.id,
                    name = role.name,
                    description = role.description,
                    permissions = role.permissions
                        .map { it.name }
                        .toSet()
                )
            }
    }
}
