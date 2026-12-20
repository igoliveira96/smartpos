package com.igorgoulart.backend.sale.service

import com.igorgoulart.backend.payment.exception.InactivePaymentMethodException
import com.igorgoulart.backend.payment.exception.PaymentMethodNotFoundException
import com.igorgoulart.backend.payment.repository.PaymentMethodRepository
import com.igorgoulart.backend.product.exception.UnitProductNotFoundException
import com.igorgoulart.backend.product.repository.UnitProductRepository
import com.igorgoulart.backend.sale.dto.*
import com.igorgoulart.backend.sale.entity.Sale
import com.igorgoulart.backend.sale.entity.SaleItem
import com.igorgoulart.backend.sale.entity.SalePayment
import com.igorgoulart.backend.sale.entity.SaleStatus
import com.igorgoulart.backend.sale.exception.*
import com.igorgoulart.backend.sale.repository.SaleItemRepository
import com.igorgoulart.backend.sale.repository.SalePaymentRepository
import com.igorgoulart.backend.sale.repository.SaleRepository
import com.igorgoulart.backend.shared.dto.toPageResponse
import com.igorgoulart.backend.stock.entity.StockMovement
import com.igorgoulart.backend.stock.entity.StockMovementType
import com.igorgoulart.backend.stock.exception.*
import com.igorgoulart.backend.stock.repository.StockMovementRepository
import com.igorgoulart.backend.stock.repository.StockRepository
import com.igorgoulart.backend.unit.exception.UnitInactiveException
import com.igorgoulart.backend.unit.exception.UnitNotFoundException
import com.igorgoulart.backend.unit.repository.UnitRepository
import com.igorgoulart.backend.user.entity.User
import com.igorgoulart.backend.user.exception.UserNotFoundException
import com.igorgoulart.backend.user.repository.UserRepository
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.hibernate.exception.ConstraintViolationException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.validation.annotation.Validated
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.util.UUID

