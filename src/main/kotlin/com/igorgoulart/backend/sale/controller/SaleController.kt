package com.igorgoulart.backend.sale.controller

import com.igorgoulart.backend.authorization.annotation.AdminOnly
import com.igorgoulart.backend.sale.dto.*
import com.igorgoulart.backend.sale.service.SaleService
import com.igorgoulart.backend.shared.dto.PageResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@Tag(name = "Sales", description = "Sales, item snapshots and manually confirmed payments. Requires the ADMIN role.")
@RequestMapping(value = ["/api/v1/units/{unitId}/sales"], produces = ["application/json"])
@AdminOnly
class SaleController(private val sales: SaleService) {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
        operationId = "createSale",
        summary = "Create a pending sale",
        description = "Snapshots unit prices and product details and calculates totals in the backend. Does not reserve or consume stock. Reusing the unit-scoped idempotency key with identical items, discounts and author returns the existing sale; different data returns 409. The author comes from the JWT subject. Requires the ADMIN role and an active user."
    )
    @ApiResponses(value = [
        ApiResponse(responseCode = "201", description = "Pending sale created or an identical previous sale returned.",
            useReturnTypeSchema = true, content = [Content(mediaType = "application/json")]),
        ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidSaleRequest"),
        ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
        ApiResponse(responseCode = "403", ref = "#/components/responses/SaleForbidden"),
        ApiResponse(responseCode = "404", ref = "#/components/responses/SaleResourceNotFound"),
        ApiResponse(responseCode = "409", ref = "#/components/responses/SaleConflict")
    ])
    fun create(
        @Parameter(description = "Store unit identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable unitId: UUID,
        @Parameter(hidden = true) @AuthenticationPrincipal jwt: Jwt,
        @Valid @RequestBody request: CreateSaleRequest
    ): SaleResponse = sales.create(unitId, UUID.fromString(jwt.subject), request)

    @GetMapping
    @Operation(
        operationId = "listSales",
        summary = "List sales",
        description = "Returns a page of sale headers in this unit, including all statuses, ordered by creation timestamp and identifier, newest first. Requires the ADMIN role."
    )
    @ApiResponses(value = [
        ApiResponse(responseCode = "200", description = "Sale header page.",
            useReturnTypeSchema = true, content = [Content(mediaType = "application/json")]),
        ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidSaleRequest"),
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
    ): PageResponse<SaleSummaryResponse> = sales.findAll(unitId, page, size)

    @GetMapping("/{saleId}")
    @Operation(
        operationId = "getSale",
        summary = "Get a sale",
        description = "Returns the sale header, immutable items and original payments. A sale in another unit is treated as not found. Requires the ADMIN role."
    )
    @ApiResponses(value = [
        ApiResponse(responseCode = "200", description = "Sale details.",
            useReturnTypeSchema = true, content = [Content(mediaType = "application/json")]),
        ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidSaleRequest"),
        ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
        ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden"),
        ApiResponse(responseCode = "404", ref = "#/components/responses/SaleResourceNotFound")
    ])
    fun findById(
        @Parameter(description = "Store unit identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable unitId: UUID,
        @Parameter(description = "Sale identifier in this unit.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable saleId: UUID
    ): SaleResponse = sales.findById(unitId, saleId)

    @PostMapping("/{saleId}/complete")
    @Operation(
        operationId = "completeSale",
        summary = "Complete a sale",
        description = "Changes PENDING to COMPLETED, recording manually confirmed payments and consuming stock in one transaction. Applied payments must equal the total; a zero total permits an empty payment list. Amount tendered may exceed the applied amount to calculate change. Inventory and payment methods must be active. Identical completion retries return the sale without duplicate payments or stock exits. Uses the JWT subject as inventory author. Does not charge payment providers. Requires the ADMIN role and an active user."
    )
    @ApiResponses(value = [
        ApiResponse(responseCode = "200", description = "Completed sale, including items and payments.",
            useReturnTypeSchema = true, content = [Content(mediaType = "application/json")]),
        ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidSaleRequest"),
        ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
        ApiResponse(responseCode = "403", ref = "#/components/responses/SaleForbidden"),
        ApiResponse(responseCode = "404", ref = "#/components/responses/SaleResourceNotFound"),
        ApiResponse(responseCode = "409", ref = "#/components/responses/SaleConflict")
    ])
    fun complete(
        @Parameter(description = "Store unit identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable unitId: UUID,
        @Parameter(description = "Sale identifier in this unit.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable saleId: UUID,
        @Parameter(hidden = true) @AuthenticationPrincipal jwt: Jwt,
        @Valid @RequestBody request: CompleteSaleRequest
    ): SaleResponse = sales.complete(unitId, saleId, UUID.fromString(jwt.subject), request)

    @PostMapping("/{saleId}/cancel")
    @Operation(
        operationId = "cancelSale",
        summary = "Cancel a sale",
        description = "Changes PENDING or COMPLETED to CANCELED and records the JWT subject, timestamp and reason. Completed sales return all quantities to stock, including inactive inventory. Pending sales do not change stock. Repeated cancellation returns the existing result. Original payments are preserved; any financial reversal is manual. Requires the ADMIN role and an active user."
    )
    @ApiResponses(value = [
        ApiResponse(responseCode = "200", description = "Canceled sale with preserved item and payment history.",
            useReturnTypeSchema = true, content = [Content(mediaType = "application/json")]),
        ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidSaleRequest"),
        ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
        ApiResponse(responseCode = "403", ref = "#/components/responses/SaleForbidden"),
        ApiResponse(responseCode = "404", ref = "#/components/responses/SaleResourceNotFound"),
        ApiResponse(responseCode = "409", ref = "#/components/responses/SaleConflict")
    ])
    fun cancel(
        @Parameter(description = "Store unit identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable unitId: UUID,
        @Parameter(description = "Sale identifier in this unit.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable saleId: UUID,
        @Parameter(hidden = true) @AuthenticationPrincipal jwt: Jwt,
        @Valid @RequestBody request: ReverseSaleRequest
    ): SaleResponse = sales.cancel(unitId, saleId, UUID.fromString(jwt.subject), request)

    @PostMapping("/{saleId}/refund")
    @Operation(
        operationId = "refundSale",
        summary = "Record a full sale refund",
        description = "Changes COMPLETED to REFUNDED and returns all sold quantities to stock, including inactive inventory. Records the reason and JWT author in stock history. Repeated refunds return the existing result. Original payments are preserved. This records a manual full refund with all items returned; it does not refund payment providers. Requires the ADMIN role and an active user."
    )
    @ApiResponses(value = [
        ApiResponse(responseCode = "200", description = "Refunded sale with preserved original payments.",
            useReturnTypeSchema = true, content = [Content(mediaType = "application/json")]),
        ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidSaleRequest"),
        ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
        ApiResponse(responseCode = "403", ref = "#/components/responses/SaleForbidden"),
        ApiResponse(responseCode = "404", ref = "#/components/responses/SaleResourceNotFound"),
        ApiResponse(responseCode = "409", ref = "#/components/responses/SaleConflict")
    ])
    fun refund(
        @Parameter(description = "Store unit identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable unitId: UUID,
        @Parameter(description = "Sale identifier in this unit.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable saleId: UUID,
        @Parameter(hidden = true) @AuthenticationPrincipal jwt: Jwt,
        @Valid @RequestBody request: ReverseSaleRequest
    ): SaleResponse = sales.refund(unitId, saleId, UUID.fromString(jwt.subject), request)
}
