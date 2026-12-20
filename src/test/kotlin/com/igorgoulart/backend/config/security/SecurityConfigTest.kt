package com.igorgoulart.backend.config.security

import com.igorgoulart.backend.authentication.controller.AuthController
import com.igorgoulart.backend.authentication.service.AuthService
import com.igorgoulart.backend.authentication.service.CustomUserDetailsService
import com.igorgoulart.backend.authentication.service.JwtService
import com.igorgoulart.backend.authentication.service.RefreshTokenService
import com.igorgoulart.backend.authentication.entity.RefreshSession
import com.igorgoulart.backend.authentication.entity.RefreshToken
import com.igorgoulart.backend.authentication.repository.RefreshSessionRepository
import com.igorgoulart.backend.authentication.repository.RefreshTokenRepository
import com.igorgoulart.backend.authentication.security.RefreshTokenCodec
import com.igorgoulart.backend.authorization.entity.Permission
import com.igorgoulart.backend.authorization.entity.Role
import com.igorgoulart.backend.authorization.controller.PermissionController
import com.igorgoulart.backend.authorization.controller.RoleController
import com.igorgoulart.backend.authorization.controller.UserRoleController
import com.igorgoulart.backend.authorization.dto.UserRolesResponse
import com.igorgoulart.backend.authorization.service.PermissionService
import com.igorgoulart.backend.authorization.service.RoleService
import com.igorgoulart.backend.authorization.service.UserRoleService
import com.igorgoulart.backend.shared.exception.GlobalExceptionHandler
import com.igorgoulart.backend.unit.controller.UnitController
import com.igorgoulart.backend.unit.controller.CurrentUserUnitController
import com.igorgoulart.backend.unit.controller.UserUnitController
import com.igorgoulart.backend.unit.dto.AssignUnitsRequest
import com.igorgoulart.backend.unit.dto.UnitResponse
import com.igorgoulart.backend.unit.dto.UserUnitsResponse
import com.igorgoulart.backend.unit.service.UnitService
import com.igorgoulart.backend.user.controller.UserController
import com.igorgoulart.backend.user.controller.CurrentUserController
import com.igorgoulart.backend.user.dto.UserResponse
import com.igorgoulart.backend.user.entity.User
import com.igorgoulart.backend.user.repository.UserRepository
import com.igorgoulart.backend.user.service.UserService
import io.micrometer.tracing.Tracer
import io.mockk.Called
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.TestComponent
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.core.env.MapPropertySource
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.mock.web.MockServletContext
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.security.web.FilterChainProxy
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.MvcResult
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.DefaultMockMvcBuilder
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext
import org.springframework.web.servlet.config.annotation.EnableWebMvc
import tools.jackson.databind.json.JsonMapper
import java.security.SecureRandom
import java.time.Instant
import java.util.Base64
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull

class SecurityConfigTest {

    private val repository = mockk<UserRepository>()
    private val sessionRepository = mockk<RefreshSessionRepository>()
    private val tokenRepository = mockk<RefreshTokenRepository>()
    private val roleService = mockk<RoleService>()
    private val permissionService = mockk<PermissionService>()
    private val userRoleService = mockk<UserRoleService>()
    private val userService = mockk<UserService>()
    private val unitService = mockk<UnitService>()
    private val assignedUnit = UnitResponse(
        UUID.randomUUID(), "Loja Centro", "CENTRO", true, Instant.now(), Instant.now()
    )
    private val sessions = mutableMapOf<UUID, RefreshSession>()
    private val tokens = mutableMapOf<String, RefreshToken>()
    private val passwordEncoder = PasswordConfig().passwordEncoder()
    private val jsonMapper = JsonMapper.builder().build()
    private val email = "admin@example.com"
    private val password = "StrongPassword123"
    private lateinit var context: AnnotationConfigWebApplicationContext
    private lateinit var mockMvc: MockMvc
    private lateinit var user: User

    private fun createUser(role: String = "ADMIN", active: Boolean = true) = User(
        name = "Database user",
        email = email,
        passwordHash = checkNotNull(passwordEncoder.encode(password)),
        active = active,
        roles = mutableSetOf(
            Role(
                name = role,
                permissions = mutableSetOf(Permission(name = "USER_READ"))
            )
        )
    )