@Service
@Validated
class SaleService(
    private val sales: SaleRepository,
    private val items: SaleItemRepository,
    private val payments: SalePaymentRepository,
    private val methods: PaymentMethodRepository,
    private val unitProducts: UnitProductRepository,
    private val units: UnitRepository,
    private val users: UserRepository,
    private val stocks: StockRepository,
    private val movements: StockMovementRepository
) {
    @Transactional
    fun create(unitId: UUID, userId: UUID, @Valid request: CreateSaleRequest): SaleResponse {
        val user = getActor(unitId, userId)
        if (request.items.isEmpty() || request.items.map { it.productId }.distinct().size != request.items.size) {
            throw InvalidSaleException("A sale requires items with distinct product identifiers")
        }
        val key = request.idempotencyKey.trim()
        val existing = sales.findByUnitIdAndIdempotencyKey(unitId, key)
        if (existing != null) {
            verifySameCreation(existing, userId, request)
            return response(existing)
        }
        val unit = units.findById(unitId).orElseThrow { UnitNotFoundException(setOf(unitId)) }
        if (!unit.active) throw UnitInactiveException(setOf(unitId))
        val lines = request.items.map { line ->
            val assignment = unitProducts.findByUnitIdAndProductId(unitId, line.productId)
                ?: throw UnitProductNotFoundException()
            if (!assignment.active || !assignment.product.active) throw InactiveInventoryException()
            val quantity = line.quantity.setScale(3)
            val gross = money(quantity.multiply(assignment.price).setScale(2, RoundingMode.HALF_UP))
            val discount = money(line.discount)
            if (quantity.signum() <= 0 || discount > gross) throw InvalidSaleException("Invalid item quantity or discount")
            Triple(assignment, quantity, gross - discount)
        }
        val subtotal = money(lines.sumOf { (assignment, quantity, _) ->
            quantity.multiply(assignment.price).setScale(2, RoundingMode.HALF_UP)
        })
        val discount = money(request.discount + request.items.sumOf { money(it.discount) })
        if (discount > subtotal) throw InvalidSaleException("Discounts exceed the sale subtotal")
        val sale = saveNew(Sale(
            unit = unit, createdBy = user, idempotencyKey = key, status = SaleStatus.PENDING,
            subtotal = subtotal, discount = discount, total = subtotal - discount
        ))
        val savedItems = items.saveAllAndFlush(lines.mapIndexed { index, (assignment, quantity, total) ->
            SaleItem(
                sale = sale, unitProduct = assignment, productName = assignment.product.name,
                productSku = assignment.product.sku, quantity = quantity, unitPrice = assignment.price,
                discount = request.items[index].discount.setScale(2), total = total
            )
        })
        return SaleResponse(sale.toSummaryResponse(), savedItems.map { it.toResponse() }, emptyList())
    }

    @Transactional(readOnly = true)
    fun findAll(unitId: UUID, @Min(0) page: Int, @Min(1) @Max(100) size: Int) = run {
        if (!units.existsById(unitId)) throw UnitNotFoundException(setOf(unitId))
        sales.findAllByUnitId(unitId, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id")))
            .map { it.toSummaryResponse() }.toPageResponse()
    }

    @Transactional(readOnly = true)
    fun findById(unitId: UUID, saleId: UUID): SaleResponse = response(
        sales.findByIdAndUnitId(saleId, unitId) ?: throw SaleNotFoundException()
    )

    @Transactional
    fun complete(unitId: UUID, saleId: UUID, userId: UUID, @Valid request: CompleteSaleRequest): SaleResponse {
        val user = getActor(unitId, userId)
        val sale = getLockedSale(unitId, saleId)
        if (sale.status == SaleStatus.COMPLETED) {
            val recorded = payments.findAllBySaleIdOrderById(sale.id).map {
                paymentKey(it.paymentMethod.id, it.amount, it.receivedAmount)
            }.sorted()
            val requested = request.payments.map { paymentKey(it.paymentMethodId, it.amount, it.receivedAmount) }.sorted()
            if (recorded != requested) throw InvalidSalePaymentException("Completed sale has different payments")
            return response(sale)
        }
        if (sale.status != SaleStatus.PENDING) throw InvalidSaleStatusException(sale.status, SaleStatus.COMPLETED)
        if (!sale.unit.active) throw UnitInactiveException(setOf(unitId))
        val salePayments = request.payments.map { payment ->
            val method = methods.findById(payment.paymentMethodId).orElseThrow { PaymentMethodNotFoundException() }
            if (!method.active) throw InactivePaymentMethodException()
            val amount = money(payment.amount)
            val received = payment.receivedAmount?.let { money(it) }
            if (amount.signum() <= 0 || received != null && received < amount) {
                throw InvalidSalePaymentException("Payment must be positive and any amount tendered must cover it")
            }
            SalePayment(sale = sale, paymentMethod = method, amount = amount, receivedAmount = received)
        }
        if (salePayments.sumOf { it.amount }.compareTo(sale.total) != 0) {
            throw InvalidSalePaymentException("Applied payments must equal the sale total")
        }
        changeStock(sale, user, returning = false, reason = "Sale ${sale.id} completed")
        payments.saveAllAndFlush(salePayments)
        sale.status = SaleStatus.COMPLETED
        sales.saveAndFlush(sale)
        return response(sale)
    }

    @Transactional
    fun cancel(unitId: UUID, saleId: UUID, userId: UUID, @Valid request: ReverseSaleRequest): SaleResponse {
        val user = getActor(unitId, userId)
        val sale = getLockedSale(unitId, saleId)
        if (sale.status == SaleStatus.CANCELED) return response(sale)
        if (sale.status !in setOf(SaleStatus.PENDING, SaleStatus.COMPLETED)) {
            throw InvalidSaleStatusException(sale.status, SaleStatus.CANCELED)
        }
        if (sale.status == SaleStatus.COMPLETED) {
            changeStock(sale, user, returning = true, reason = "Sale ${sale.id} canceled: ${request.reason.trim()}")
        }
        sale.status = SaleStatus.CANCELED
        sale.canceledBy = user
        sale.canceledAt = Instant.now()
        sale.cancellationReason = request.reason.trim()
        sales.saveAndFlush(sale)
        return response(sale)
    }

    @Transactional
    fun refund(unitId: UUID, saleId: UUID, userId: UUID, @Valid request: ReverseSaleRequest): SaleResponse {
        val user = getActor(unitId, userId)
        val sale = getLockedSale(unitId, saleId)
        if (sale.status == SaleStatus.REFUNDED) return response(sale)
        if (sale.status != SaleStatus.COMPLETED) throw InvalidSaleStatusException(sale.status, SaleStatus.REFUNDED)
        // This records a full manual refund with all items returned; it does not call a payment provider.
        changeStock(sale, user, returning = true, reason = "Sale ${sale.id} refunded: ${request.reason.trim()}")
        sale.status = SaleStatus.REFUNDED
        sales.saveAndFlush(sale)
        return response(sale)
    }

    private fun changeStock(sale: Sale, user: User, returning: Boolean, reason: String) {
        val saleItems = items.findAllBySaleIdOrderById(sale.id).sortedBy { it.unitProduct.product.id }
        if (saleItems.isEmpty()) throw InvalidSaleException("Sale has no items")
        for (item in saleItems) {
            val stock = stocks.findByUnitProductUnitIdAndUnitProductProductId(sale.unit.id, item.unitProduct.product.id)
                ?: throw StockNotFoundException()
            if (!returning && (!stock.unitProduct.active || !stock.unitProduct.product.active)) {
                throw InactiveInventoryException()
            }
            val quantity = if (returning) item.quantity else item.quantity.negate()
            val balance = stock.quantity + quantity
            if (balance.signum() < 0) throw InsufficientStockException()
            if (balance > BigDecimal("99999999999.999")) throw StockCapacityExceededException()
            stock.quantity = balance
            stocks.flush()
            movements.saveAndFlush(StockMovement(
                stock = stock, type = if (returning) StockMovementType.ENTRY else StockMovementType.EXIT,
                quantity = quantity, reason = reason, createdBy = user
            ))
        }
    }

    private fun getActor(unitId: UUID, userId: UUID): User {
        val user = users.findWithUnitsById(userId) ?: throw UserNotFoundException(userId)
        if (!user.active || user.units.none { it.id == unitId } && user.roles.none { it.name == "ADMIN" }) {
            throw SaleAccessDeniedException()
        }
        return user
    }

    private fun getLockedSale(unitId: UUID, saleId: UUID) =
        sales.findForUpdate(unitId, saleId) ?: throw SaleNotFoundException()

    private fun response(sale: Sale) = SaleResponse(
        sale.toSummaryResponse(), items.findAllBySaleIdOrderById(sale.id).map { it.toResponse() },
        payments.findAllBySaleIdOrderById(sale.id).map { it.toResponse() }
    )

    private fun verifySameCreation(sale: Sale, userId: UUID, request: CreateSaleRequest) {
        val savedItems = items.findAllBySaleIdOrderById(sale.id)
        val sameItems = savedItems.size == request.items.size && request.items.all { requested ->
            savedItems.any {
                it.unitProduct.product.id == requested.productId && it.quantity.compareTo(requested.quantity) == 0 &&
                    it.discount.compareTo(requested.discount) == 0
            }
        }
        if (!sameItems || sale.createdBy.id != userId ||
            sale.discount.compareTo(request.discount + savedItems.sumOf { it.discount }) != 0) {
            throw SaleIdempotencyConflictException()
        }
    }

    private fun saveNew(sale: Sale): Sale = try {
        sales.saveAndFlush(sale)
    } catch (exception: DataIntegrityViolationException) {
        val duplicated = generateSequence<Throwable>(exception) { it.cause }
            .filterIsInstance<ConstraintViolationException>()
            .any { it.constraintName == "uk_sales_unit_idempotency_key" }
        if (duplicated) throw SaleIdempotencyConflictException()
        throw exception
    }

    private fun money(value: BigDecimal): BigDecimal {
        val normalized = try {
            value.setScale(2)
        } catch (_: ArithmeticException) {
            throw InvalidSaleException("Monetary amounts must have at most two decimal places")
        }
        if (normalized.signum() < 0 || normalized > BigDecimal("999999999999.99")) {
            throw InvalidSaleException("Monetary amount is outside the supported range")
        }
        return normalized
    }

    private fun paymentKey(methodId: UUID, amount: BigDecimal, received: BigDecimal?) =
        "$methodId:${amount.stripTrailingZeros().toPlainString()}:${received?.stripTrailingZeros()?.toPlainString()}"
}
