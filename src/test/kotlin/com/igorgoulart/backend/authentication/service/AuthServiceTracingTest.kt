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
import com.igorgoulart.backend.shared.observability.inSpan
import com.igorgoulart.backend.user.entity.User
import com.igorgoulart.backend.user.repository.UserRepository
import io.micrometer.tracing.otel.bridge.OtelCurrentTraceContext
import io.micrometer.tracing.otel.bridge.OtelTracer
import io.mockk.every
import io.mockk.mockk
import io.opentelemetry.api.trace.StatusCode
import io.opentelemetry.context.Context
import io.opentelemetry.sdk.trace.ReadWriteSpan
import io.opentelemetry.sdk.trace.ReadableSpan
import io.opentelemetry.sdk.trace.SdkTracerProvider
import io.opentelemetry.sdk.trace.SpanProcessor
import io.opentelemetry.sdk.trace.data.SpanData
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.security.authentication.BadCredentialsException
import java.util.Base64
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AuthServiceTracingTest {

    private val spans = mutableListOf<SpanData>()

    private val tracerProvider = SdkTracerProvider.builder()
        .addSpanProcessor(object : SpanProcessor {
            override fun onStart(parentContext: Context, span: ReadWriteSpan) = Unit
            override fun isStartRequired() = false
            override fun onEnd(span: ReadableSpan) {
                spans.add(span.toSpanData())
            }
            override fun isEndRequired() = true
        })
        .build()

    private val tracer = OtelTracer(
        tracerProvider.get("authentication-test"),
        OtelCurrentTraceContext(),
        { _ -> }
    )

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
        jwtConfig.jwtEncoder(key), "backend", "backend-api", 900, tracer
    )

    private val authenticationConfig = AuthenticationConfig()
    private val sessionRepository = mockk<RefreshSessionRepository>().apply {
        every { save(any<RefreshSession>()) } answers { firstArg() }
    }
    private val tokenRepository = mockk<RefreshTokenRepository>().apply {
        every { save(any<RefreshToken>()) } answers { firstArg() }
    }
    private val refreshTokenService = RefreshTokenService(
        sessionRepository, tokenRepository, RefreshTokenCodec(),
        CustomUserDetailsService(repository, tracer), jwtService, 2592000, tracer
    )
    private val service = AuthService(
        authenticationConfig.authenticationManager(
            authenticationConfig.authenticationProvider(
                CustomUserDetailsService(repository, tracer),
                passwordEncoder
            )
        ),
        refreshTokenService,
        tracer
    )

    @AfterEach
    fun closeTracerProvider() {
        tracerProvider.close()
    }

    @Test
    fun `should keep login spans in the request trace and preserve JWT claims`() {
        every { repository.findWithRolesByEmailIgnoreCase(user.email) } returns user

        val response = tracer.inSpan("http.request") {
            service.login(LoginRequest(" JOHN@EXAMPLE.COM ", password))
        }

        val byName = spans.associateBy { it.name }
        assertEquals(
            setOf(
                "http.request", "auth.login", "auth.authenticate", "auth.user.load",
                "auth.refresh.issue", "auth.jwt.generate"
            ),
            byName.keys
        )
        assertEquals(1, spans.map { it.traceId }.toSet().size)
        assertEquals(byName.getValue("http.request").spanId, byName.getValue("auth.login").parentSpanId)
        assertEquals(byName.getValue("auth.login").spanId, byName.getValue("auth.authenticate").parentSpanId)
        assertEquals(byName.getValue("auth.authenticate").spanId, byName.getValue("auth.user.load").parentSpanId)
        assertEquals(byName.getValue("auth.login").spanId, byName.getValue("auth.refresh.issue").parentSpanId)
        assertEquals(byName.getValue("auth.refresh.issue").spanId, byName.getValue("auth.jwt.generate").parentSpanId)
        assertTrue(spans.all { it.status.statusCode != StatusCode.ERROR })
        assertTrue(spans.all { it.attributes.isEmpty })
        assertNull(tracer.currentSpan())

        val jwt = jwtConfig.jwtDecoder(key, "backend", "backend-api").decode(response.accessToken)
        assertEquals(user.id.toString(), jwt.subject)
        assertEquals(listOf("backend-api"), jwt.audience)
        assertEquals(900L, response.expiresIn)
    }

    @Test
    fun `should record failed authentication and restore parent scope without generating JWT`() {
        every { repository.findWithRolesByEmailIgnoreCase(user.email) } returns user

        tracer.inSpan("http.request") {
            val requestSpanId = tracer.currentSpan()!!.context().spanId()

            assertFailsWith<BadCredentialsException> {
                service.login(LoginRequest(user.email, "wrong-password"))
            }

            assertEquals(requestSpanId, tracer.currentSpan()!!.context().spanId())
        }

        val byName = spans.associateBy { it.name }
        assertEquals(
            setOf("http.request", "auth.login", "auth.authenticate", "auth.user.load"),
            byName.keys
        )
        assertEquals(StatusCode.ERROR, byName.getValue("auth.login").status.statusCode)
        assertEquals(StatusCode.ERROR, byName.getValue("auth.authenticate").status.statusCode)
        assertEquals(1, spans.map { it.traceId }.toSet().size)
        assertNull(tracer.currentSpan())
    }

    @Test
    fun `should not export sensitive exception details`() {
        val sensitive = "synthetic-sensitive-credential"
        val original = IllegalArgumentException(sensitive)
        assertEquals(original, assertFailsWith<IllegalArgumentException> {
            tracer.inSpan("auth.test") { throw original }
        })
        val span = spans.single()
        assertEquals(StatusCode.ERROR, span.status.statusCode)
        assertTrue(span.events.isNotEmpty())
        assertTrue(sensitive !in span.events.toString())
        assertTrue(sensitive !in span.attributes.toString())
        assertTrue(sensitive !in span.status.description)
    }

    @Test
    fun `should finish user lookup span when user is missing`() {
        every { repository.findWithRolesByEmailIgnoreCase(user.email) } returns null

        assertFailsWith<BadCredentialsException> {
            service.login(LoginRequest(user.email, password))
        }

        assertEquals(setOf("auth.login", "auth.authenticate", "auth.user.load"), spans.map { it.name }.toSet())
        assertTrue(spans.all { it.status.statusCode == StatusCode.ERROR })
        assertEquals(1, spans.map { it.traceId }.toSet().size)
        assertNull(tracer.currentSpan())
    }
}