    @BeforeEach
    fun setUp() {
        user = createUser()
        every { roleService.findAll() } returns emptyList()
        every { permissionService.findAll() } returns emptyList()
        val userRoles = UserRolesResponse(user.id, setOf("ADMIN"), emptySet())
        every { userRoleService.findByUserId(user.id) } returns userRoles
        every { userRoleService.assignRoles(eq(user.id), any()) } returns userRoles
        val now = Instant.now()
        every { userService.findById(user.id) } returns UserResponse(
            user.id, user.name, user.email, user.active, user.createdAt, user.updatedAt
        )
        every { userService.create(any()) } returns UserResponse(
            user.id, user.name, user.email, true, now, now
        )
        every { unitService.create(any()) } returns assignedUnit
        val userUnits = UserUnitsResponse(user.id, listOf(assignedUnit))
        every { unitService.findByUserId(user.id) } returns userUnits
        every { unitService.assignUnits(eq(user.id), any()) } returns userUnits
        every { repository.findWithRolesByEmailIgnoreCase(email) } returns user
        every { repository.findWithRolesById(user.id) } answers { user }
        every { sessionRepository.save(any<RefreshSession>()) } answers {
            firstArg<RefreshSession>().also { sessions[it.id] = it }
        }
        every { sessionRepository.findLockedById(any()) } answers { sessions[firstArg()] }
        every { tokenRepository.save(any<RefreshToken>()) } answers {
            firstArg<RefreshToken>().also { tokens[it.tokenHash] = it }
        }
        every { tokenRepository.findByTokenHash(any()) } answers { tokens[firstArg()] }
        every { tokenRepository.findSessionIdByTokenHash(any()) } answers {
            tokens[firstArg()]?.sessionId
        }

        configureContext()
    }

    private fun configureContext(profile: String = "dev", docsEnabled: Boolean = false) {
        if (::context.isInitialized) context.close()
        val secret = Base64.getEncoder().encodeToString(
            ByteArray(32).also { SecureRandom().nextBytes(it) }
        )

        context = AnnotationConfigWebApplicationContext().apply {
            environment.setActiveProfiles(profile)
            environment.propertySources.addFirst(
                MapPropertySource(
                    "testJwt",
                    mapOf<String, Any>(
                        "security.jwt.secret" to secret,
                        "security.docs.enabled" to docsEnabled,
                        "security.jwt.issuer" to "backend",
                        "security.jwt.audience" to "backend-api",
                        "security.jwt.expiration-seconds" to "900",
                        "security.refresh-token.expiration-seconds" to "2592000"
                    )
                )
            )
            servletContext = MockServletContext()
            addBeanFactoryPostProcessor {
                it.registerSingleton("userRepository", repository)
                it.registerSingleton("refreshSessionRepository", sessionRepository)
                it.registerSingleton("refreshTokenRepository", tokenRepository)
                it.registerSingleton("tracer", Tracer.NOOP)
                it.registerSingleton("roleService", roleService)
                it.registerSingleton("permissionService", permissionService)
                it.registerSingleton("userRoleService", userRoleService)
                it.registerSingleton("userService", userService)
                it.registerSingleton("unitService", unitService)
            }
            register(
                SecurityConfig::class.java,
                AuthenticationConfig::class.java,
                PasswordConfig::class.java,
                JwtConfig::class.java,
                CustomUserDetailsService::class.java,
                JwtService::class.java,
                RefreshTokenService::class.java,
                RefreshTokenCodec::class.java,
                AuthService::class.java,
                AuthController::class.java,
                RoleController::class.java,
                PermissionController::class.java,
                UserRoleController::class.java,
                UserController::class.java,
                CurrentUserController::class.java,
                UnitController::class.java,
                CurrentUserUnitController::class.java,
                UserUnitController::class.java,
                GlobalExceptionHandler::class.java,
                TestMvcConfig::class.java,
                TestController::class.java
            )
            refresh()
        }

        mockMvc = MockMvcBuilders.webAppContextSetup(context)
            .addFilters<DefaultMockMvcBuilder>(context.getBean(FilterChainProxy::class.java))
            .build()
    }

    @AfterEach
    fun tearDown() {
        if (::context.isInitialized) context.close()
    }

