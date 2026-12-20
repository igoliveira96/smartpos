package com.igorgoulart.backend.authentication.service

import com.igorgoulart.backend.authentication.dto.LoginRequest
import com.igorgoulart.backend.authentication.entity.RefreshSession
import com.igorgoulart.backend.authentication.entity.RefreshToken
import com.igorgoulart.backend.authentication.repository.RefreshSessionRepository
import com.igorgoulart.backend.authentication.repository.RefreshTokenRepository
import com.igorgoulart.backend.authentication.security.RefreshTokenCodec
import com.igorgoulart.backend.config.security.AuthenticationConfig
import com.igorgoulart.backend.config.security.JwtConfig
import com.igorgoulart.backend.config.security.PasswordConfig
import com.igorgoulart.backend.user.entity.User
import com.igorgoulart.backend.user.repository.UserRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Test
import org.springframework.security.authentication.BadCredentialsException
import java.util.Base64
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class AuthServiceTest {

    private val repository = mockk<UserRepository>()
    private val passwordEncoder = PasswordConfig().passwordEncoder()
    private val password = "StrongPassword123"
    private val user = User(
        name = "John Smith",
        email = "john@example.com",
        passwordHash = checkNotNull(passwordEncoder.encode(password))
    )

    private val jwtConfig = JwtConfig()
    private val key = jwtConfig.jwtSecretKey(
        Base64.getEncoder().encodeToString(ByteArray(32) { 1 })
    )
    private val jwtService = JwtService(
        jwtConfig.jwtEncoder(key), "backend", "backend-api", 900
    )

    private val authenticationConfig = AuthenticationConfig()
    private val savedSession = slot<RefreshSession>()
    private val savedToken = slot<RefreshToken>()
    private val sessionRepository = mockk<RefreshSessionRepository>().apply {
        every { save(capture(savedSession)) } answers { firstArg() }
    }
    private val tokenRepository = mockk<RefreshTokenRepository>().apply {
        every { save(capture(savedToken)) } answers { firstArg() }
    }
    private val codec = RefreshTokenCodec()
    private val userDetailsService = CustomUserDetailsService(repository)
    private val refreshTokenService = RefreshTokenService(
        sessionRepository, tokenRepository, codec,
        userDetailsService, jwtService, 2592000
    )
    private val service = AuthService(
        authenticationConfig.authenticationManager(
            authenticationConfig.authenticationProvider(
                userDetailsService,
                passwordEncoder
            )
        ),
        refreshTokenService
    )

    @Test
    fun `should normalize email and issue access and refresh tokens with correct claims`() {
        every { repository.findWithRolesByEmailIgnoreCase(user.email) } returns user

        val response = service.login(LoginRequest(" JOHN@EXAMPLE.COM ", password))

        val jwt = jwtConfig.jwtDecoder(key, "backend", "backend-api").decode(response.accessToken)
        assertEquals(user.id.toString(), jwt.subject)
        assertEquals(listOf("backend-api"), jwt.audience)
        assertEquals(900L, response.expiresIn)
        assertEquals(user.id, savedSession.captured.userId)
        assertEquals(savedSession.captured.id, savedToken.captured.sessionId)
        assertEquals(codec.hash(response.refreshToken), savedToken.captured.tokenHash)
        assertEquals(savedSession.captured.expiresAt, response.refreshExpiresAt)
    }

    @Test
    fun `should reject invalid password without issuing a refresh session`() {
        every { repository.findWithRolesByEmailIgnoreCase(user.email) } returns user

        assertFailsWith<BadCredentialsException> {
            service.login(LoginRequest(user.email, "wrong-password"))
        }

        verify(exactly = 0) { sessionRepository.save(any<RefreshSession>()) }
        verify(exactly = 0) { tokenRepository.save(any<RefreshToken>()) }
    }

    @Test
    fun `should propagate unexpected user lookup failures`() {
        val original = IllegalArgumentException("Lookup failed")
        every { repository.findWithRolesByEmailIgnoreCase(user.email) } throws original

        assertSame(original, assertFailsWith<IllegalArgumentException> {
            userDetailsService.loadUserByUsername(user.email)
        })
    }

    @Test
    fun `should reject unknown users without issuing a refresh session`() {
        every { repository.findWithRolesByEmailIgnoreCase(user.email) } returns null

        assertFailsWith<BadCredentialsException> {
            service.login(LoginRequest(user.email, password))
        }

        verify(exactly = 0) { sessionRepository.save(any<RefreshSession>()) }
        verify(exactly = 0) { tokenRepository.save(any<RefreshToken>()) }
    }
}
