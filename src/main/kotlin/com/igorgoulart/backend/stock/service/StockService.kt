package com.igorgoulart.backend.stock.service

import com.igorgoulart.backend.assistant.dto.LowStockItem
import com.igorgoulart.backend.shared.dto.toPageResponse
import com.igorgoulart.backend.stock.dto.*
import com.igorgoulart.backend.stock.entity.StockMovement
import com.igorgoulart.backend.stock.entity.StockMovementType
import com.igorgoulart.backend.stock.exception.*
import com.igorgoulart.backend.stock.repository.StockMovementRepository
import com.igorgoulart.backend.stock.repository.StockRepository
import com.igorgoulart.backend.user.exception.UserNotFoundException
import com.igorgoulart.backend.user.repository.UserRepository
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.util.UUID

@Service
class StockService(
    private val stocks: StockRepository,
    private val movements: StockMovementRepository,
    private val users: UserRepository
) {
    @Transactional(readOnly = true)
    fun findByProductId(unitId: UUID, productId: UUID): StockResponse = getStock(unitId, productId).toResponse()

    @Transactional(readOnly = true)
    fun findMovements(unitId: UUID, productId: UUID, page: Int, size: Int) = movements.findAllByStockId(
        getStock(unitId, productId).id,
        PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id"))
    ).map { it.toResponse() }.toPageResponse()

    @Transactional
    fun createMovement(
        unitId: UUID,
        productId: UUID,
        userId: UUID,
        request: CreateStockMovementRequest
    ): StockMovementResponse {
        val sign = request.quantity.signum()
        if (sign == 0 || request.type == StockMovementType.ENTRY && sign < 0 ||
            request.type == StockMovementType.EXIT && sign > 0) {
            throw InvalidStockMovementException()
        }
        val stock = getStock(unitId, productId)
        val assignment = stock.unitProduct
        if (!assignment.active || !assignment.product.active || !assignment.unit.active) {
            throw InactiveInventoryException()
        }
        val user = users.findById(userId).orElseThrow { UserNotFoundException(userId) }
        val quantity = request.quantity.setScale(3)
        val balance = stock.quantity + quantity
        if (balance.signum() < 0) throw InsufficientStockException()
        if (balance > BigDecimal("99999999999.999")) throw StockCapacityExceededException()

        stock.quantity = balance
        // Flush the versioned balance first; any later failure also rolls back this update.
        stocks.flush()
        return movements.saveAndFlush(
            StockMovement(stock = stock, type = request.type, quantity = quantity,
                reason = request.reason.trim(), createdBy = user)
        ).toResponse()
    }

    @Transactional(readOnly = true)
    fun findLowStock(
        unitId: UUID,
        threshold: BigDecimal
    ): List<LowStockItem> {
        return stocks.findLowStock(unitId, threshold)
    }

    @Transactional(readOnly = true)
    fun findProductIdByName(
        unitId: UUID,
        productName: String
    ): UUID {
        val results = stocks
            .findAllByUnitProductUnitIdAndUnitProductProductNameIgnoreCase(
                unitId,
                productName.trim()
            )

        require(results.size == 1) {
            "Product not found or product name is ambiguous."
        }

        return results.single().unitProduct.product.id
    }

    private fun getStock(unitId: UUID, productId: UUID) =
        stocks.findByUnitProductUnitIdAndUnitProductProductId(unitId, productId) ?: throw StockNotFoundException()
}
