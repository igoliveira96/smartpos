package com.igorgoulart.backend.config.security

import com.igorgoulart.backend.authentication.security.AuthenticatedUser
import io.mockk.*
import org.junit.jupiter.api.Test
import org.springframework.security.authentication.BadCredentialsException
import org.springframework.security.authentication.DisabledException
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import java.util.UUID
import kotlin.test.*

class AuthenticationConfigTest {

    private val userDetailsService =
        mockk<UserDetailsService>()

    private val passwordEncoder =
        PasswordConfig().passwordEncoder()

    private val config = AuthenticationConfig()

    private val authenticationProvider =
        config.authenticationProvider(
            userDetailsService,
            passwordEncoder
        )

    private val authenticationManager =
        config.authenticationManager(
            authenticationProvider
        )

    private val email = "john@example.com"
    private val password = "StrongPassword123"

    private fun createUser(
        active: Boolean = true
    ) = AuthenticatedUser(
        id = UUID.randomUUID(),
        email = email,
        passwordHash = checkNotNull(
            passwordEncoder.encode(password)
        ),
        active = active,
        grantedAuthorities = listOf(
            SimpleGrantedAuthority("ROLE_OPERATOR"),
            SimpleGrantedAuthority("ORDER_CREATE")
        )
    )

    @Test
    fun `should authenticate user with valid credentials`() {
        // Given
        val user = createUser()

        every {
            userDetailsService.loadUserByUsername(email)
        } returns user

        // When
        val result = authenticationManager.authenticate(
            UsernamePasswordAuthenticationToken.unauthenticated(
                email,
                password
            )
        )

        // Then
        assertTrue(result.isAuthenticated)
        assertEquals(email, result.name)

        assertTrue(
            result.authorities.any {
                it.authority == "ORDER_CREATE"
            }
        )

        val principal = result.principal as AuthenticatedUser

        assertEquals(user.id, principal.id)
        assertNull(principal.password)
        assertNull(result.credentials)
    }

    @Test
    fun `should reject invalid password`() {
        // Given
        every {
            userDetailsService.loadUserByUsername(email)
        } returns createUser()

        // When / Then
        assertFailsWith<BadCredentialsException> {
            authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(
                    email,
                    "wrong-password"
                )
            )
        }
    }

    @Test
    fun `should reject unknown user`() {
        // Given
        every {
            userDetailsService.loadUserByUsername(email)
        } throws UsernameNotFoundException(
            "Invalid credentials"
        )

        // When / Then
        assertFailsWith<BadCredentialsException> {
            authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(
                    email,
                    password
                )
            )
        }
    }

    @Test
    fun `should reject disabled user`() {
        // Given
        every {
            userDetailsService.loadUserByUsername(email)
        } returns createUser(active = false)

        // When / Then
        assertFailsWith<DisabledException> {
            authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(
                    email,
                    password
                )
            )
        }
    }


}
