package com.igorgoulart.backend.config

import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@SpringBootTest(properties = ["security.refresh-token.cleanup-enabled=false", "security.docs.enabled=true"])
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class OpenApiDocumentationTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    private lateinit var document: JsonNode

    @BeforeAll
    fun loadPublicDocumentation() {
        val result = mockMvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk)
            .andReturn()
        document = JsonMapper.builder().build().readTree(result.response.contentAsString)
    }

    @Test
    fun `should render swagger UI only in the opted-in development context`() {
        mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk)
    }

    @Test
    fun `all API operations have descriptions tags unique IDs and applicable responses`() {
        val expected = mapOf(
            "/api/v1/auth/login" to mapOf("post" to setOf("200", "400", "401")),
            "/api/v1/auth/refresh" to mapOf("post" to setOf("200", "400", "401")),
            "/api/v1/auth/logout" to mapOf("post" to setOf("204", "400")),
            "/api/v1/users" to mapOf("post" to setOf("201", "400", "401", "403", "409")),
            "/api/v1/me" to mapOf("get" to setOf("200", "401", "404")),
            "/api/v1/roles" to mapOf("get" to setOf("200", "401", "403")),
            "/api/v1/permissions" to mapOf("get" to setOf("200", "401", "403")),
            "/api/v1/users/{userId}/roles" to mapOf(
                "get" to setOf("200", "400", "401", "403", "404"),
                "put" to setOf("200", "400", "401", "403", "404")
            ),
            "/api/v1/units" to mapOf("post" to setOf("201", "400", "401", "403", "409")),
            "/api/v1/users/{userId}/units" to mapOf(
                "get" to setOf("200", "400", "401", "403", "404"),
                "put" to setOf("200", "400", "401", "403", "404")
            ),
            "/api/v1/me/units" to mapOf("get" to setOf("200", "401", "404")),
            "/api/v1/products" to mapOf(
                "get" to setOf("200", "400", "401", "403"),
                "post" to setOf("201", "400", "401", "403", "409")
            ),
            "/api/v1/products/{productId}" to mapOf(
                "get" to setOf("200", "400", "401", "403", "404"),
                "put" to setOf("200", "400", "401", "403", "404", "409")
            ),
            "/api/v1/units/{unitId}/products" to mapOf(
                "get" to setOf("200", "400", "401", "403"),
                "post" to setOf("201", "400", "401", "403", "404", "409")
            ),
            "/api/v1/units/{unitId}/products/{productId}" to mapOf(
                "get" to setOf("200", "400", "401", "403", "404"),
                "put" to setOf("200", "400", "401", "403", "404", "409")
            ),
            "/api/v1/units/{unitId}/products/{productId}/stock" to mapOf(
                "get" to setOf("200", "400", "401", "403", "404")
            ),
            "/api/v1/units/{unitId}/products/{productId}/stock/movements" to mapOf(
                "get" to setOf("200", "400", "401", "403", "404"),
                "post" to setOf("201", "400", "401", "403", "404", "409")
            ),
            "/api/v1/payment-methods" to mapOf(
                "get" to setOf("200", "400", "401", "403"),
                "post" to setOf("201", "400", "401", "403", "409")
            ),
            "/api/v1/payment-methods/{methodId}" to mapOf(
                "get" to setOf("200", "400", "401", "403", "404"),
                "put" to setOf("200", "400", "401", "403", "404", "409")
            ),
            "/api/v1/units/{unitId}/sales" to mapOf(
                "get" to setOf("200", "400", "401", "403"),
                "post" to setOf("201", "400", "401", "403", "404", "409")
            ),
            "/api/v1/units/{unitId}/sales/{saleId}" to mapOf(
                "get" to setOf("200", "400", "401", "403", "404")
            ),
            "/api/v1/units/{unitId}/sales/{saleId}/complete" to mapOf(
                "post" to setOf("200", "400", "401", "403", "404", "409")
            ),
            "/api/v1/units/{unitId}/sales/{saleId}/cancel" to mapOf(
                "post" to setOf("200", "400", "401", "403", "404", "409")
            ),
            "/api/v1/units/{unitId}/sales/{saleId}/refund" to mapOf(
                "post" to setOf("200", "400", "401", "403", "404", "409")
            ),
            "/api/v1/units/{unitId}/assistant/chat" to mapOf(
                "post" to setOf("200", "400", "401", "403", "404", "500")
            )
        )
        val tags = document.path("tags").asSequence().map { it.path("name").asString() }.toSet()
        assertTrue(document.path("info").path("version").asString().isNotBlank())
        document.path("tags").forEach { assertTrue(it.path("description").asString().isNotBlank()) }
        assertEquals(expected.keys, document.path("paths").propertyNames().toSet())

        val ids = mutableSetOf<String>()
        expected.forEach { (path, methods) ->
            val pathItem = document.path("paths").path(path)
            assertEquals(methods.keys, pathItem.propertyNames().toSet(), path)
            methods.forEach { (method, codes) ->
                val operation = pathItem.path(method)
                val label = "$method $path"
                assertTrue(operation.path("summary").asString().isNotBlank(), label)
                assertTrue(operation.path("description").asString().isNotBlank(), label)
                val id = operation.path("operationId").asString()
                assertTrue(id.isNotBlank() && ids.add(id), label)
                assertEquals(1, operation.path("tags").size(), label)
                assertTrue(operation.path("tags").first().asString() in tags, label)
                assertEquals(codes, operation.path("responses").propertyNames().toSet(), label)
                codes.forEach { code ->
                    val response = resolve(operation.path("responses").path(code))
                    assertTrue(response.path("description").asString().isNotBlank(), "$label $code")
                    if (code.startsWith("2") && code != "204") {
                        assertEquals(setOf("application/json"), response.path("content").propertyNames().toSet(), label)
                        assertFalse(
                            response.path("content").path("application/json").path("schema").isMissingNode,
                            "$label: $response"
                        )
                    }
                    val example = response.at("/content/application~1problem+json/example")
                    if (!example.isMissingNode) {
                        assertEquals(code.toInt(), example.path("status").asInt(), label)
                    }
                }
            }
        }
    }

    @Test
    fun `public authentication operations override global bearer security and document no-store`() {
        assertEquals("bearer", document.at("/components/securitySchemes/bearerAuth/scheme").asString())
        assertTrue(document.path("security").any { it.has("bearerAuth") })
        operations().forEach { (path, operation) ->
            if (path.startsWith("/api/v1/auth/")) {
                assertTrue(operation.has("security"), path)
                assertTrue(operation.path("security").isEmpty, path)
                val success = if (path.endsWith("logout")) "204" else "200"
                assertEquals(
                    "no-store",
                    operation.path("responses").path(success).at("/headers/Cache-Control/schema/example").asString(),
                    path
                )
            } else {
                assertFalse(operation.has("security") && operation.path("security").isEmpty, path)
            }
        }
        assertTrue(document.path("paths").path("/api/v1/auth/logout").at("/post/responses/204/content").isMissingNode)
    }

    @Test
    fun `business errors use problem details while security filter errors have no body`() {
        document.at("/components/responses").properties().forEach { (name, response) ->
            if (name in setOf("Unauthenticated", "Forbidden")) {
                assertFalse(response.has("content"), name)
            } else {
                val schema = response.at("/content/application~1problem+json/schema")
                assertEquals("#/components/schemas/ApiProblem", schema.path("\$ref").asString(), name)
            }
        }
        val properties = document.at("/components/schemas/ApiProblem/properties")
        assertTrue(properties.has("code"))
        assertTrue(properties.has("errors"))
        assertTrue(properties.has("roles"))
        assertTrue(properties.has("unitIds"))
    }

    @Test
    fun `DTO schemas describe fields retain validation and mark passwords write only`() {
        document.at("/components/schemas").properties().forEach { (name, schema) ->
            assertTrue(schema.path("description").asString().isNotBlank(), name)
            schema.path("properties").properties().forEach { (field, property) ->
                assertTrue(property.path("description").asString().isNotBlank(), "$name.$field")
            }
        }
        for (name in listOf("LoginRequest", "CreateUserRequest")) {
            assertTrue(document.at("/components/schemas/$name/properties/password/writeOnly").asBoolean(), name)
        }
        assertEquals(15, document.at("/components/schemas/CreateUserRequest/properties/password/minLength").asInt())
        assertEquals(72, document.at("/components/schemas/CreateUserRequest/properties/password/maxLength").asInt())
        assertEquals(1, document.at("/components/schemas/AssignRolesRequest/properties/roles/minItems").asInt())
        assertEquals(100, document.at("/components/schemas/AssignUnitsRequest/properties/unitIds/maxItems").asInt())
        assertTrue(document.at("/components/schemas/TokenPairResponse/properties").has("refreshToken"))
        assertFalse(document.at("/components/schemas/UserResponse/properties").has("password"))
        assertEquals(100, document.at("/components/schemas/CreateSaleRequest/properties/idempotencyKey/maxLength").asInt())
        assertEquals(1, document.at("/components/schemas/CreateSaleRequest/properties/items/minItems").asInt())
        assertEquals(100, document.at("/components/schemas/CreateSaleRequest/properties/items/maxItems").asInt())
        assertEquals(400, document.at("/components/schemas/ReverseSaleRequest/properties/reason/maxLength").asInt())
        assertEquals(setOf("COMPLETED", "PENDING", "REFUNDED", "CANCELED"),
            document.at("/components/schemas/SaleSummaryResponse/properties/status/enum")
                .asSequence().map { it.asString() }.toSet())
        assertFalse(document.at("/components/schemas/CreateSaleRequest/properties").has("createdBy"))
        assertFalse(document.at("/components/schemas/CreateSaleItemRequest/properties").has("unitPrice"))
    }

    @Test
    fun `all schema and response references resolve`() {
        fun checkReferences(node: JsonNode) {
            if (node.isObject && node.has("\$ref")) {
                val reference = node.path("\$ref").asString()
                assertTrue(reference.startsWith("#/"), reference)
                assertFalse(resolve(node).isMissingNode, reference)
            }
            if (node.isObject || node.isArray) node.forEach { checkReferences(it) }
        }
        checkReferences(document)
    }

    @Test
    fun `route parameters are documented and authentication principal is hidden`() {
        operations().forEach { (path, operation) ->
            val parameters = operation.path("parameters")
            val expectedPathNames = Regex("\\{([^}]+)}").findAll(path).map { it.groupValues[1] }.toSet()
            val pathParameters = parameters.filter { it.path("in").asString() == "path" }
            assertEquals(expectedPathNames, pathParameters.map { it.path("name").asString() }.toSet(), path)
            parameters.forEach { parameter ->
                assertTrue(parameter.path("description").asString().isNotBlank(), path)
                assertTrue(parameter.has("example"), path)
                if (parameter.path("in").asString() == "path") {
                    assertTrue(parameter.path("required").asBoolean(), path)
                    assertEquals("uuid", parameter.at("/schema/format").asString(), path)
                } else {
                    assertEquals("query", parameter.path("in").asString(), path)
                    assertTrue(parameter.path("name").asString() in setOf("page", "size"), path)
                }
            }
        }
    }

    private fun operations(): List<Pair<String, JsonNode>> = document.path("paths").properties().flatMap { (path, item) ->
        item.properties().map { (_, operation) -> path to operation }
    }

    private fun resolve(node: JsonNode): JsonNode = if (node.has("\$ref")) {
        document.at(node.path("\$ref").asString().removePrefix("#"))
    } else node
}