    private fun login(
        rawEmail: String = email,
        rawPassword: String = password,
        expectedStatus: Int = 200
    ): MvcResult {
        return mockMvc.perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    jsonMapper.writeValueAsString(
                        mapOf("email" to rawEmail, "password" to rawPassword)
                    )
                )
        ).andExpect(status().`is`(expectedStatus)).andReturn()
    }

    private fun accessToken(): String {
        return jsonMapper.readTree(login().response.contentAsString)
            .path("accessToken").asString()
    }

    private fun adminRequests() = listOf(
        get("/api/v1/roles") to 200,
        get("/api/v1/permissions") to 200,
        get("/api/v1/users/${user.id}/roles") to 200,
        get("/api/v1/users/${user.id}/units") to 200,
        put("/api/v1/users/${user.id}/units")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""{"unitIds":["${assignedUnit.id}"]}""") to 200,
        put("/api/v1/users/${user.id}/roles")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""{"roles":["ADMIN"]}""") to 200,
        post("/api/v1/users")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""{"name":"New user","email":"new@example.com","password":"StrongPassword123"}""") to 201,
        post("/api/v1/units")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""{"name":"Loja Centro","code":"CENTRO"}""") to 201
    )

    @Test
    fun `should allow admin on all administrative endpoints`() {
        val token = accessToken()

        for ((request, expectedStatus) in adminRequests()) {
            mockMvc.perform(request.header(HttpHeaders.AUTHORIZATION, "Bearer $token"))
                .andExpect(status().`is`(expectedStatus))
        }
    }

    @Test
    fun `should return assigned units for the requested user`() {
        val token = accessToken()
        val result = mockMvc.perform(
            get("/api/v1/users/${user.id}/units")
                .header(HttpHeaders.AUTHORIZATION, "Bearer $token")
        ).andExpect(status().isOk).andReturn()

        val body = jsonMapper.readTree(result.response.contentAsString)
        assertEquals(user.id.toString(), body.path("userId").asString())
        assertEquals(1, body.path("units").size())
        assertEquals(assignedUnit.id.toString(), body.path("units").get(0).path("id").asString())
        assertEquals(assignedUnit.code, body.path("units").get(0).path("code").asString())
        verify(exactly = 1) { unitService.findByUserId(user.id) }
    }

    @Test
    fun `should forward requested units and return the updated assignments`() {
        val token = accessToken()
        val result = mockMvc.perform(
            put("/api/v1/users/${user.id}/units")
                .header(HttpHeaders.AUTHORIZATION, "Bearer $token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"unitIds":["${assignedUnit.id}"]}""")
        ).andExpect(status().isOk).andReturn()

        val body = jsonMapper.readTree(result.response.contentAsString)
        assertEquals(user.id.toString(), body.path("userId").asString())
        assertEquals(assignedUnit.id.toString(), body.path("units").get(0).path("id").asString())
        verify(exactly = 1) {
            unitService.assignUnits(user.id, AssignUnitsRequest(setOf(assignedUnit.id)))
        }
    }

    @Test
    fun `should accept an empty assignment to remove all user units`() {
        every { unitService.assignUnits(user.id, AssignUnitsRequest(emptySet())) } returns
            UserUnitsResponse(user.id, emptyList())
        val token = accessToken()
        val result = mockMvc.perform(
            put("/api/v1/users/${user.id}/units")
                .header(HttpHeaders.AUTHORIZATION, "Bearer $token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"unitIds":[]}""")
        ).andExpect(status().isOk).andReturn()

        assertEquals(0, jsonMapper.readTree(result.response.contentAsString).path("units").size())
        verify(exactly = 1) { unitService.assignUnits(user.id, AssignUnitsRequest(emptySet())) }
    }

    @Test
    fun `should reject invalid unit assignment payloads before invoking service`() {
        val token = accessToken()
        val tooManyIds = jsonMapper.writeValueAsString(
            mapOf("unitIds" to List(101) { UUID.randomUUID().toString() })
        )

        for (payload in listOf(tooManyIds, """{"unitIds":["invalid"]}""", "{}")) {
            mockMvc.perform(
                put("/api/v1/users/${user.id}/units")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer $token")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(payload)
            ).andExpect(status().isBadRequest)
        }

        verify(exactly = 0) { unitService.assignUnits(any(), any()) }
    }

    @Test
    fun `should return own units for operator using JWT subject despite supplied user ID`() {
        val operator = createUser("OPERATOR")
        every { repository.findWithRolesByEmailIgnoreCase(email) } returns operator
        every { repository.findWithRolesById(operator.id) } returns operator
        every { unitService.findByUserId(operator.id) } returns
            UserUnitsResponse(operator.id, listOf(assignedUnit))
        val token = accessToken()

        val result = mockMvc.perform(
            get("/api/v1/me/units")
                .param("userId", user.id.toString())
                .header(HttpHeaders.AUTHORIZATION, "Bearer $token")
        ).andExpect(status().isOk).andReturn()

        val body = jsonMapper.readTree(result.response.contentAsString)
        assertEquals(operator.id.toString(), body.path("userId").asString())
        assertEquals(1, body.path("units").size())
        assertEquals(assignedUnit.id.toString(), body.path("units").get(0).path("id").asString())
        verify(exactly = 1) { unitService.findByUserId(operator.id) }
        verify(exactly = 0) { unitService.findByUserId(user.id) }
    }

    @Test
    fun `should return own units for admin`() {
        val token = accessToken()
        val result = mockMvc.perform(
            get("/api/v1/me/units").header(HttpHeaders.AUTHORIZATION, "Bearer $token")
        ).andExpect(status().isOk).andReturn()

        assertEquals(
            user.id.toString(),
            jsonMapper.readTree(result.response.contentAsString).path("userId").asString()
        )
        verify(exactly = 1) { unitService.findByUserId(user.id) }
    }

    @Test
    fun `should return empty own units when no units are assigned`() {
        every { unitService.findByUserId(user.id) } returns UserUnitsResponse(user.id, emptyList())
        val token = accessToken()

        val result = mockMvc.perform(
            get("/api/v1/me/units").header(HttpHeaders.AUTHORIZATION, "Bearer $token")
        ).andExpect(status().isOk).andReturn()

        val body = jsonMapper.readTree(result.response.contentAsString)
        assertEquals(user.id.toString(), body.path("userId").asString())
        assertEquals(0, body.path("units").size())
    }

    @Test
    fun `should require a valid JWT to consult own units`() {
        mockMvc.perform(get("/api/v1/me/units")).andExpect(status().isUnauthorized)
        mockMvc.perform(
            get("/api/v1/me/units").header(HttpHeaders.AUTHORIZATION, "Bearer invalid")
        ).andExpect(status().isUnauthorized)

        verify(exactly = 0) { unitService.findByUserId(any()) }
    }

    @Test
    fun `should reject unit lookup when authenticated user no longer exists`() {
        val token = accessToken()
        every { repository.findWithRolesById(user.id) } returns null

        mockMvc.perform(get("/api/v1/me/units").header(HttpHeaders.AUTHORIZATION, "Bearer $token"))
            .andExpect(status().isUnauthorized)
        verify(exactly = 0) { unitService.findByUserId(any()) }
    }

    @Test
    fun `should deny modifications through own units endpoint`() {
        val token = accessToken()

        mockMvc.perform(
            put("/api/v1/me/units")
                .header(HttpHeaders.AUTHORIZATION, "Bearer $token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"unitIds":[]}""")
        ).andExpect(status().isForbidden)

        verify(exactly = 0) { unitService.assignUnits(any(), any()) }
    }

    @Test
    fun `should return own profile for operator using JWT subject despite supplied user ID`() {
        val operator = createUser("OPERATOR")
        every { repository.findWithRolesByEmailIgnoreCase(email) } returns operator
        every { repository.findWithRolesById(operator.id) } returns operator
        every { userService.findById(operator.id) } returns UserResponse(
            operator.id, "Updated name", "updated@example.com", true, operator.createdAt, operator.updatedAt
        )
        val token = accessToken()

        val result = mockMvc.perform(
            get("/api/v1/me")
                .param("userId", user.id.toString())
                .header(HttpHeaders.AUTHORIZATION, "Bearer $token")
        ).andExpect(status().isOk).andReturn()

        val body = jsonMapper.readTree(result.response.contentAsString)
        assertEquals(operator.id.toString(), body.path("id").asString())
        assertEquals("Updated name", body.path("name").asString())
        assertEquals("updated@example.com", body.path("email").asString())
        assertEquals(true, body.path("active").asBoolean())
        assertFalse(body.path("createdAt").asString().isBlank())
        assertFalse(body.path("updatedAt").asString().isBlank())
        assertFalse(body.has("password"))
        assertFalse(body.has("passwordHash"))
        assertEquals(6, body.size())
        verify(exactly = 1) { userService.findById(operator.id) }
        verify(exactly = 0) { userService.findById(user.id) }
    }

    @Test
    fun `should return own profile for admin`() {
        val token = accessToken()
        val result = mockMvc.perform(
            get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, "Bearer $token")
        ).andExpect(status().isOk).andReturn()

        assertEquals(
            user.id.toString(),
            jsonMapper.readTree(result.response.contentAsString).path("id").asString()
        )
        verify(exactly = 1) { userService.findById(user.id) }
    }

    @Test
    fun `should require a valid JWT to consult own profile`() {
        mockMvc.perform(get("/api/v1/me")).andExpect(status().isUnauthorized)
        mockMvc.perform(
            get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, "Bearer invalid")
        ).andExpect(status().isUnauthorized)

        verify(exactly = 0) { userService.findById(any()) }
    }

    @Test
    fun `should reject profile lookup when authenticated user no longer exists`() {
        val token = accessToken()
        every { repository.findWithRolesById(user.id) } returns null

        mockMvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, "Bearer $token"))
            .andExpect(status().isUnauthorized)
        verify(exactly = 0) { userService.findById(any()) }
    }

    @Test
    fun `should revoke admin access immediately when role is removed`() {
        val token = accessToken()
        user.roles.clear()
        user.roles.add(Role(name = "OPERATOR"))

        for ((request, _) in adminRequests()) {
            mockMvc.perform(request.header(HttpHeaders.AUTHORIZATION, "Bearer $token"))
                .andExpect(status().isForbidden)
        }
        verify { listOf(roleService, permissionService, userRoleService, userService, unitService) wasNot Called }
        mockMvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, "Bearer $token"))
            .andExpect(status().isOk)
    }

    @Test
    fun `should remove revoked permission from effective authentication while retaining current roles`() {
        val token = accessToken()
        user.roles.single().permissions.clear()
        every { userService.findById(user.id) } answers {
            val authentication = assertNotNull(SecurityContextHolder.getContext().authentication)
            val authorities = authentication.authorities.map { it.authority }.toSet()
            assertEquals(setOf("ROLE_ADMIN"), authorities)
            UserResponse(user.id, user.name, user.email, true, user.createdAt, user.updatedAt)
        }
        mockMvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, "Bearer $token"))
            .andExpect(status().isOk)
    }

    @Test
    fun `should reject all protected requests immediately when account is inactive`() {
        val token = accessToken()
        user.active = false
        for ((request, _) in adminRequests()) {
            mockMvc.perform(request.header(HttpHeaders.AUTHORIZATION, "Bearer $token"))
                .andExpect(status().isUnauthorized)
        }
        mockMvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, "Bearer $token"))
            .andExpect(status().isUnauthorized)
        verify { listOf(roleService, permissionService, userRoleService, userService, unitService) wasNot Called }
    }

    @Test
    fun `should require a new JWT to obtain newly granted admin role`() {
        user.roles.clear()
        user.roles.add(Role(name = "OPERATOR"))
        val oldToken = accessToken()
        user.roles.add(Role(name = "ADMIN"))
        mockMvc.perform(get("/api/v1/roles").header(HttpHeaders.AUTHORIZATION, "Bearer $oldToken"))
            .andExpect(status().isForbidden)
        val newToken = accessToken()
        mockMvc.perform(get("/api/v1/roles").header(HttpHeaders.AUTHORIZATION, "Bearer $newToken"))
            .andExpect(status().isOk)
    }

    private fun signedToken(
        issuer: String = "backend",
        audience: String = "backend-api",
        expiresAt: Instant = Instant.now().plusSeconds(900)
    ): String {
        val claims = JwtClaimsSet.builder()
            .issuer(issuer)
            .audience(listOf(audience))
            .subject(user.id.toString())
            .issuedAt(expiresAt.minusSeconds(900))
            .expiresAt(expiresAt)
            .claim("authorities", listOf("ROLE_ADMIN"))
            .build()

        return context.getBean(JwtEncoder::class.java).encode(
            JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(),
                claims
            )
        ).tokenValue
    }

    private fun assertInvalidCredentials(result: MvcResult) {
        val body = jsonMapper.readTree(result.response.contentAsString)
        assertEquals("INVALID_CREDENTIALS", body.path("code").asString())
        assertEquals("Invalid credentials", body.path("detail").asString())
    }

    @Test
    fun `should issue JWT on login and revalidate admin on protected requests`() {
        val result = login()
        val body = jsonMapper.readTree(result.response.contentAsString)
        val token = body.path("accessToken").asString()
        val jwt = context.getBean(JwtDecoder::class.java).decode(token)

        assertEquals("no-store", result.response.getHeader(HttpHeaders.CACHE_CONTROL))
        assertEquals("Bearer", body.path("tokenType").asString())
        assertEquals(900, body.path("expiresIn").asInt())
        assertEquals(43, body.path("refreshToken").asString().length)
        assertFalse(body.path("refreshExpiresAt").asString().isBlank())
        assertEquals(user.id.toString(), jwt.subject)
        assertEquals("backend", jwt.getClaimAsString("iss"))
        assertEquals(listOf("backend-api"), jwt.audience)
        assertEquals(
            900L,
            assertNotNull(jwt.expiresAt).epochSecond - assertNotNull(jwt.issuedAt).epochSecond
        )
        assertEquals(
            setOf("ROLE_ADMIN", "USER_READ"),
            assertNotNull(jwt.getClaimAsStringList("authorities")).toSet()
        )
        assertFalse(jwt.claims.containsKey("password"))
        assertFalse(jwt.claims.containsKey("passwordHash"))
        assertFalse(jwt.claims.containsKey("mfa_enrollment"))
        assertFalse(body.has("mfaRequired"))
        assertFalse(body.has("challengeToken"))

        mockMvc.perform(get("/api/v1/roles").header(HttpHeaders.AUTHORIZATION, "Bearer $token"))
            .andExpect(status().isOk)
            .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE))

        verify(exactly = 1) { repository.findWithRolesByEmailIgnoreCase(email) }
        verify(exactly = 1) { repository.findWithRolesById(user.id) }
    }

    @Test
    fun `should reject incorrect password on login`() {
        assertInvalidCredentials(login(rawPassword = "wrong-password", expectedStatus = 401))
    }

    @Test
    fun `should reject unknown user with generic credentials error`() {
        every { repository.findWithRolesByEmailIgnoreCase("unknown@example.com") } returns null
        assertInvalidCredentials(login(rawEmail = "unknown@example.com", expectedStatus = 401))
    }

    @Test
    fun `should reject inactive user on login`() {
        every { repository.findWithRolesByEmailIgnoreCase(email) } returns createUser(active = false)
        assertInvalidCredentials(login(expectedStatus = 401))
    }

    @Test
    fun `should reject invalid login payload before querying database`() {
        login(rawEmail = "invalid", rawPassword = "", expectedStatus = 400)
        verify(exactly = 0) { repository.findWithRolesByEmailIgnoreCase(any()) }
    }

    @Test
    fun `should deny valid JWT without admin role`() {
        val operator = createUser("OPERATOR")
        every { repository.findWithRolesByEmailIgnoreCase(email) } returns operator
        every { repository.findWithRolesById(operator.id) } returns operator
        val token = accessToken()

        for ((request, _) in adminRequests()) {
            mockMvc.perform(request.header(HttpHeaders.AUTHORIZATION, "Bearer $token"))
                .andExpect(status().isForbidden)
        }

        verify { listOf(roleService, permissionService, userRoleService, userService, unitService) wasNot Called }
    }

    @Test
    fun `should require authentication for protected endpoint`() {
        for ((request, _) in adminRequests()) {
            mockMvc.perform(request).andExpect(status().isUnauthorized)
        }
    }

    @Test
    fun `should deny unmapped endpoints even for admin`() {
        val token = accessToken()

        mockMvc.perform(get("/api/v1/unmapped").header(HttpHeaders.AUTHORIZATION, "Bearer $token"))
            .andExpect(status().isForbidden)
    }

    @Test
    fun `should reject HTTP Basic authentication`() {
        val credentials = Base64.getEncoder().encodeToString("$email:$password".toByteArray())

        mockMvc.perform(get("/api/v1/roles").header(HttpHeaders.AUTHORIZATION, "Basic $credentials"))
            .andExpect(status().isUnauthorized)

        verify(exactly = 0) { repository.findWithRolesByEmailIgnoreCase(any()) }
    }

    @Test
    fun `should reject JWT with tampered signature`() {
        val parts = signedToken().split('.').toMutableList()
        parts[2] = (if (parts[2].startsWith('A')) "B" else "A") + parts[2].drop(1)
        val token = parts.joinToString(".")

        mockMvc.perform(get("/api/v1/roles").header(HttpHeaders.AUTHORIZATION, "Bearer $token"))
            .andExpect(status().isUnauthorized)
    }

    @Test
    fun `should reject expired JWT beyond clock tolerance`() {
        val token = signedToken(expiresAt = Instant.now().minusSeconds(120))

        mockMvc.perform(get("/api/v1/roles").header(HttpHeaders.AUTHORIZATION, "Bearer $token"))
            .andExpect(status().isUnauthorized)
    }

    @Test
    fun `should reject JWT from another issuer`() {
        val token = signedToken(issuer = "another-backend")

        mockMvc.perform(get("/api/v1/roles").header(HttpHeaders.AUTHORIZATION, "Bearer $token"))
            .andExpect(status().isUnauthorized)
    }

    @Test
    fun `should reject JWT intended for another audience`() {
        val token = signedToken(audience = "another-api")

        mockMvc.perform(get("/api/v1/roles").header(HttpHeaders.AUTHORIZATION, "Bearer $token"))
            .andExpect(status().isUnauthorized)
    }

    @Test
    fun `should deny API documentation unless explicitly enabled in dev`() {
        for (path in listOf("/swagger", "/swagger-ui.html", "/swagger-ui/index.html", "/v3/api-docs", "/v3/api-docs.yaml")) {
            mockMvc.perform(get(path)).andExpect(status().isUnauthorized)
            mockMvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, "Bearer ${accessToken()}"))
                .andExpect(status().isForbidden)
        }
    }

    @Test
    fun `should deny documentation in production even when flag is enabled`() {
        configureContext(profile = "prod", docsEnabled = true)
        mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isUnauthorized)
        mockMvc.perform(get("/swagger-ui/index.html").header(HttpHeaders.AUTHORIZATION, "Bearer ${accessToken()}"))
            .andExpect(status().isForbidden)
    }

    private fun refreshRequest(path: String, token: String) = post("/api/v1/auth/$path")
        .contentType(MediaType.APPLICATION_JSON)
        .content(jsonMapper.writeValueAsString(mapOf("refreshToken" to token)))

    @Test
    fun `should refresh without access token and reject replay`() {
        val original = jsonMapper.readTree(login().response.contentAsString)
            .path("refreshToken").asString()
        val result = mockMvc.perform(refreshRequest("refresh", original))
            .andExpect(status().isOk)
            .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
            .andReturn()
        val next = jsonMapper.readTree(result.response.contentAsString)
            .path("refreshToken").asString()
        assertFalse(original == next)

        val replay = mockMvc.perform(refreshRequest("refresh", original))
            .andExpect(status().isUnauthorized).andReturn()
        assertEquals(
            "INVALID_REFRESH_TOKEN",
            jsonMapper.readTree(replay.response.contentAsString).path("code").asString()
        )
        mockMvc.perform(refreshRequest("refresh", next)).andExpect(status().isUnauthorized)
    }

    @Test
    fun `should logout without access token and prevent renewal`() {
        val token = jsonMapper.readTree(login().response.contentAsString)
            .path("refreshToken").asString()

        repeat(2) {
            mockMvc.perform(refreshRequest("logout", token))
                .andExpect(status().isNoContent)
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
        }
        mockMvc.perform(refreshRequest("refresh", token)).andExpect(status().isUnauthorized)
    }

    @Test
    fun `should reject unknown refresh token and accept idempotent logout`() {
        val token = RefreshTokenCodec().generate()
        mockMvc.perform(refreshRequest("refresh", token)).andExpect(status().isUnauthorized)
        mockMvc.perform(refreshRequest("logout", token)).andExpect(status().isNoContent)
    }

    @Test
    fun `should reject invalid refresh and logout payloads`() {
        for (path in listOf("refresh", "logout")) {
            mockMvc.perform(refreshRequest(path, "invalid"))
                .andExpect(status().isBadRequest)
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableWebMvc
    class TestMvcConfig

    @TestComponent
    @RestController
    class TestController {
        @GetMapping("/swagger-ui/index.html")
        fun swagger() = "swagger"
    }
}
