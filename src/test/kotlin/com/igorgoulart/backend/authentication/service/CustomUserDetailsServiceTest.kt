package com.igorgoulart.backend.authentication.service

import com.igorgoulart.backend.authorization.entity.Permission
import com.igorgoulart.backend.authorization.entity.Role
import com.igorgoulart.backend.user.entity.User
import com.igorgoulart.backend.user.repository.UserRepository
import io.micrometer.tracing.Tracer
import io.mockk.*
import org.junit.jupiter.api.Test
import org.springframework.security.core.userdetails.UsernameNotFoundException
import kotlin.test.*

class CustomUserDetailsServiceTest {

    private val repository = mockk<UserRepository>()

    private val service = CustomUserDetailsService(repository, Tracer.NOOP)

    private fun createUser(
        active: Boolean = true,
        roles: Set<Role> = emptySet()
    ) = User(
        name = "John Smith",
        email = "john@example.com",
        passwordHash = "encoded-password",
        active = active,
        roles = roles.toMutableSet()
    )

    @Test
    fun `should load user with roles and permissions`() {
        // Given
        val role = Role(
            name = "OPERATOR",
            permissions = mutableSetOf(
                Permission(name = "ORDER_CREATE"),
                Permission(name = "ORDER_READ")
            )
        )

        val user = createUser(roles = setOf(role))

        every {
            repository.findWithRolesByEmailIgnoreCase(user.email)
        } returns user

        // When
        val result = service.loadUserByUsername(user.email)

        // Then
        assertEquals(user.id, result.id)
        assertEquals(user.email, result.username)
        assertEquals(user.passwordHash, result.password)
        assertTrue(result.isEnabled)

        assertEquals(
            setOf(
                "ROLE_OPERATOR",
                "ORDER_CREATE",
                "ORDER_READ"
            ),
            result.authorities.map { it.authority }.toSet()
        )
    }

    @Test
    fun `should throw exception when user does not exist`() {
        // Given
        val email = "unknown@example.com"

        every {
            repository.findWithRolesByEmailIgnoreCase(email)
        } returns null

        // When / Then
        assertFailsWith<UsernameNotFoundException> {
            service.loadUserByUsername(email)
        }
    }

    @Test
    fun `should load disabled user without authorities`() {
        // Given
        val user = createUser(
            active = false,
            roles = setOf(
                Role(name = "ADMIN")
            )
        )

        every {
            repository.findWithRolesByEmailIgnoreCase(user.email)
        } returns user

        // When
        val result = service.loadUserByUsername(user.email)

        // Then
        assertFalse(result.isEnabled)
        assertTrue(result.authorities.isEmpty())
    }

    @Test
    fun `should normalize email before loading user`() {
        // Given
        val user = createUser()

        every {
            repository.findWithRolesByEmailIgnoreCase(
                "john@example.com"
            )
        } returns user

        // When
        service.loadUserByUsername(" JOHN@EXAMPLE.COM ")

        // Then
        verify(exactly = 1) {
            repository.findWithRolesByEmailIgnoreCase(
                "john@example.com"
            )
        }
    }

    @Test
    fun `should remove duplicate permissions`() {
        // Given
        val manager = Role(
            name = "MANAGER",
            permissions = mutableSetOf(
                Permission(name = "ORDER_CREATE")
            )
        )

        val operator = Role(
            name = "OPERATOR",
            permissions = mutableSetOf(
                Permission(name = "ORDER_CREATE")
            )
        )

        val user = createUser(
            roles = setOf(manager, operator)
        )

        every {
            repository.findWithRolesByEmailIgnoreCase(user.email)
        } returns user

        // When
        val result = service.loadUserByUsername(user.email)

        // Then
        assertEquals(3, result.authorities.size)

        assertEquals(
            setOf(
                "ROLE_MANAGER",
                "ROLE_OPERATOR",
                "ORDER_CREATE"
            ),
            result.authorities.map { it.authority }.toSet()
        )
    }

    @Test
    fun `should erase credentials from authenticated user`() {
        // Given
        val user = createUser()

        every {
            repository.findWithRolesByEmailIgnoreCase(user.email)
        } returns user

        val result = service.loadUserByUsername(user.email)

        // When
        result.eraseCredentials()

        // Then
        assertNull(result.password)
        assertEquals("encoded-password", user.passwordHash)
    }
}
