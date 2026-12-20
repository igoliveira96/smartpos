package com.igorgoulart.backend.product.repository

import com.igorgoulart.backend.product.entity.Product
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ProductRepository : JpaRepository<Product, UUID> {
    fun existsBySkuIgnoreCaseAndIdNot(sku: String, id: UUID): Boolean
    fun existsByBarcodeAndIdNot(barcode: String, id: UUID): Boolean
}
