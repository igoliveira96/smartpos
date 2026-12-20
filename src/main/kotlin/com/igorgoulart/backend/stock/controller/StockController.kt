package com.igorgoulart.backend.stock.controller

import com.igorgoulart.backend.stock.dto.*
import com.igorgoulart.backend.stock.service.StockService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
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
@Tag(name = "Stock", description = "Stock balances and append-only movement history. Requires the ADMIN role.")
@RequestMapping(value = ["/api/v1/units/{unitId}/products/{productId}/stock"], produces = ["application/json"])
@AdminOnly
class StockController(private val stock: StockService) {

    @GetMapping
    @Operation(
        operationId = "getStock",
        summary = "Get stock balance",
        description = "Returns the current balance, including for inactive records. The product identifier refers to the shared catalog. Requires the ADMIN role."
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
    ): StockResponse = stock.findByProductId(unitId, productId)

    @GetMapping("/movements")
    @Operation(
        operationId = "listStockMovements",
        summary = "List stock movements",
        description = "Returns a page of stock movements ordered by creation timestamp and identifier, newest first. History remains readable for inactive records. Requires the ADMIN role."
    )
    @ApiResponses(value = [
            ApiResponse(responseCode = "200", description = "Operation completed successfully.",
                useReturnTypeSchema = true, content = [Content(mediaType = "application/json")]),
            ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidInventoryRequest"),
            ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
            ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden"),
            ApiResponse(responseCode = "404", ref = "#/components/responses/InventoryNotFound")
    ])
    fun findMovements(
        @Parameter(description = "Store unit identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable unitId: UUID,
        @Parameter(description = "Shared product identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable productId: UUID,
        @Parameter(description = "Zero-based page number.", example = "0")
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @Parameter(description = "Page size, between 1 and 100.", example = "20")
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) size: Int
    ): PageResponse<StockMovementResponse> = stock.findMovements(unitId, productId, page, size)

    @PostMapping("/movements")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
        operationId = "createStockMovement",
        summary = "Create a stock movement",
        description = "Atomically appends a movement and updates the balance. ENTRY is positive, EXIT negative, and ADJUSTMENT a signed difference. Zero movement quantities and negative resulting balances are rejected. All inventory records must be active. The author comes from the JWT subject. Concurrent updates return 409; reload the balance before retrying. Requires the ADMIN role."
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
    fun createMovement(
        @Parameter(description = "Store unit identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable unitId: UUID,
        @Parameter(description = "Shared product identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable productId: UUID,
        @Parameter(hidden = true) @AuthenticationPrincipal jwt: Jwt,
        @Valid @RequestBody request: CreateStockMovementRequest
    ): StockMovementResponse = stock.createMovement(unitId, productId, UUID.fromString(jwt.subject), request)
}
