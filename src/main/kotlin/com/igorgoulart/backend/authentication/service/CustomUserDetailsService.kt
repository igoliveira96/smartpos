package com.igorgoulart.backend.authentication.service

import com.igorgoulart.backend.authentication.security.AuthenticatedUser
import com.igorgoulart.backend.user.entity.User
import com.igorgoulart.backend.user.repository.UserRepository
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class CustomUserDetailsService(
    private val userRepository: UserRepository
) : UserDetailsService {

    @Transactional(readOnly = true)
    override fun loadUserByUsername(
        username: String
    ): AuthenticatedUser {

        val email = username.trim().lowercase()

        val user = userRepository
            .findWithRolesByEmailIgnoreCase(email)
            ?: throw UsernameNotFoundException("Invalid credentials")

        return toAuthenticatedUser(user)
    }

    @Transactional(readOnly = true)
    fun loadById(id: UUID): AuthenticatedUser? {
        return userRepository.findWithRolesById(id)
            ?.let(::toAuthenticatedUser)
    }

    @Transactional(readOnly = true)
    fun findActiveAuthorities(id: UUID): Set<String>? =
        userRepository.findWithRolesById(id)?.takeIf { it.active }?.let(::authorityNames)

    private fun authorityNames(user: User): Set<String> = (user.roles.map { "ROLE_${it.name}" } +
        user.roles.flatMap { role -> role.permissions.map { it.name } }).toSet()

    private fun toAuthenticatedUser(user: User): AuthenticatedUser {
        val authorities = if (user.active) authorityNames(user).map(::SimpleGrantedAuthority) else emptyList()

        return AuthenticatedUser(
            id = user.id,
            email = user.email,
            passwordHash = user.passwordHash,
            active = user.active,
            grantedAuthorities = authorities
        )
    }
}
