package com.igorgoulart.backend.authentication.service

import com.igorgoulart.backend.authentication.dto.LoginRequest
import com.igorgoulart.backend.authentication.dto.TokenPairResponse
import com.igorgoulart.backend.authentication.exception.InvalidRefreshTokenException
import com.igorgoulart.backend.authentication.repository.RefreshSessionRepository
import com.igorgoulart.backend.authentication.repository.RefreshTokenRepository
import com.igorgoulart.backend.authentication.security.RefreshTokenCodec
import com.igorgoulart.backend.authorization.repository.RoleRepository
import com.igorgoulart.backend.user.entity.User
import com.igorgoulart.backend.user.repository.UserRepository
import org.flywaydb.core.Flyway
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.security.oauth2.jwt.JwtEncodingException
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import java.sql.Timestamp
import java.time.Instant
import java.util.UUID
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import javax.crypto.SecretKey
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@ActiveProfiles("dev")
@SpringBootTest(properties = ["security.refresh-token.cleanup-enabled=false"])
@Import(RefreshTokenIntegrationTest.EncoderConfig::class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class RefreshTokenIntegrationTest {

    companion object {
        private val schema = "refresh_test_" + UUID.randomUUID().toString().replace("-", "")

        @JvmStatic
        @DynamicPropertySource
        fun databaseSchema(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.hikari.schema") { schema }
            registry.add("spring.flyway.schemas") { schema }
            registry.add("spring.flyway.default-schema") { schema }
            registry.add("spring.jpa.properties.hibernate.default_schema") { schema }
        }
    }

    @Autowired private lateinit var authService: AuthService
    @Autowired private lateinit var service: RefreshTokenService
    @Autowired private lateinit var sessions: RefreshSessionRepository
    @Autowired private lateinit var tokens: RefreshTokenRepository
    @Autowired private lateinit var users: UserRepository
    @Autowired private lateinit var roles: RoleRepository
    @Autowired private lateinit var codec: RefreshTokenCodec
    @Autowired private lateinit var decoder: JwtDecoder
    @Autowired private lateinit var passwordEncoder: PasswordEncoder
    @Autowired private lateinit var encoder: ControlledJwtEncoder
    @Autowired private lateinit var jdbc: JdbcTemplate

    private val password = "StrongPassword123"
    private lateinit var user: User

    @BeforeEach
    fun createUser() {
        user = users.saveAndFlush(
            User(
                name = "Refresh test user",
                email = "refresh-${UUID.randomUUID()}@example.com",
                passwordHash = checkNotNull(passwordEncoder.encode(password)),
                roles = mutableSetOf(checkNotNull(roles.findByName("OPERATOR")))
            )
        )
    }

    @AfterEach
    fun deleteUser() {
        encoder.fail.set(false)
        if (::user.isInitialized) users.deleteById(user.id)
    }

    @AfterAll
    fun dropTestSchema() {
        jdbc.execute("DROP SCHEMA $schema CASCADE")
    }

    private fun login(): TokenPairResponse = authService.login(LoginRequest(user.email, password))

    private fun sessionId(response: TokenPairResponse): UUID {
        return assertNotNull(tokens.findSessionIdByTokenHash(codec.hash(response.refreshToken)))
    }

    @Test
    fun `should store only hashes and rotate without extending session expiry`() {
        val original = login()
        val originalHash = codec.hash(original.refreshToken)
        val stored = assertNotNull(tokens.findByTokenHash(originalHash))
        assertEquals(64, stored.tokenHash.length)
        assertNotEquals(original.refreshToken, stored.tokenHash)
        assertNull(stored.usedAt)
        assertEquals(original.refreshExpiresAt, sessions.findById(stored.sessionId).orElseThrow().expiresAt)

        val next = service.refresh(original.refreshToken)

        assertNotEquals(original.refreshToken, next.refreshToken)
        assertEquals(original.refreshExpiresAt, next.refreshExpiresAt)
        assertEquals(stored.sessionId, sessionId(next))
        assertNotNull(tokens.findByTokenHash(originalHash)?.usedAt)
        assertNull(tokens.findByTokenHash(codec.hash(next.refreshToken))?.usedAt)
        assertEquals(user.id.toString(), decoder.decode(next.accessToken).subject)
    }

    @Test
    fun `should commit revocation after replay and reject successor`() {
        val original = login()
        val next = service.refresh(original.refreshToken)

        assertFailsWith<InvalidRefreshTokenException> { service.refresh(original.refreshToken) }

        assertNotNull(sessions.findById(sessionId(next)).orElseThrow().revokedAt)
        assertFailsWith<InvalidRefreshTokenException> { service.refresh(next.refreshToken) }
    }

    @Test
    fun `should revoke only the logged out session and tolerate repeated logout`() {
        val first = login()
        val second = login()

        repeat(2) { service.logout(first.refreshToken) }
        service.logout(codec.generate())

        assertFailsWith<InvalidRefreshTokenException> { service.refresh(first.refreshToken) }
        assertEquals(user.id.toString(), decoder.decode(service.refresh(second.refreshToken).accessToken).subject)
    }

    @Test
    fun `should reject expired session`() {
        val original = login()
        jdbc.update(
            "UPDATE refresh_sessions SET expires_at = ? WHERE id = ?",
            Timestamp.from(Instant.now().minusSeconds(60)), sessionId(original)
        )

        assertFailsWith<InvalidRefreshTokenException> { service.refresh(original.refreshToken) }
        assertNull(tokens.findByTokenHash(codec.hash(original.refreshToken))?.usedAt)
    }

    @Test
    fun `should revoke session when user is inactive`() {
        val original = login()
        val storedUser = users.findById(user.id).orElseThrow()
        storedUser.active = false
        users.saveAndFlush(storedUser)

        assertFailsWith<InvalidRefreshTokenException> { service.refresh(original.refreshToken) }
        assertNotNull(sessions.findById(sessionId(original)).orElseThrow().revokedAt)
    }

    @Test
    fun `should reload current roles and permissions during renewal`() {
        val original = login()
        val storedUser = users.findWithRolesById(user.id)!!
        storedUser.roles.clear()
        storedUser.roles.add(checkNotNull(roles.findByName("ADMIN")))
        users.saveAndFlush(storedUser)

        val jwt = decoder.decode(service.refresh(original.refreshToken).accessToken)
        val authorities = assertNotNull(jwt.getClaimAsStringList("authorities"))
        assertTrue("ROLE_ADMIN" in authorities)
        assertTrue("USER_CREATE" in authorities)
        assertFalse("ROLE_OPERATOR" in authorities)
    }

    @Test
    fun `should rollback rotation when JWT encoding fails and allow retry`() {
        val original = login()
        encoder.fail.set(true)

        assertFailsWith<JwtEncodingException> { service.refresh(original.refreshToken) }

        encoder.fail.set(false)
        assertNull(tokens.findByTokenHash(codec.hash(original.refreshToken))?.usedAt)
        assertNull(sessions.findById(sessionId(original)).orElseThrow().revokedAt)
        assertEquals(1L, jdbc.queryForObject(
            "SELECT COUNT(*) FROM refresh_tokens WHERE session_id = ?",
            Long::class.java, sessionId(original)
        ))
        assertNotEquals(original.refreshToken, service.refresh(original.refreshToken).refreshToken)
    }

    @Test
    fun `should rollback session creation when JWT encoding fails`() {
        encoder.fail.set(true)

        assertFailsWith<JwtEncodingException> { login() }

        assertEquals(0L, jdbc.queryForObject(
            "SELECT COUNT(*) FROM refresh_sessions WHERE user_id = ?", Long::class.java, user.id
        ))
    }

    @Test
    fun `should serialize concurrent renewals and revoke the surviving successor on replay`() {
        val original = login()
        val start = CountDownLatch(1)
        val ready = CountDownLatch(2)
        val executor = Executors.newFixedThreadPool(2)
        try {
            val attempts = (1..2).map {
                executor.submit(Callable {
                    ready.countDown()
                    check(start.await(10, TimeUnit.SECONDS))
                    runCatching { service.refresh(original.refreshToken) }
                })
            }
            check(ready.await(10, TimeUnit.SECONDS))
            start.countDown()
            val results = attempts.map { it.get(15, TimeUnit.SECONDS) }
            assertEquals(1, results.count { it.isSuccess })
            assertTrue(results.single { it.isFailure }.exceptionOrNull() is InvalidRefreshTokenException)
            val next = results.single { it.isSuccess }.getOrThrow()
            assertNotNull(sessions.findById(sessionId(next)).orElseThrow().revokedAt)
            assertFailsWith<InvalidRefreshTokenException> { service.refresh(next.refreshToken) }
            assertEquals(2L, jdbc.queryForObject(
                "SELECT COUNT(*) FROM refresh_tokens WHERE session_id = ?", Long::class.java, sessionId(next)
            ))
        } finally {
            start.countDown()
            executor.shutdownNow()
        }
    }

    @Test
    fun `should preserve history until expiry and cascade delete expired sessions`() {
        val original = login()
        service.refresh(original.refreshToken)
        assertEquals(0, service.deleteExpiredSessions())
        assertNotNull(tokens.findByTokenHash(codec.hash(original.refreshToken)))

        val id = sessionId(original)
        jdbc.update(
            "UPDATE refresh_sessions SET expires_at = ? WHERE id = ?",
            Timestamp.from(Instant.now().minusSeconds(60)), id
        )
        assertEquals(1, service.deleteExpiredSessions())
        assertFalse(sessions.existsById(id))
        assertEquals(0L, jdbc.queryForObject(
            "SELECT COUNT(*) FROM refresh_tokens WHERE session_id = ?", Long::class.java, id
        ))
    }

    @Test
    fun `should remove legacy MFA data while preserving users and refresh sessions`() {
        val upgradeSchema = "mfa_upgrade_" + UUID.randomUUID().toString().replace("-", "")
        val dataSource = checkNotNull(jdbc.dataSource)
        val userId = UUID.randomUUID()
        val sessionId = UUID.randomUUID()
        val tokenId = UUID.randomUUID()
        val revokedSessionId = UUID.randomUUID()
        val tokenHash = codec.hash(codec.generate())
        try {
            Flyway.configure().dataSource(dataSource).schemas(upgradeSchema).defaultSchema(upgradeSchema)
                .target("22").load().migrate()
            jdbc.update("INSERT INTO $upgradeSchema.users (id, name, email, password_hash) VALUES (?, ?, ?, ?)",
                userId, "Legacy user", "legacy@example.com", "synthetic-password-hash")
            jdbc.update("INSERT INTO $upgradeSchema.user_mfa (user_id, mfa_enabled, mfa_secret_encrypted, mfa_enabled_at) VALUES (?, TRUE, ?, NOW())",
                userId, "synthetic-seed")
            jdbc.update("INSERT INTO $upgradeSchema.mfa_challenges (id, token_hash, user_id, purpose, expires_at) VALUES (?, ?, ?, 'LOGIN', NOW() + INTERVAL '5 minutes')",
                UUID.randomUUID(), codec.hash(codec.generate()), userId)
            jdbc.update("INSERT INTO $upgradeSchema.refresh_sessions (id, user_id, expires_at, mfa_enabled_at) VALUES (?, ?, NOW() + INTERVAL '1 day', NOW())",
                sessionId, userId)
            jdbc.update("INSERT INTO $upgradeSchema.refresh_sessions (id, user_id, expires_at, revoked_at) VALUES (?, ?, NOW() + INTERVAL '1 day', NOW())",
                revokedSessionId, userId)
            jdbc.update("INSERT INTO $upgradeSchema.refresh_tokens (id, session_id, token_hash) VALUES (?, ?, ?)",
                tokenId, sessionId, tokenHash)

            Flyway.configure().dataSource(dataSource).schemas(upgradeSchema).defaultSchema(upgradeSchema)
                .load().migrate()

            assertEquals(0, jdbc.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = ? AND table_name IN ('user_mfa', 'mfa_challenges')",
                Int::class.java, upgradeSchema))
            assertEquals(0, jdbc.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = ? AND table_name = 'refresh_sessions' AND column_name = 'mfa_enabled_at'",
                Int::class.java, upgradeSchema))
            assertEquals("legacy@example.com", jdbc.queryForObject(
                "SELECT email FROM $upgradeSchema.users WHERE id = ?", String::class.java, userId))
            assertEquals(tokenHash, jdbc.queryForObject(
                "SELECT token_hash FROM $upgradeSchema.refresh_tokens WHERE id = ? AND session_id = ?", String::class.java, tokenId, sessionId))
            assertEquals(userId, jdbc.queryForObject(
                "SELECT user_id FROM $upgradeSchema.refresh_sessions WHERE id = ? AND revoked_at IS NULL", UUID::class.java, sessionId))
            assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM $upgradeSchema.refresh_sessions WHERE id = ? AND revoked_at IS NOT NULL", Int::class.java, revokedSessionId))
        } finally {
            jdbc.execute("DROP SCHEMA IF EXISTS $upgradeSchema CASCADE")
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    class EncoderConfig {
        @Bean
        @Primary
        fun controlledJwtEncoder(key: SecretKey): ControlledJwtEncoder {
            return ControlledJwtEncoder(
                NimbusJwtEncoder.withSecretKey(key).algorithm(MacAlgorithm.HS256).build()
            )
        }
    }

    class ControlledJwtEncoder(private val delegate: JwtEncoder) : JwtEncoder {
        val fail = AtomicBoolean(false)

        override fun encode(parameters: JwtEncoderParameters): Jwt {
            if (fail.get()) throw JwtEncodingException("Test encoding failure")
            return delegate.encode(parameters)
        }
    }
}
