package com.igorgoulart.backend.user.service

import com.igorgoulart.backend.user.dto.CreateUserRequest
import com.igorgoulart.backend.user.dto.UserResponse
import com.igorgoulart.backend.user.entity.User
import com.igorgoulart.backend.user.exception.EmailAlreadyExistsException
import com.igorgoulart.backend.user.exception.InvalidPasswordException
import com.igorgoulart.backend.user.exception.UserNotFoundException
import com.igorgoulart.backend.user.repository.UserRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class UserService(
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder
) {

    @Transactional
    fun create(request: CreateUserRequest): UserResponse {

        val email = request.email.trim().lowercase()

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw EmailAlreadyExistsException()
        }

        if (request.password.toByteArray(Charsets.UTF_8).size > 72) {
            throw InvalidPasswordException()
        }

        val passwordHash = checkNotNull(
            passwordEncoder.encode(request.password)
        ) {
            "Password encoding failed"
        }

        val user = User(
            name = request.name.trim(),
            email = email,
            passwordHash = passwordHash
        )

        val savedUser = userRepository.save(user)

        return savedUser.toResponse()
    }

    @Transactional(readOnly = true)
    fun findById(userId: UUID): UserResponse {
        val user = userRepository.findById(userId)
            .orElseThrow { UserNotFoundException(userId) }

        return user.toResponse()
    }

    private fun User.toResponse() = UserResponse(
        id = id,
        name = name,
        email = email,
        active = active,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}
