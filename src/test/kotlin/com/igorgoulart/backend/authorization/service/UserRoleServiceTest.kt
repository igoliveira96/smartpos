package com.igorgoulart.backend.authorization.service

import com.igorgoulart.backend.authorization.dto.AssignRolesRequest
import com.igorgoulart.backend.authorization.entity.Permission
import com.igorgoulart.backend.authorization.entity.Role
import com.igorgoulart.backend.authorization.repository.RoleRepository
import com.igorgoulart.backend.user.entity.User
import com.igorgoulart.backend.authorization.exception.RoleNotFoundException
import com.igorgoulart.backend.user.exception.UserNotFoundException
import com.igorgoulart.backend.user.repository.UserRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertFailsWith

class UserRoleServiceTest {

    private lateinit var userRepository: UserRepository
    private lateinit var roleRepository: RoleRepository
    private lateinit var userRoleService: UserRoleService

    @BeforeEach
    fun setUp() {
        userRepository = mockk()
        roleRepository = mockk()

        userRoleService = UserRoleService(
            userRepository,
            roleRepository
        )
    }

    private fun createUser(
        active: Boolean = true,
        roles: Set<Role> = emptySet()
    ): User {
        return User(
            name = "John Smith",
            email = "john@example.com",
            passwordHash = "encoded-password",
            active = active,
            roles = roles.toMutableSet()
        )
    }

    private fun createRole(
        name: String,
        vararg permissions: String
    ): Role {
        return Role(
            name = name,
            permissions = permissions
                .map { Permission(name = it) }
                .toMutableSet()
        )
    }

    @Test
    fun `should assign role successfully`() {
        // Given
        val user = createUser()

        val role = createRole(
            "OPERATOR",
            "ORDER_CREATE"
        )

        val request = AssignRolesRequest(
            roles = setOf("OPERATOR")
        )

        every {
            userRepository.findWithRolesById(user.id)
        } returns user

        every {
            roleRepository.findAllByNameIn(request.roles)
        } returns listOf(role)

        // When
        val response = userRoleService.assignRoles(
            user.id,
            request
        )

        // Then
        assertEquals(user.id, response.userId)
        assertEquals(setOf("OPERATOR"), response.roles)
        assertEquals(setOf("ORDER_CREATE"), response.permissions)
        assertEquals(setOf(role), user.roles)
    }

    @Test
    fun `should replace existing user roles`() {
        // Given
        val operator = createRole(
            "OPERATOR",
            "ORDER_CREATE"
        )

        val manager = createRole(
            "MANAGER",
            "ORDER_CREATE",
            "ORDER_CANCEL"
        )

        val user = createUser(
            roles = setOf(operator)
        )

        val request = AssignRolesRequest(
            roles = setOf("MANAGER")
        )

        every {
            userRepository.findWithRolesById(user.id)
        } returns user

        every {
            roleRepository.findAllByNameIn(request.roles)
        } returns listOf(manager)

        // When
        val response = userRoleService.assignRoles(
            user.id,
            request
        )

        // Then
        assertEquals(setOf("MANAGER"), response.roles)

        assertEquals(
            setOf("ORDER_CREATE", "ORDER_CANCEL"),
            response.permissions
        )

        assertFalse(user.roles.contains(operator))
        assertTrue(user.roles.contains(manager))
    }

    @Test
    fun `should throw exception when user is not found`() {
        // Given
        val userId = UUID.randomUUID()

        val request = AssignRolesRequest(
            roles = setOf("ADMIN")
        )

        every {
            userRepository.findWithRolesById(userId)
        } returns null

        // When / Then
        assertFailsWith<UserNotFoundException> {
            userRoleService.assignRoles(
                userId,
                request
            )
        }

        verify(exactly = 0) {
            roleRepository.findAllByNameIn(any())
        }
    }

    @Test
    fun `should reject nonexistent roles`() {
        // Given
        val operator = createRole("OPERATOR")

        val user = createUser(
            roles = setOf(operator)
        )

        val request = AssignRolesRequest(
            roles = setOf("ADMIN", "INVALID_ROLE")
        )

        val admin = createRole("ADMIN")

        every {
            userRepository.findWithRolesById(user.id)
        } returns user

        every {
            roleRepository.findAllByNameIn(request.roles)
        } returns listOf(admin)

        // When
        val exception = assertFailsWith<RoleNotFoundException> {
            userRoleService.assignRoles(
                user.id,
                request
            )
        }

        // Then
        assertEquals(
            setOf("INVALID_ROLE"),
            exception.roles
        )

        assertEquals(setOf(operator), user.roles)
    }

    @Test
    fun `should normalize role names before assignment`() {
        // Given
        val user = createUser()
        val role = createRole("OPERATOR")

        val request = AssignRolesRequest(
            roles = setOf(" operator ")
        )

        every {
            userRepository.findWithRolesById(user.id)
        } returns user

        every {
            roleRepository.findAllByNameIn(
                setOf("OPERATOR")
            )
        } returns listOf(role)

        // When
        val response = userRoleService.assignRoles(
            user.id,
            request
        )

        // Then
        assertEquals(setOf("OPERATOR"), response.roles)

        verify(exactly = 1) {
            roleRepository.findAllByNameIn(
                setOf("OPERATOR")
            )
        }
    }

    @Test
    fun `should assign multiple roles without duplicate permissions`() {
        // Given
        val manager = createRole(
            "MANAGER",
            "ORDER_CREATE",
            "ORDER_READ",
            "ORDER_CANCEL"
        )

        val operator = createRole(
            "OPERATOR",
            "ORDER_CREATE",
            "ORDER_READ"
        )

        val user = createUser()

        val request = AssignRolesRequest(
            roles = setOf("MANAGER", "OPERATOR")
        )

        every {
            userRepository.findWithRolesById(user.id)
        } returns user

        every {
            roleRepository.findAllByNameIn(request.roles)
        } returns listOf(manager, operator)

        // When
        val response = userRoleService.assignRoles(
            user.id,
            request
        )

        // Then
        assertEquals(
            setOf("MANAGER", "OPERATOR"),
            response.roles
        )

        assertEquals(
            setOf(
                "ORDER_CREATE",
                "ORDER_READ",
                "ORDER_CANCEL"
            ),
            response.permissions
        )
    }

    @Test
    fun `should return no effective permissions for inactive user`() {
        // Given
        val admin = createRole(
            "ADMIN",
            "USER_CREATE",
            "USER_ASSIGN_ROLE"
        )

        val user = createUser(
            active = false,
            roles = setOf(admin)
        )

        every {
            userRepository.findWithRolesById(user.id)
        } returns user

        // When
        val response = userRoleService.findByUserId(
            user.id
        )

        // Then
        assertEquals(setOf("ADMIN"), response.roles)
        assertTrue(response.permissions.isEmpty())
    }

    @Test
    fun `should return empty roles and permissions for user without roles`() {
        // Given
        val user = createUser()

        every {
            userRepository.findWithRolesById(user.id)
        } returns user

        // When
        val response = userRoleService.findByUserId(
            user.id
        )

        // Then
        assertEquals(user.id, response.userId)
        assertTrue(response.roles.isEmpty())
        assertTrue(response.permissions.isEmpty())
    }
}
