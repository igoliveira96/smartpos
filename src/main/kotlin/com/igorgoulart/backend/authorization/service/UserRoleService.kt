package com.igorgoulart.backend.authorization.service

import com.igorgoulart.backend.authorization.dto.AssignRolesRequest
import com.igorgoulart.backend.authorization.dto.UserRolesResponse
import com.igorgoulart.backend.authorization.repository.RoleRepository
import com.igorgoulart.backend.user.entity.User
import com.igorgoulart.backend.authorization.exception.RoleNotFoundException
import com.igorgoulart.backend.user.exception.UserNotFoundException
import com.igorgoulart.backend.user.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class UserRoleService(
    private val userRepository: UserRepository,
    private val roleRepository: RoleRepository
) {

    @Transactional(readOnly = true)
    fun findByUserId(userId: UUID): UserRolesResponse {

        val user = userRepository
            .findWithRolesById(userId)
            ?: throw UserNotFoundException(userId)

        return user.toRolesResponse()
    }

    @Transactional
    fun assignRoles(
        userId: UUID,
        request: AssignRolesRequest
    ): UserRolesResponse {

        val user = userRepository
            .findWithRolesById(userId)
            ?: throw UserNotFoundException(userId)

        val requestedRoles = request.roles
            .map { it.trim().uppercase() }
            .toSet()

        val roles = roleRepository
            .findAllByNameIn(requestedRoles)

        val foundRoles = roles
            .map { it.name }
            .toSet()

        val missingRoles = requestedRoles - foundRoles

        if (missingRoles.isNotEmpty()) {
            throw RoleNotFoundException(missingRoles)
        }

        user.roles.clear()
        user.roles.addAll(roles)

        return user.toRolesResponse()
    }

    private fun User.toRolesResponse(): UserRolesResponse {
        return UserRolesResponse(
            userId = id,
            roles = roles
                .map { it.name }
                .toSet(),
            permissions = if (active) {
                roles.flatMap { it.permissions }
                    .map { it.name }
                    .toSet()
            } else {
                emptySet()
            }
        )
    }
}
