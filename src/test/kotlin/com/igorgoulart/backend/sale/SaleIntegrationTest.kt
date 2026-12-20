package com.igorgoulart.backend.sale

import com.igorgoulart.backend.payment.dto.PaymentMethodRequest
import com.igorgoulart.backend.payment.exception.InactivePaymentMethodException
import com.igorgoulart.backend.payment.exception.PaymentMethodConflictException
import com.igorgoulart.backend.payment.service.PaymentMethodService
import com.igorgoulart.backend.product.dto.AssignUnitProductRequest
import com.igorgoulart.backend.product.dto.UpdateUnitProductRequest
import com.igorgoulart.backend.product.entity.Product
import com.igorgoulart.backend.product.repository.ProductRepository
import com.igorgoulart.backend.product.service.UnitProductService
import com.igorgoulart.backend.sale.dto.*
import com.igorgoulart.backend.sale.entity.SaleStatus
import com.igorgoulart.backend.sale.exception.*
import com.igorgoulart.backend.sale.service.SaleService
import com.igorgoulart.backend.stock.dto.CreateStockMovementRequest
import com.igorgoulart.backend.stock.entity.StockMovementType
import com.igorgoulart.backend.stock.exception.InsufficientStockException
import com.igorgoulart.backend.stock.service.StockService
import com.igorgoulart.backend.unit.entity.StoreUnit
import com.igorgoulart.backend.unit.repository.UnitRepository
import com.igorgoulart.backend.authorization.repository.RoleRepository
import com.igorgoulart.backend.user.entity.User
import com.igorgoulart.backend.user.repository.UserRepository
import jakarta.validation.ConstraintViolationException
import org.junit.jupiter.api.*
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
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
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@ActiveProfiles("dev")
@SpringBootTest(properties = ["security.refresh-token.cleanup-enabled=false"])
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SaleIntegrationTest {
    companion object {
        private val schema = "sale_test_" + UUID.randomUUID().toString().replace("-", "")

        @JvmStatic
        @DynamicPropertySource
        fun databaseSchema(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.hikari.schema") { schema }
            registry.add("spring.flyway.schemas") { schema }
            registry.add("spring.flyway.default-schema") { schema }
            registry.add("spring.jpa.properties.hibernate.default_schema") { schema }
        }
    }

    @Autowired private lateinit var service: SaleService
    @Autowired private lateinit var methods: PaymentMethodService
    @Autowired private lateinit var products: ProductRepository
    @Autowired private lateinit var unitProducts: UnitProductService
    @Autowired private lateinit var units: UnitRepository
    @Autowired private lateinit var users: UserRepository
    @Autowired private lateinit var roles: RoleRepository
    @Autowired private lateinit var stock: StockService
    @Autowired private lateinit var jdbc: JdbcTemplate
    @Autowired private lateinit var mvc: MockMvc
    @Autowired private lateinit var encoder: JwtEncoder

    private val json = JsonMapper.builder().build()
    private val salesPath get() = "/api/v1/units/${unit.id}/sales"

    private lateinit var unit: StoreUnit
    private lateinit var user: User
    private lateinit var product: Product
    private lateinit var methodId: UUID

    @BeforeEach
    fun setup() {
        unit = units.saveAndFlush(StoreUnit(name = "Sale unit", code = UUID.randomUUID().toString()))
        user = users.saveAndFlush(User(
            name = "Sales admin", email = "${UUID.randomUUID()}@example.com", passwordHash = "unused",
            units = mutableSetOf(unit), roles = mutableSetOf(checkNotNull(roles.findByName("ADMIN")))
        ))
        product = addProduct()
        methodId = methods.create(PaymentMethodRequest("CASH-${UUID.randomUUID()}", "Cash")).id
        stock.createMovement(unit.id, product.id, user.id,
            CreateStockMovementRequest(StockMovementType.ENTRY, BigDecimal("10.000"), "Initial stock"))
    }

    @AfterAll
    fun dropSchema() {
        jdbc.execute("DROP SCHEMA $schema CASCADE")
    }

    private fun addProduct(): Product {
        val created = products.saveAndFlush(Product(name = "Coffee", sku = UUID.randomUUID().toString().uppercase()))
        unitProducts.assign(unit.id, AssignUnitProductRequest(created.id, BigDecimal("10.00")))
        return created
    }

    private fun request(key: String = UUID.randomUUID().toString(), quantity: String = "2.000") =
        CreateSaleRequest(key, listOf(CreateSaleItemRequest(product.id, BigDecimal(quantity))))

    private fun create(request: CreateSaleRequest = request()) = service.create(unit.id, user.id, request)

    private fun complete(saleId: UUID, amount: String = "20.00") = service.complete(
        unit.id, saleId, user.id,
        CompleteSaleRequest(listOf(CreateSalePaymentRequest(methodId, BigDecimal(amount))))
    )

    private fun assertBalance(expected: String, productId: UUID = product.id) {
        assertEquals(0, BigDecimal(expected).compareTo(stock.findByProductId(unit.id, productId).quantity))
    }

    @Test
    fun `pending sale snapshots rounded prices and combines item and sale discounts`() {
        unitProducts.update(unit.id, product.id, UpdateUnitProductRequest(BigDecimal("1.01"), true))
        val pending = create(CreateSaleRequest(UUID.randomUUID().toString(),
            listOf(CreateSaleItemRequest(product.id, BigDecimal("1.500"), BigDecimal("0.02"))),
            discount = BigDecimal("0.10")))

        assertEquals(SaleStatus.PENDING, pending.sale.status)
        assertEquals(BigDecimal("1.52"), pending.sale.subtotal)
        assertEquals(BigDecimal("0.12"), pending.sale.discount)
        assertEquals(BigDecimal("1.40"), pending.sale.total)
        assertEquals(BigDecimal("1.50"), pending.items.single().total)
        assertTrue(pending.payments.isEmpty())
        assertBalance("10")

        product.name = "Renamed"
        products.saveAndFlush(product)
        unitProducts.update(unit.id, product.id, UpdateUnitProductRequest(BigDecimal("99.00"), true))
        val retrieved = service.findById(unit.id, pending.sale.id)
        assertEquals("Coffee", retrieved.items.single().productName)
        assertEquals(BigDecimal("1.01"), retrieved.items.single().unitPrice)
        assertEquals(pending.sale.id, service.findAll(unit.id, 0, 20).items.single().id)
    }

    @Test
    fun `creation retries preserve original price and reject different payloads`() {
        val request = request()
        val original = create(request)
        unitProducts.update(unit.id, product.id, UpdateUnitProductRequest(BigDecimal("99.00"), true))
        val retry = create(request)
        assertEquals(original.sale.id, retry.sale.id)
        assertEquals(original.items, retry.items)
        assertEquals(BigDecimal("20.00"), retry.sale.total)
        assertEquals(1L, service.findAll(unit.id, 0, 20).totalElements)
        assertFailsWith<SaleIdempotencyConflictException> { create(request.copy(discount = BigDecimal("1.00"))) }
        assertFailsWith<SaleIdempotencyConflictException> { create(request.copy(items = listOf(
            CreateSaleItemRequest(product.id, BigDecimal("3.000"))))) }
    }

    @Test
    fun `completion records split payments change and stock exactly once`() {
        val pending = create()
        val otherMethod = methods.create(PaymentMethodRequest("PIX-${UUID.randomUUID()}", "Pix"))
        val paymentRequest = CompleteSaleRequest(listOf(
            CreateSalePaymentRequest(methodId, BigDecimal("5.00"), BigDecimal("10.00")),
            CreateSalePaymentRequest(otherMethod.id, BigDecimal("15.00"))
        ))
        val completed = service.complete(unit.id, pending.sale.id, user.id, paymentRequest)
        assertEquals(SaleStatus.COMPLETED, completed.sale.status)
        assertEquals(2, completed.payments.size)
        assertEquals(BigDecimal("5.00"), completed.payments.single { it.paymentMethodId == methodId }.change)
        assertBalance("8")
        val retry = service.complete(unit.id, pending.sale.id, user.id,
            paymentRequest.copy(payments = paymentRequest.payments.reversed()))
        assertEquals(completed.payments, retry.payments)
        assertEquals(2L, stock.findMovements(unit.id, product.id, 0, 20).totalElements)
        val exit = stock.findMovements(unit.id, product.id, 0, 20).items.first()
        assertEquals(user.id, exit.createdBy)
        assertTrue(exit.reason.contains(pending.sale.id.toString()))
        assertFailsWith<InvalidSalePaymentException> { complete(pending.sale.id) }
    }

    @Test
    fun `invalid payments and inactive methods leave pending sale and stock unchanged`() {
        val pending = create()
        assertFailsWith<InvalidSalePaymentException> { complete(pending.sale.id, "19.99") }
        assertFailsWith<InvalidSalePaymentException> {
            service.complete(unit.id, pending.sale.id, user.id, CompleteSaleRequest(listOf(
                CreateSalePaymentRequest(methodId, BigDecimal("20.00"), BigDecimal("19.00")))))
        }
        val method = methods.findById(methodId)
        methods.update(methodId, PaymentMethodRequest(method.code, method.name, false))
        assertFailsWith<InactivePaymentMethodException> { complete(pending.sale.id) }
        val reloaded = service.findById(unit.id, pending.sale.id)
        assertEquals(SaleStatus.PENDING, reloaded.sale.status)
        assertTrue(reloaded.payments.isEmpty())
        assertBalance("10")
    }

    @Test
    fun `failure on a later item rolls back earlier stock updates and history`() {
        val second = addProduct()
        val sorted = listOf(product, second).sortedBy { it.id }
        val firstId = sorted.first().id
        val lastId = sorted.last().id
        // Ensure the first item can be consumed and the second cannot.
        if (firstId == second.id) {
            stock.createMovement(unit.id, second.id, user.id,
                CreateStockMovementRequest(StockMovementType.ENTRY, BigDecimal("10"), "First item stock"))
            stock.createMovement(unit.id, product.id, user.id,
                CreateStockMovementRequest(StockMovementType.EXIT, BigDecimal("-10"), "Empty last item"))
        }
        val initialHistory = stock.findMovements(unit.id, firstId, 0, 20).totalElements
        val pending = create(CreateSaleRequest(UUID.randomUUID().toString(), sorted.map {
            CreateSaleItemRequest(it.id, BigDecimal("2"))
        }))
        assertFailsWith<InsufficientStockException> { complete(pending.sale.id, "40.00") }
        assertBalance("10", firstId)
        assertBalance("0", lastId)
        assertEquals(initialHistory, stock.findMovements(unit.id, firstId, 0, 20).totalElements)
        assertEquals(SaleStatus.PENDING, service.findById(unit.id, pending.sale.id).sale.status)
        assertTrue(service.findById(unit.id, pending.sale.id).payments.isEmpty())
    }

    @Test
    fun `pending cancellation does not replenish stock and is repeatable`() {
        val pending = create()
        assertFailsWith<InvalidSaleStatusException> {
            service.refund(unit.id, pending.sale.id, user.id, ReverseSaleRequest("Not paid"))
        }
        val canceled = service.cancel(unit.id, pending.sale.id, user.id, ReverseSaleRequest("Customer left"))
        assertEquals(SaleStatus.CANCELED, canceled.sale.status)
        assertEquals(user.id, canceled.sale.canceledBy)
        assertEquals("Customer left", canceled.sale.cancellationReason)
        assertNotNull(canceled.sale.canceledAt)
        service.cancel(unit.id, pending.sale.id, user.id, ReverseSaleRequest("Retry"))
        assertBalance("10")
        assertEquals(1L, stock.findMovements(unit.id, product.id, 0, 20).totalElements)
        assertFailsWith<InvalidSaleStatusException> { complete(pending.sale.id) }
    }

    @Test
    fun `completed cancellation replenishes inactive inventory once and preserves payments`() {
        val completed = complete(create().sale.id)
        product.active = false
        products.saveAndFlush(product)
        unit.active = false
        units.saveAndFlush(unit)
        val canceled = service.cancel(unit.id, completed.sale.id, user.id, ReverseSaleRequest("Operator correction"))
        assertEquals(SaleStatus.CANCELED, canceled.sale.status)
        assertEquals(completed.payments, canceled.payments)
        service.cancel(unit.id, completed.sale.id, user.id, ReverseSaleRequest("Retry"))
        assertBalance("10")
        assertEquals(3L, stock.findMovements(unit.id, product.id, 0, 20).totalElements)
    }

    @Test
    fun `full refund replenishes stock once and rejects other terminal transitions`() {
        val completed = complete(create().sale.id)
        val refunded = service.refund(unit.id, completed.sale.id, user.id, ReverseSaleRequest("Items returned"))
        assertEquals(SaleStatus.REFUNDED, refunded.sale.status)
        assertEquals(completed.payments, refunded.payments)
        service.refund(unit.id, completed.sale.id, user.id, ReverseSaleRequest("Retry"))
        assertBalance("10")
        assertEquals(3L, stock.findMovements(unit.id, product.id, 0, 20).totalElements)
        assertFailsWith<InvalidSaleStatusException> {
            service.cancel(unit.id, completed.sale.id, user.id, ReverseSaleRequest("Wrong transition"))
        }
        assertFailsWith<InvalidSaleStatusException> { complete(completed.sale.id) }
    }

    @Test
    fun `zero total completes without payments and still consumes inventory`() {
        val pending = create(request().copy(discount = BigDecimal("20.00")))
        val completed = service.complete(unit.id, pending.sale.id, user.id, CompleteSaleRequest(emptyList()))
        assertEquals(SaleStatus.COMPLETED, completed.sale.status)
        assertTrue(completed.payments.isEmpty())
        assertBalance("8")
    }

    @Test
    fun `validation rejects invalid quantities discounts duplicate items and blank input`() {
        assertFailsWith<ConstraintViolationException> { create(request().copy(idempotencyKey = " ")) }
        assertFailsWith<ConstraintViolationException> { create(request(quantity = "1.0001")) }
        assertFailsWith<ConstraintViolationException> { create(request(quantity = "-1")) }
        assertFailsWith<InvalidSaleException> { create(request().copy(discount = BigDecimal("20.01"))) }
        assertFailsWith<InvalidSaleException> { create(request().let { it.copy(items = it.items + it.items) }) }
        assertEquals(0L, service.findAll(unit.id, 0, 20).totalElements)
    }

    @Test
    fun `access checks reject unassigned users and scope lookups to the unit`() {
        val outsider = users.saveAndFlush(User(name = "Other", email = "${UUID.randomUUID()}@example.com", passwordHash = "unused"))
        assertFailsWith<SaleAccessDeniedException> { service.create(unit.id, outsider.id, request()) }
        val pending = create()
        assertFailsWith<SaleNotFoundException> { service.findById(UUID.randomUUID(), pending.sale.id) }
        assertFailsWith<SaleAccessDeniedException> {
            service.complete(unit.id, pending.sale.id, outsider.id, CompleteSaleRequest(emptyList()))
        }
        assertBalance("10")
    }

    @Test
    fun `payment method codes normalize and remain unique through updates`() {
        val created = methods.create(PaymentMethodRequest(" test-${UUID.randomUUID()} ", " Test "))
        assertEquals(created.code.uppercase(), created.code)
        assertEquals("Test", created.name)
        assertFailsWith<PaymentMethodConflictException> {
            methods.create(PaymentMethodRequest(created.code.lowercase(), "Duplicate"))
        }
        val other = methods.findById(methodId)
        assertFailsWith<PaymentMethodConflictException> {
            methods.update(other.id, PaymentMethodRequest(created.code.lowercase(), "Duplicate"))
        }
        assertEquals(other.code, methods.findById(methodId).code)
    }

    @Test
    fun `concurrent completions of one sale record a single payment and stock exit`() {
        val pending = create()
        val results = concurrently { complete(pending.sale.id) }
        assertTrue(results.all { it.isSuccess }, results.map { it.exceptionOrNull() }.toString())
        assertBalance("8")
        assertEquals(1, service.findById(unit.id, pending.sale.id).payments.size)
        assertEquals(2L, stock.findMovements(unit.id, product.id, 0, 20).totalElements)
    }

    @Test
    fun `concurrent different sales cannot consume the same available stock`() {
        val pending = listOf(create(request(quantity = "10")), create(request(quantity = "10")))
        val results = concurrently { index -> complete(pending[index].sale.id, "100.00") }
        assertEquals(1, results.count { it.isSuccess })
        val failure = results.single { it.isFailure }.exceptionOrNull()
        assertTrue(failure is InsufficientStockException || failure is OptimisticLockingFailureException, failure.toString())
        assertBalance("0")
        assertEquals(1, pending.count { service.findById(unit.id, it.sale.id).sale.status == SaleStatus.COMPLETED })
        assertEquals(2L, stock.findMovements(unit.id, product.id, 0, 20).totalElements)
    }

    @Test
    fun `HTTP sale flow uses JWT author backend prices and exposes completion and refund`() {
        val created = http(post(salesPath), 201, """{
            "idempotencyKey":"${UUID.randomUUID()}",
            "createdBy":"${UUID.randomUUID()}",
            "items":[{"productId":"${product.id}","quantity":2,"unitPrice":0.01}]
        }""")
        val id = created.path("sale").path("id").asString()
        assertEquals(user.id.toString(), created.path("sale").path("createdBy").asString())
        assertEquals("PENDING", created.path("sale").path("status").asString())
        assertEquals(0, BigDecimal("20.00").compareTo(created.path("sale").path("total").decimalValue()))
        assertEquals(id, http(get("$salesPath/$id"), 200).path("sale").path("id").asString())
        val page = http(get(salesPath), 200)
        assertEquals(1L, page.path("totalElements").asLong())
        assertEquals(id, page.path("items").first().path("id").asString())
        val payment = """{"payments":[{"paymentMethodId":"$methodId","amount":20,"receivedAmount":50}]}"""
        val completed = http(post("$salesPath/$id/complete"), 200, payment)
        assertEquals("COMPLETED", completed.path("sale").path("status").asString())
        assertEquals(0, BigDecimal("30.00").compareTo(completed.path("payments").first().path("change").decimalValue()))
        http(post("$salesPath/$id/complete"), 200, payment)
        assertBalance("8")
        val refunded = http(post("$salesPath/$id/refund"), 200, """{"reason":"Returned items"}""")
        assertEquals("REFUNDED", refunded.path("sale").path("status").asString())
        assertBalance("10")
        assertEquals("INVALID_SALE_STATUS",
            http(post("$salesPath/$id/cancel"), 409, """{"reason":"Already refunded"}""").path("code").asString())
        http(get("/api/v1/units/${UUID.randomUUID()}/sales/$id"), 404)
    }

    @Test
    fun `HTTP cancellation uses JWT subject and preserves pending stock`() {
        val pending = create()
        val canceled = http(post("$salesPath/${pending.sale.id}/cancel"), 200,
            """{"reason":" Customer left ","canceledBy":"${UUID.randomUUID()}"}""")
        assertEquals("CANCELED", canceled.path("sale").path("status").asString())
        assertEquals(user.id.toString(), canceled.path("sale").path("canceledBy").asString())
        assertEquals("Customer left", canceled.path("sale").path("cancellationReason").asString())
        assertBalance("10")
    }

    @Test
    fun `HTTP payment methods expose CRUD pagination deactivation and conflicts`() {
        val code = "HTTP-${UUID.randomUUID()}"
        val created = http(post("/api/v1/payment-methods"), 201, """{"code":" $code ","name":" Cash "}""")
        val id = created.path("id").asString()
        assertEquals(code.uppercase(), created.path("code").asString())
        assertEquals("Cash", created.path("name").asString())
        http(get("/api/v1/payment-methods/$id"), 200)
        assertEquals(1, http(get("/api/v1/payment-methods").param("size", "1"), 200).path("items").size())
        assertEquals("PAYMENT_METHOD_ALREADY_EXISTS",
            http(post("/api/v1/payment-methods"), 409, """{"code":"${code.lowercase()}","name":"Other"}""")
                .path("code").asString())
        val updated = http(put("/api/v1/payment-methods/$id"), 200,
            """{"code":"$code","name":"Updated","active":false}""")
        assertEquals(false, updated.path("active").asBoolean())
        assertEquals("Updated", updated.path("name").asString())
        assertEquals("PAYMENT_METHOD_NOT_FOUND", http(get("/api/v1/payment-methods/${UUID.randomUUID()}"), 404)
            .path("code").asString())
    }

    @Test
    fun `HTTP validates nested inputs route identifiers pagination and business errors`() {
        for (payload in listOf(
            "{}",
            """{"idempotencyKey":" ","items":[]}""",
            """{"idempotencyKey":"key","items":[{"productId":"${product.id}","quantity":1.0001}]}""",
            """{"idempotencyKey":"key","items":[{"productId":"${product.id}","quantity":1,"discount":-1}]}"""
        )) http(post(salesPath), 400, payload)
        val pending = create()
        http(post("$salesPath/${pending.sale.id}/complete"), 400,
            """{"payments":[{"paymentMethodId":"$methodId","amount":1.001}]}""")
        assertEquals("INVALID_SALE_PAYMENT", http(post("$salesPath/${pending.sale.id}/complete"), 409,
            """{"payments":[]}""").path("code").asString())
        assertEquals("PAYMENT_METHOD_NOT_FOUND", http(post("$salesPath/${pending.sale.id}/complete"), 404,
            """{"payments":[{"paymentMethodId":"${UUID.randomUUID()}","amount":20}]}""").path("code").asString())
        http(post("$salesPath/${pending.sale.id}/cancel"), 400, """{"reason":" "}""")
        http(post("$salesPath/${pending.sale.id}/refund"), 400, "{}")
        http(get("$salesPath/not-a-uuid"), 400)
        http(get(salesPath).param("page", "-1"), 400)
        http(get(salesPath).param("size", "101"), 400)
        http(get("/api/v1/payment-methods").param("size", "0"), 400)
        http(get("/api/v1/payment-methods/not-a-uuid"), 400)
        http(post("/api/v1/payment-methods"), 400, """{"code":" ","name":"Cash"}""")
        http(put("/api/v1/payment-methods/$methodId"), 400, """{"code":"CASH","name":" "}""")
        assertBalance("10")
    }

    @Test
    fun `HTTP requires authenticated admins on all payment method and sale endpoints`() {
        val pending = create()
        val path = "$salesPath/${pending.sale.id}"
        val methodPayload = """{"code":"CASH","name":"Cash"}"""
        val salePayload = """{"idempotencyKey":"key","items":[{"productId":"${product.id}","quantity":1}]}"""
        val paymentPayload = """{"payments":[{"paymentMethodId":"$methodId","amount":20}]}"""
        val endpoints = listOf<Pair<() -> MockHttpServletRequestBuilder, String?>>(
            { get("/api/v1/payment-methods") } to null,
            { post("/api/v1/payment-methods") } to methodPayload,
            { get("/api/v1/payment-methods/$methodId") } to null,
            { put("/api/v1/payment-methods/$methodId") } to methodPayload,
            { get(salesPath) } to null,
            { post(salesPath) } to salePayload,
            { get(path) } to null,
            { post("$path/complete") } to paymentPayload,
            { post("$path/cancel") } to """{"reason":"Cancellation"}""",
            { post("$path/refund") } to """{"reason":"Refund"}"""
        )
        for ((builder, body) in endpoints) {
            http(builder(), 401, body, bearer = null)
            http(builder(), 403, body, bearer = token("OPERATOR"))
        }
        http(delete(path), 403)
        http(get("$path/complete"), 403)
        assertEquals(SaleStatus.PENDING, service.findById(unit.id, pending.sale.id).sale.status)
        assertBalance("10")
    }

    @Test
    fun `HTTP rejects previously issued JWT for inactive actor before accessing sale`() {
        val pending = create()
        val oldToken = token()
        user.active = false
        users.saveAndFlush(user)
        http(post("$salesPath/${pending.sale.id}/cancel"), 401,
            """{"reason":"Inactive user"}""", bearer = oldToken)
        http(get(salesPath), 401, bearer = oldToken)
        assertEquals(SaleStatus.PENDING, service.findById(unit.id, pending.sale.id).sale.status)
        assertBalance("10")
    }

    @Test
    fun `HTTP denies previously issued administrative JWT after persisted role change`() {
        val pending = create()
        val oldToken = token()
        http(get("$salesPath/${pending.sale.id}"), 200, bearer = oldToken)
        val storedUser = checkNotNull(users.findWithRolesById(user.id))
        storedUser.roles.clear()
        storedUser.roles.add(checkNotNull(roles.findByName("OPERATOR")))
        users.saveAndFlush(storedUser)
        http(get("$salesPath/${pending.sale.id}"), 403, bearer = oldToken)
        http(post("$salesPath/${pending.sale.id}/cancel"), 403,
            """{"reason":"Revoked admin"}""", bearer = oldToken)
        assertEquals(SaleStatus.PENDING, service.findById(unit.id, pending.sale.id).sale.status)
        assertBalance("10")
    }

    private fun token(role: String = "ADMIN"): String {
        val now = Instant.now()
        return encoder.encode(JwtEncoderParameters.from(
            JwsHeader.with(MacAlgorithm.HS256).build(),
            JwtClaimsSet.builder().issuer("backend").audience(listOf("backend-api"))
                .subject(user.id.toString()).issuedAt(now).expiresAt(now.plusSeconds(300))
                .claim("authorities", listOf("ROLE_$role")).build()
        )).tokenValue
    }

    private fun http(builder: MockHttpServletRequestBuilder, expected: Int, payload: String? = null,
                     bearer: String? = token()): JsonNode {
        if (bearer != null) builder.header(HttpHeaders.AUTHORIZATION, "Bearer $bearer")
        if (payload != null) builder.contentType(MediaType.APPLICATION_JSON).content(payload)
        val response = mvc.perform(builder).andReturn().response
        assertEquals(expected, response.status, response.contentAsString)
        if (expected in setOf(400, 404, 409) || expected == 403 && response.contentAsString.isNotBlank()) {
            assertTrue(response.contentType?.startsWith("application/problem+json") == true)
        }
        return if (response.contentAsString.isBlank()) json.createObjectNode() else json.readTree(response.contentAsString)
    }

    private fun concurrently(action: (Int) -> SaleResponse): List<Result<SaleResponse>> {
        val executor = Executors.newFixedThreadPool(2)
        val ready = CountDownLatch(2)
        val start = CountDownLatch(1)
        try {
            val futures = (0..1).map { index -> executor.submit(Callable {
                ready.countDown()
                check(start.await(10, TimeUnit.SECONDS))
                runCatching { action(index) }
            }) }
            assertTrue(ready.await(10, TimeUnit.SECONDS))
            start.countDown()
            return futures.map { it.get(20, TimeUnit.SECONDS) }
        } finally {
            start.countDown()
            executor.shutdownNow()
        }
    }
}
