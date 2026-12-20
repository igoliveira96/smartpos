package com.igorgoulart.backend.user.service

import com.igorgoulart.backend.user.dto.CreateUserRequest
import com.igorgoulart.backend.user.entity.User
import com.igorgoulart.backend.user.exception.EmailAlreadyExistsException
import com.igorgoulart.backend.user.exception.InvalidPasswordException
import com.igorgoulart.backend.user.exception.UserNotFoundException
import com.igorgoulart.backend.user.repository.UserRepository
import io.mockk.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.security.crypto.password.PasswordEncoder
import java.util.Optional
import java.util.UUID
import kotlin.test.*

class UserServiceTest {

    private lateinit var userRepository: UserRepository
    private lateinit var passwordEncoder: PasswordEncoder
    private lateinit var userService: UserService

    @BeforeEach
    fun setUp() {
        userRepository = mockk()
        passwordEncoder = mockk()

        userService = UserService(
            userRepository,
            passwordEncoder
        )
    }

    @Test
    fun `should return stored user profile by ID`() {
        val user = User(
            name = "John Smith",
            email = "john@example.com",
            passwordHash = "encoded-password"
        )
        every { userRepository.findById(user.id) } returns Optional.of(user)

        val response = userService.findById(user.id)

        assertEquals(user.id, response.id)
        assertEquals(user.name, response.name)
        assertEquals(user.email, response.email)
        assertEquals(user.active, response.active)
        assertEquals(user.createdAt, response.createdAt)
        assertEquals(user.updatedAt, response.updatedAt)
    }

    @Test
    fun `should reject profile lookup for nonexistent user`() {
        val userId = UUID.randomUUID()
        every { userRepository.findById(userId) } returns Optional.empty()

        assertFailsWith<UserNotFoundException> { userService.findById(userId) }
    }

    @Test
    fun `should create user successfully`() {
        // Given
        val request = CreateUserRequest(
            name = "John Smith",
            email = "john@example.com",
            password = "StrongPassword123"
        )

        every {
            userRepository.existsByEmailIgnoreCase(request.email)
        } returns false

        every {
            passwordEncoder.encode(request.password)
        } returns "encoded-password"

        every {
            userRepository.save(any<User>())
        } answers {
            firstArg<User>()
        }

        // When
        val response = userService.create(request)

        // Then
        assertEquals(request.name, response.name)
        assertEquals(request.email, response.email)
        assertTrue(response.active)

        verify(exactly = 1) {
            userRepository.save(any<User>())
        }
    }

    @Test
    fun `should reject duplicate email`() {
        // Given
        val request = CreateUserRequest(
            name = "John Smith",
            email = "john@example.com",
            password = "StrongPassword123"
        )

        every {
            userRepository.existsByEmailIgnoreCase(request.email)
        } returns true

        // When / Then
        assertFailsWith<EmailAlreadyExistsException> {
            userService.create(request)
        }

        verify(exactly = 0) {
            userRepository.save(any<User>())
        }

        verify(exactly = 0) {
            passwordEncoder.encode(any())
        }
    }

    @Test
    fun `should reject password exceeding 72 bytes`() {
        // Given
        val request = CreateUserRequest(
            name = "John Smith",
            email = "john@example.com",
            password = "á".repeat(37)
        )

        every {
            userRepository.existsByEmailIgnoreCase(request.email)
        } returns false

        // When / Then
        assertFailsWith<InvalidPasswordException> {
            userService.create(request)
        }

        verify(exactly = 0) {
            userRepository.save(any<User>())
        }

        verify(exactly = 0) {
            passwordEncoder.encode(any())
        }
    }

    @Test
    fun `should normalize email before saving user`() {
        // Given
        val request = CreateUserRequest(
            name = "John Smith",
            email = " JOHN@EXAMPLE.COM ",
            password = "StrongPassword123"
        )

        val normalizedEmail = "john@example.com"

        every {
            userRepository.existsByEmailIgnoreCase(normalizedEmail)
        } returns false

        every {
            passwordEncoder.encode(request.password)
        } returns "encoded-password"

        every {
            userRepository.save(any<User>())
        } answers {
            firstArg<User>()
        }

        // When
        val response = userService.create(request)

        // Then
        assertEquals(normalizedEmail, response.email)

        verify(exactly = 1) {
            userRepository.save(
                match<User> { it.email == normalizedEmail }
            )
        }
    }

    @Test
    fun `should store encoded password instead of raw password`() {
        // Given
        val request = CreateUserRequest(
            name = "John Smith",
            email = "john@example.com",
            password = "StrongPassword123"
        )

        val encodedPassword = "encoded-password"
        val userSlot = slot<User>()

        every {
            userRepository.existsByEmailIgnoreCase(request.email)
        } returns false

        every {
            passwordEncoder.encode(request.password)
        } returns encodedPassword

        every {
            userRepository.save(capture(userSlot))
        } answers {
            firstArg<User>()
        }

        // When
        userService.create(request)

        // Then
        assertEquals(
            encodedPassword,
            userSlot.captured.passwordHash
        )

        assertNotEquals(
            request.password,
            userSlot.captured.passwordHash
        )

        verify(exactly = 1) {
            passwordEncoder.encode(request.password)
        }
    }
}
