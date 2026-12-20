package com.igorgoulart.backend.stock

import com.igorgoulart.backend.product.dto.AssignUnitProductRequest
import com.igorgoulart.backend.product.dto.ProductRequest
import com.igorgoulart.backend.product.repository.ProductRepository
import com.igorgoulart.backend.product.service.ProductService
import com.igorgoulart.backend.product.service.UnitProductService
import com.igorgoulart.backend.stock.dto.CreateStockMovementRequest
import com.igorgoulart.backend.stock.entity.StockMovementType
import com.igorgoulart.backend.stock.exception.StockCapacityExceededException
import com.igorgoulart.backend.stock.repository.StockRepository
import com.igorgoulart.backend.stock.service.StockService
import com.igorgoulart.backend.unit.entity.StoreUnit
import com.igorgoulart.backend.unit.repository.UnitRepository
import com.igorgoulart.backend.authorization.repository.RoleRepository
import com.igorgoulart.backend.user.entity.User
import com.igorgoulart.backend.user.repository.UserRepository
import org.junit.jupiter.api.*
import org.flywaydb.core.Flyway
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.dao.OptimisticLockingFailureException
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.*
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.sql.DataSource
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@ActiveProfiles("dev")
@SpringBootTest(properties = ["security.refresh-token.cleanup-enabled=false"])
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class InventoryIntegrationTest {
    companion object {
        private val schema = "inventory_test_" + UUID.randomUUID().toString().replace("-", "")

        @JvmStatic
        @DynamicPropertySource
        fun databaseSchema(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.hikari.schema") { schema }
            registry.add("spring.flyway.schemas") { schema }
            registry.add("spring.flyway.default-schema") { schema }
            registry.add("spring.jpa.properties.hibernate.default_schema") { schema }
        }
    }

    @Autowired private lateinit var mvc: MockMvc
    @Autowired private lateinit var encoder: JwtEncoder
    @Autowired private lateinit var users: UserRepository
    @Autowired private lateinit var roles: RoleRepository
    @Autowired private lateinit var products: ProductRepository
    @Autowired private lateinit var units: UnitRepository
    @Autowired private lateinit var stocks: StockRepository
    @Autowired private lateinit var productService: ProductService
    @Autowired private lateinit var unitProducts: UnitProductService
    @Autowired private lateinit var stock: StockService
    @Autowired private lateinit var jdbc: JdbcTemplate
    @Autowired private lateinit var transactionManager: PlatformTransactionManager
    @Autowired private lateinit var dataSource: DataSource

    private val json = JsonMapper.builder().build()
    private lateinit var user: User
    private lateinit var adminToken: String
    private lateinit var unitId: UUID
    private lateinit var productId: UUID
    private lateinit var sku: String
    private val stockPath get() = "/api/v1/units/$unitId/products/$productId/stock"
    private val assignmentPath get() = "/api/v1/units/$unitId/products/$productId"

    @BeforeAll
    fun createUser() {
        user = users.saveAndFlush(User(name = "Inventory admin", email = "inventory@example.com", passwordHash = "unused",
            roles = mutableSetOf(checkNotNull(roles.findByName("ADMIN")))))
        adminToken = token("ADMIN")
    }

    @BeforeEach
    fun createInventory() {
        unitId = units.saveAndFlush(StoreUnit(name = "Inventory unit", code = UUID.randomUUID().toString())).id
        sku = UUID.randomUUID().toString().uppercase()
        productId = productService.create(ProductRequest("Inventory product", sku)).id
        unitProducts.assign(unitId, AssignUnitProductRequest(productId, BigDecimal("19.90")))
    }

    @AfterAll
    fun dropSchema() {
        jdbc.execute("DROP SCHEMA $schema CASCADE")
    }

    private fun token(role: String): String {
        val now = Instant.now()
        return encoder.encode(JwtEncoderParameters.from(
            JwsHeader.with(MacAlgorithm.HS256).build(),
            JwtClaimsSet.builder().issuer("backend").audience(listOf("backend-api"))
                .subject(user.id.toString()).issuedAt(now).expiresAt(now.plusSeconds(300))
                .claim("authorities", listOf("ROLE_$role")).build()
        )).tokenValue
    }

    private fun request(builder: MockHttpServletRequestBuilder, expected: Int, payload: String? = null,
                        bearer: String? = adminToken): JsonNode {
        if (bearer != null) builder.header(HttpHeaders.AUTHORIZATION, "Bearer $bearer")
        if (payload != null) builder.contentType(MediaType.APPLICATION_JSON).content(payload)
        val result = mvc.perform(builder).andReturn().response
        assertEquals(expected, result.status, result.contentAsString)
        if (expected in setOf(400, 404, 409)) {
            assertTrue(result.contentType?.startsWith("application/problem+json") == true)
        }
        return if (result.contentAsString.isBlank()) json.createObjectNode() else json.readTree(result.contentAsString)
    }

    private fun movement(type: StockMovementType, quantity: String, reason: String = "Inventory test") =
        stock.createMovement(unitId, productId, user.id, CreateStockMovementRequest(type, BigDecimal(quantity), reason))

    private fun assertBalance(expected: String) {
        assertEquals(0, BigDecimal(expected).compareTo(stock.findByProductId(unitId, productId).quantity))
    }

    @Test
    fun `should expose product creation updates pagination and uniqueness`() {
        val suffix = UUID.randomUUID().toString()
        val created = request(post("/api/v1/products"), 201,
            """{"name":" Coffee ","sku":" coffee-$suffix ","barcode":" $suffix "}""")
        val id = created.path("id").asString()
        assertEquals("Coffee", created.path("name").asString())
        assertEquals("COFFEE-$suffix".uppercase(), created.path("sku").asString())
        assertEquals(suffix, created.path("barcode").asString())
        request(get("/api/v1/products/$id"), 200)
        val page = request(get("/api/v1/products").param("size", "1"), 200)
        assertEquals(1, page.path("items").size())
        assertTrue(page.path("totalElements").asLong() >= 2)
        val duplicateSku = request(post("/api/v1/products"), 409,
            """{"name":"Other","sku":"coffee-$suffix"}""")
        assertEquals("PRODUCT_ALREADY_EXISTS", duplicateSku.path("code").asString())
        request(post("/api/v1/products"), 409,
            """{"name":"Other","sku":"other-$suffix","barcode":"$suffix"}""")
        val updated = request(put("/api/v1/products/$id"), 200,
            """{"name":"New name","sku":"new-$suffix","active":false}""")
        assertEquals("New name", updated.path("name").asString())
        assertTrue(updated.path("barcode").isNull)
        assertTrue(!updated.path("active").asBoolean())
        request(get("/api/v1/products/${UUID.randomUUID()}"), 404)
    }

    @Test
    fun `should create zero stock per assignment and preserve it when price changes`() {
        assertBalance("0")
        request(get(assignmentPath), 200)
        val list = request(get("/api/v1/units/$unitId/products"), 200)
        assertEquals(1, list.path("items").size())
        request(post("/api/v1/units/$unitId/products"), 409,
            """{"productId":"$productId","price":10.00}""")
        movement(StockMovementType.ENTRY, "5.250")
        val updated = request(put(assignmentPath), 200, """{"price":25.50,"active":true}""")
        assertEquals(0, BigDecimal("25.50").compareTo(updated.path("price").decimalValue()))
        assertBalance("5.250")
        val otherUnit = units.saveAndFlush(StoreUnit(name = "Other", code = UUID.randomUUID().toString()))
        request(get("/api/v1/units/${otherUnit.id}/products/$productId/stock"), 404)
        request(post("/api/v1/units/${otherUnit.id}/products"), 201,
            """{"productId":"$productId","price":9.90}""")
        assertEquals(BigDecimal("0.000"), stock.findByProductId(otherUnit.id, productId).quantity)
        assertBalance("5.250")
    }

    @Test
    fun `should atomically apply signed movements and record JWT author in history`() {
        val created = request(post("$stockPath/movements"), 201,
            """{"type":"ENTRY","quantity":10.500,"reason":" Receipt ","createdBy":"${UUID.randomUUID()}"}""")
        assertEquals(user.id.toString(), created.path("createdBy").asString())
        assertEquals("Receipt", created.path("reason").asString())
        request(post("$stockPath/movements"), 201, """{"type":"EXIT","quantity":-2.250,"reason":"Sale"}""")
        request(post("$stockPath/movements"), 201, """{"type":"ADJUSTMENT","quantity":-0.250,"reason":"Count"}""")
        request(post("$stockPath/movements"), 201, """{"type":"ADJUSTMENT","quantity":1.000,"reason":"Correction"}""")
        val balance = request(get(stockPath), 200)
        assertEquals(4L, balance.path("version").asLong())
        assertBalance("9.000")
        val history = request(get("$stockPath/movements").param("size", "2"), 200)
        assertEquals(2, history.path("items").size())
        assertEquals(4L, history.path("totalElements").asLong())
        assertEquals("Correction", history.path("items").first().path("reason").asString())
    }

    @Test
    fun `should reject invalid movement directions insufficient stock and malformed payloads`() {
        for (body in listOf(
            """{"type":"ENTRY","quantity":-1,"reason":"Invalid"}""",
            """{"type":"EXIT","quantity":1,"reason":"Invalid"}""",
            """{"type":"ADJUSTMENT","quantity":0,"reason":"Invalid"}""",
            """{"type":"ENTRY","quantity":1.0001,"reason":"Invalid"}""",
            """{"type":"ENTRY","quantity":1,"reason":" "}""",
            """{"type":"UNKNOWN","quantity":1,"reason":"Invalid"}""",
            "{}"
        )) request(post("$stockPath/movements"), 400, body)
        val insufficient = request(post("$stockPath/movements"), 409,
            """{"type":"EXIT","quantity":-1,"reason":"Sale"}""")
        assertEquals("INSUFFICIENT_STOCK", insufficient.path("code").asString())
        assertBalance("0")
        assertEquals(0L, request(get("$stockPath/movements"), 200).path("totalElements").asLong())
    }

    @Test
    fun `should validate product price route and pagination inputs`() {
        for (body in listOf(
            """{"name":" ","sku":"valid"}""",
            """{"name":"Product","sku":" "}""",
            """{"name":"Product","sku":"valid","barcode":" "}""",
            "{}"
        )) request(post("/api/v1/products"), 400, body)
        for (price in listOf("-1", "1.001", "10000000000")) {
            request(put(assignmentPath), 400, """{"price":$price,"active":true}""")
        }
        request(get("/api/v1/products/not-a-uuid"), 400)
        request(get("/api/v1/products").param("page", "-1"), 400)
        request(get("/api/v1/units/$unitId/products").param("size", "101"), 400)
        request(get("$stockPath/movements").param("size", "0"), 400)
        request(get("/api/v1/units/${UUID.randomUUID()}/products"), 400)
        request(post("/api/v1/units/$unitId/products"), 404,
            """{"productId":"${UUID.randomUUID()}","price":1}""")
    }

    @Test
    fun `should block movements for inactive inventory while preserving readable history`() {
        movement(StockMovementType.ENTRY, "1")
        request(put(assignmentPath), 200, """{"price":19.90,"active":false}""")
        val conflict = request(post("$stockPath/movements"), 409,
            """{"type":"EXIT","quantity":-1,"reason":"Sale"}""")
        assertEquals("INACTIVE_INVENTORY", conflict.path("code").asString())
        request(get(stockPath), 200)
        request(get("$stockPath/movements"), 200)
        request(put(assignmentPath), 200, """{"price":19.90,"active":true}""")
        val product = products.findById(productId).orElseThrow()
        product.active = false
        products.saveAndFlush(product)
        request(post("$stockPath/movements"), 409,
            """{"type":"ENTRY","quantity":1,"reason":"Receipt"}""")
        request(put(assignmentPath), 409, """{"price":19.90,"active":true}""")
        product.active = true
        products.saveAndFlush(product)
        val unit = units.findById(unitId).orElseThrow()
        unit.active = false
        units.saveAndFlush(unit)
        request(post("$stockPath/movements"), 409,
            """{"type":"ENTRY","quantity":1,"reason":"Receipt"}""")
        assertBalance("1")
    }

    @Test
    fun `should roll back balance update if inserting movement fails`() {
        assertFailsWith<DataIntegrityViolationException> { movement(StockMovementType.ENTRY, "1", " ") }
        assertBalance("0")
        assertEquals(0L, stock.findByProductId(unitId, productId).version)
        assertEquals(0L, stock.findMovements(unitId, productId, 0, 20).totalElements)
    }

    @Test
    fun `should reject balance overflow without losing previous history`() {
        movement(StockMovementType.ENTRY, "99999999999.999")
        assertFailsWith<StockCapacityExceededException> { movement(StockMovementType.ENTRY, "0.001") }
        assertBalance("99999999999.999")
        assertEquals(1L, stock.findMovements(unitId, productId, 0, 20).totalElements)
    }

    @Test
    fun `should prevent concurrent withdrawals from selling the same stock twice`() {
        movement(StockMovementType.ENTRY, "1")
        val ready = CountDownLatch(2)
        val start = CountDownLatch(1)
        val executor = Executors.newFixedThreadPool(2)
        try {
            val futures = (1..2).map {
                executor.submit(Callable {
                    runCatching {
                        TransactionTemplate(transactionManager).execute {
                            // Both transactions retain the same managed stock version before either writes.
                            stocks.findByUnitProductUnitIdAndUnitProductProductId(unitId, productId)
                            ready.countDown()
                            check(start.await(10, TimeUnit.SECONDS))
                            movement(StockMovementType.EXIT, "-1")
                        }
                    }
                })
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS))
            start.countDown()
            val results = futures.map { it.get(15, TimeUnit.SECONDS) }
            assertEquals(1, results.count { it.isSuccess })
            assertTrue(results.single { it.isFailure }.exceptionOrNull() is OptimisticLockingFailureException)
            assertBalance("0")
            assertEquals(2L, stock.findMovements(unitId, productId, 0, 20).totalElements)
        } finally {
            start.countDown()
            executor.shutdownNow()
        }
    }

    @Test
    fun `should initialize zero stock for assignments that predate the stock migration`() {
        val migrationSchema = "inventory_upgrade_" + UUID.randomUUID().toString().replace("-", "")
        try {
            Flyway.configure().dataSource(dataSource).schemas(migrationSchema).defaultSchema(migrationSchema)
                .target("11").load().migrate()
            val oldUnitId = UUID.randomUUID()
            val oldProductId = UUID.randomUUID()
            val assignmentId = UUID.randomUUID()
            jdbc.update("INSERT INTO $migrationSchema.units (id, name, code) VALUES (?, 'Old unit', 'OLD')", oldUnitId)
            jdbc.update("INSERT INTO $migrationSchema.products (id, name, sku) VALUES (?, 'Old product', 'OLD')", oldProductId)
            jdbc.update("INSERT INTO $migrationSchema.unit_products (id, unit_id, product_id, price) VALUES (?, ?, ?, 10)",
                assignmentId, oldUnitId, oldProductId)
            Flyway.configure().dataSource(dataSource).schemas(migrationSchema).defaultSchema(migrationSchema)
                .load().migrate()
            assertEquals(BigDecimal("0.000"), jdbc.queryForObject(
                "SELECT quantity FROM $migrationSchema.stocks WHERE unit_product_id = ?",
                BigDecimal::class.java, assignmentId
            ))
            assertEquals(0L, jdbc.queryForObject("SELECT COUNT(*) FROM $migrationSchema.stock_movements", Long::class.java))
        } finally {
            jdbc.execute("DROP SCHEMA IF EXISTS $migrationSchema CASCADE")
        }
    }

    @Test
    fun `should restrict every inventory endpoint to authenticated admins`() {
        val operator = token("OPERATOR")
        val builders = listOf<() -> MockHttpServletRequestBuilder>(
            { get("/api/v1/products") },
            { post("/api/v1/products").contentType(MediaType.APPLICATION_JSON).content("""{"name":"Product","sku":"new"}""") },
            { get("/api/v1/products/$productId") },
            { put("/api/v1/products/$productId").contentType(MediaType.APPLICATION_JSON).content("""{"name":"Product","sku":"new"}""") },
            { get("/api/v1/units/$unitId/products") },
            { post("/api/v1/units/$unitId/products").contentType(MediaType.APPLICATION_JSON).content("""{"productId":"$productId","price":1}""") },
            { get(assignmentPath) },
            { put(assignmentPath).contentType(MediaType.APPLICATION_JSON).content("""{"price":1,"active":true}""") },
            { get(stockPath) },
            { get("$stockPath/movements") },
            { post("$stockPath/movements").contentType(MediaType.APPLICATION_JSON).content("""{"type":"ENTRY","quantity":1,"reason":"Receipt"}""") }
        )
        for (builder in builders) {
            request(builder(), 401, bearer = null)
            request(builder(), 403, bearer = operator)
        }
        assertBalance("0")
    }
}
