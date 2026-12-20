package com.igorgoulart.backend.product.service

import com.igorgoulart.backend.product.dto.*
import com.igorgoulart.backend.product.entity.UnitProduct
import com.igorgoulart.backend.product.exception.*
import com.igorgoulart.backend.product.repository.ProductRepository
import com.igorgoulart.backend.product.repository.UnitProductRepository
import com.igorgoulart.backend.shared.dto.PageResponse
import com.igorgoulart.backend.shared.dto.toPageResponse
import com.igorgoulart.backend.stock.entity.Stock
import com.igorgoulart.backend.stock.exception.InactiveInventoryException
import com.igorgoulart.backend.stock.repository.StockRepository
import com.igorgoulart.backend.unit.exception.UnitInactiveException
import com.igorgoulart.backend.unit.exception.UnitNotFoundException
import com.igorgoulart.backend.unit.repository.UnitRepository
import org.hibernate.exception.ConstraintViolationException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class UnitProductService(
    private val unitProducts: UnitProductRepository,
    private val products: ProductRepository,
    private val units: UnitRepository,
    private val stocks: StockRepository
) {
    @Transactional
    fun assign(unitId: UUID, request: AssignUnitProductRequest): UnitProductResponse {
        val unit = units.findById(unitId).orElseThrow { UnitNotFoundException(setOf(unitId)) }
        if (!unit.active) throw UnitInactiveException(setOf(unitId))
        val product = products.findById(request.productId).orElseThrow { ProductNotFoundException() }
        if (!product.active) throw InactiveInventoryException()
        if (unitProducts.findByUnitIdAndProductId(unitId, product.id) != null) {
            throw UnitProductConflictException()
        }
        val assignment = try {
            unitProducts.saveAndFlush(UnitProduct(unit = unit, product = product, price = request.price.setScale(2)))
        } catch (exception: DataIntegrityViolationException) {
            val duplicated = generateSequence<Throwable>(exception) { it.cause }
                .filterIsInstance<ConstraintViolationException>()
                .any { it.constraintName == "uk_unit_products_unit_product" }
            if (duplicated) throw UnitProductConflictException()
            throw exception
        }
        stocks.saveAndFlush(Stock(unitProduct = assignment))
        return assignment.toResponse()
    }

    @Transactional(readOnly = true)
    fun findAll(unitId: UUID, page: Int, size: Int): PageResponse<UnitProductResponse> {
        if (!units.existsById(unitId)) throw UnitNotFoundException(setOf(unitId))
        return unitProducts.findAllByUnitId(unitId, PageRequest.of(page, size, Sort.by("product.name", "id")))
            .map { it.toResponse() }.toPageResponse()
    }

    @Transactional(readOnly = true)
    fun findByProductId(unitId: UUID, productId: UUID): UnitProductResponse = getAssignment(unitId, productId).toResponse()

    @Transactional
    fun update(unitId: UUID, productId: UUID, request: UpdateUnitProductRequest): UnitProductResponse {
        val assignment = getAssignment(unitId, productId)
        if (request.active && (!assignment.unit.active || !assignment.product.active)) {
            throw InactiveInventoryException()
        }
        assignment.price = request.price.setScale(2)
        assignment.active = request.active
        return unitProducts.saveAndFlush(assignment).toResponse()
    }

    private fun getAssignment(unitId: UUID, productId: UUID) =
        unitProducts.findByUnitIdAndProductId(unitId, productId) ?: throw UnitProductNotFoundException()
}
