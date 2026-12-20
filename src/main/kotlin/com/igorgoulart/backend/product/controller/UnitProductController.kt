package com.igorgoulart.backend.product.controller

import com.igorgoulart.backend.product.dto.*
import com.igorgoulart.backend.product.service.UnitProductService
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
@Tag(name = "Unit Products", description = "Product assignments and prices per store unit. Requires the ADMIN role.")
@RequestMapping(value = ["/api/v1/units/{unitId}/products"], produces = ["application/json"])
@AdminOnly
class UnitProductController(private val unitProducts: UnitProductService) {

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
        operationId = "assignUnitProduct",
        summary = "Assign a product to a unit",
        description = "Assigns an active product to an active unit with a unit-specific price and creates its stock at zero in the same transaction. Requires the ADMIN role."
    )
    @ApiResponses(value = [
            ApiResponse(responseCode = "201", description = "Operation completed successfully.",
                useReturnTypeSchema = true, content = [Content(mediaType = "application/json")]),
            ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidInventoryRequest"),
            ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
            ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden"),
            ApiResponse(responseCode = "404", ref = "#/components/responses/InventoryNotFound"),
            ApiResponse(responseCode = "409", ref = "#/components/responses/InventoryConflict")
    ])
    fun assign(
        @Parameter(description = "Store unit identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable unitId: UUID,
        @Valid @RequestBody request: AssignUnitProductRequest
    ): UnitProductResponse = unitProducts.assign(unitId, request)

    @GetMapping
    @Operation(
        operationId = "listUnitProducts",
        summary = "List unit products",
        description = "Returns a page of assigned products, including inactive records, ordered by product name and assignment identifier. Requires the ADMIN role."
    )
    @ApiResponses(value = [
            ApiResponse(responseCode = "200", description = "Operation completed successfully.",
                useReturnTypeSchema = true, content = [Content(mediaType = "application/json")]),
            ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidInventoryRequest"),
            ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
            ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    ])
    fun findAll(
        @Parameter(description = "Store unit identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable unitId: UUID,
        @Parameter(description = "Zero-based page number.", example = "0")
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @Parameter(description = "Page size, between 1 and 100.", example = "20")
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) size: Int
    ): PageResponse<UnitProductResponse> = unitProducts.findAll(unitId, page, size)

    @GetMapping("/{productId}")
    @Operation(
        operationId = "getUnitProduct",
        summary = "Get a unit product",
        description = "Returns the assignment for the shared product identifier in this unit. Requires the ADMIN role."
    )
    @ApiResponses(value = [
            ApiResponse(responseCode = "200", description = "Operation completed successfully.",
                useReturnTypeSchema = true, content = [Content(mediaType = "application/json")]),
            ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidInventoryRequest"),
            ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
            ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden"),
            ApiResponse(responseCode = "404", ref = "#/components/responses/InventoryNotFound")
    ])
    fun findByProductId(
        @Parameter(description = "Store unit identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable unitId: UUID,
        @Parameter(description = "Shared product identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable productId: UUID
    ): UnitProductResponse = unitProducts.findByProductId(unitId, productId)

    @PutMapping("/{productId}")
    @Operation(
        operationId = "updateUnitProduct",
        summary = "Update a unit product",
        description = "Replaces price and active status without changing stock. Reactivation requires an active unit and shared product. Requires the ADMIN role."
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
        @Parameter(description = "Store unit identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable unitId: UUID,
        @Parameter(description = "Shared product identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable productId: UUID,
        @Valid @RequestBody request: UpdateUnitProductRequest
    ): UnitProductResponse = unitProducts.update(unitId, productId, request)
}
