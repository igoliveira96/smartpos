package com.igorgoulart.backend.product.controller

import com.igorgoulart.backend.product.dto.*
import com.igorgoulart.backend.product.service.ProductService
import com.igorgoulart.backend.authorization.annotation.AdminOnly
import com.igorgoulart.backend.shared.dto.PageResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.Max
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@Tag(name = "Products", description = "Shared product catalog management. Requires the ADMIN role.")
@RequestMapping(value = ["/api/v1/products"], produces = ["application/json"])
@AdminOnly
class ProductController(private val products: ProductService) {

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
        operationId = "createProduct",
        summary = "Create a product",
        description = "Creates a shared product with unique SKU and optional unique barcode. SKU is trimmed and uppercased. Requires the ADMIN role."
    )
    @ApiResponses(value = [
            ApiResponse(responseCode = "201", description = "Operation completed successfully.",
                useReturnTypeSchema = true, content = [Content(mediaType = "application/json")]),
            ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidInventoryRequest"),
            ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
            ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden"),
            ApiResponse(responseCode = "409", ref = "#/components/responses/InventoryConflict")
    ])
    fun create(@Valid @RequestBody request: ProductRequest): ProductResponse = products.create(request)

    @GetMapping
    @Operation(
        operationId = "listProducts",
        summary = "List products",
        description = "Returns a page of products, including inactive records, ordered by name and identifier. Requires the ADMIN role."
    )
    @ApiResponses(value = [
            ApiResponse(responseCode = "200", description = "Operation completed successfully.",
                useReturnTypeSchema = true, content = [Content(mediaType = "application/json")]),
            ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidInventoryRequest"),
            ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
            ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    ])
    fun findAll(
        @Parameter(description = "Zero-based page number.", example = "0")
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @Parameter(description = "Page size, between 1 and 100.", example = "20")
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) size: Int
    ): PageResponse<ProductResponse> = products.findAll(page, size)

    @GetMapping("/{productId}")
    @Operation(
        operationId = "getProduct",
        summary = "Get a product",
        description = "Returns shared product details. Requires the ADMIN role."
    )
    @ApiResponses(value = [
            ApiResponse(responseCode = "200", description = "Operation completed successfully.",
                useReturnTypeSchema = true, content = [Content(mediaType = "application/json")]),
            ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidInventoryRequest"),
            ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
            ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden"),
            ApiResponse(responseCode = "404", ref = "#/components/responses/InventoryNotFound")
    ])
    fun findById(
        @Parameter(description = "Shared product identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable productId: UUID
    ): ProductResponse = products.findById(productId)

    @PutMapping("/{productId}")
    @Operation(
        operationId = "updateProduct",
        summary = "Update a product",
        description = "Replaces product data, including active status. Omitting optional fields clears them. Stock balances are preserved. Requires the ADMIN role."
    )
    @ApiResponses(value = [
            ApiResponse(responseCode = "200", description = "Operation completed successfully.",
                useReturnTypeSchema = true, content = [Content(mediaType = "application/json")]),
            ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidInventoryRequest"),
            ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
            ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden"),
            ApiResponse(responseCode = "404", ref = "#/components/responses/InventoryNotFound"),
            ApiResponse(responseCode = "409", ref = "#/components/responses/InventoryConflict")
    ])
    fun update(
        @Parameter(description = "Shared product identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable productId: UUID,
        @Valid @RequestBody request: ProductRequest
    ): ProductResponse = products.update(productId, request)
}
