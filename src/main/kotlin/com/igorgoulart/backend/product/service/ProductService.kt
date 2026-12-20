package com.igorgoulart.backend.product.service

import com.igorgoulart.backend.product.dto.*
import com.igorgoulart.backend.product.entity.Product
import com.igorgoulart.backend.product.exception.ProductConflictException
import com.igorgoulart.backend.product.exception.ProductNotFoundException
import com.igorgoulart.backend.product.repository.ProductRepository
import com.igorgoulart.backend.shared.dto.toPageResponse
import org.hibernate.exception.ConstraintViolationException
import org.springframework.cache.annotation.CacheEvict
import org.springframework.cache.annotation.Cacheable
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.Locale
import java.util.UUID

@Service
class ProductService(private val products: ProductRepository) {

    @Transactional
    fun create(request: ProductRequest): ProductResponse {
        val product = Product(name = request.name.trim(), sku = request.sku.trim().uppercase(Locale.ROOT))
        applyRequest(product, request)
        return save(product).toResponse()
    }

    @Transactional(readOnly = true)
    fun findAll(page: Int, size: Int) = products.findAll(
        PageRequest.of(page, size, Sort.by("name", "id"))
    ).map { it.toResponse() }.toPageResponse()

    @Cacheable(cacheNames = ["productsById"], key = "#productId")
    @Transactional(readOnly = true)
    fun findById(productId: UUID): ProductResponse = getProduct(productId).toResponse()

    @CacheEvict(cacheNames = ["productsById"], key = "#productId")
    @Transactional
    fun update(productId: UUID, request: ProductRequest): ProductResponse {
        val product = getProduct(productId)
        applyRequest(product, request)
        return save(product).toResponse()
    }

    private fun getProduct(id: UUID) = products.findById(id).orElseThrow { ProductNotFoundException() }

    private fun applyRequest(product: Product, request: ProductRequest) {
        val sku = request.sku.trim().uppercase(Locale.ROOT)
        val barcode = request.barcode?.trim()
        if (products.existsBySkuIgnoreCaseAndIdNot(sku, product.id)) throw ProductConflictException("SKU")
        if (barcode != null && products.existsByBarcodeAndIdNot(barcode, product.id)) {
            throw ProductConflictException("barcode")
        }
        product.name = request.name.trim()
        product.sku = sku
        product.barcode = barcode
        product.description = request.description?.trim()
        product.active = request.active
    }

    private fun save(product: Product): Product = try {
        products.saveAndFlush(product)
    } catch (exception: DataIntegrityViolationException) {
        val constraint = generateSequence<Throwable>(exception) { it.cause }
            .filterIsInstance<ConstraintViolationException>().firstOrNull()?.constraintName
        when (constraint) {
            "uk_products_sku" -> throw ProductConflictException("SKU")
            "uk_products_barcode" -> throw ProductConflictException("barcode")
            else -> throw exception
        }
    }
}
