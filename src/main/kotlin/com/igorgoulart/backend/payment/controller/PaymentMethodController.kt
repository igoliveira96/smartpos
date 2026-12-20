package com.igorgoulart.backend.payment.controller

import com.igorgoulart.backend.authorization.annotation.AdminOnly
import com.igorgoulart.backend.payment.dto.PaymentMethodRequest
import com.igorgoulart.backend.payment.dto.PaymentMethodResponse
import com.igorgoulart.backend.payment.service.PaymentMethodService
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
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@Tag(name = "Payment methods", description = "Payment method configuration. Requires the ADMIN role.")
@RequestMapping(value = ["/api/v1/payment-methods"], produces = ["application/json"])
@AdminOnly
class PaymentMethodController(private val methods: PaymentMethodService) {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
        operationId = "createPaymentMethod",
        summary = "Create a payment method",
        description = "Creates a payment method with a unique code, trimmed and stored in uppercase. Requires the ADMIN role."
    )
    @ApiResponses(value = [
        ApiResponse(responseCode = "201", description = "Payment method created.",
            useReturnTypeSchema = true, content = [Content(mediaType = "application/json")]),
        ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidRequest"),
        ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
        ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden"),
        ApiResponse(responseCode = "409", ref = "#/components/responses/PaymentMethodConflict")
    ])
    fun create(@Valid @RequestBody request: PaymentMethodRequest): PaymentMethodResponse = methods.create(request)

    @GetMapping
    @Operation(
        operationId = "listPaymentMethods",
        summary = "List payment methods",
        description = "Returns a page including inactive methods, ordered by name and identifier. Requires the ADMIN role."
    )
    @ApiResponses(value = [
        ApiResponse(responseCode = "200", description = "Payment method page.",
            useReturnTypeSchema = true, content = [Content(mediaType = "application/json")]),
        ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidRequest"),
        ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
        ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    ])
    fun findAll(
        @Parameter(description = "Zero-based page number.", example = "0")
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @Parameter(description = "Page size, between 1 and 100.", example = "20")
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) size: Int
    ): PageResponse<PaymentMethodResponse> = methods.findAll(page, size)

    @GetMapping("/{methodId}")
    @Operation(
        operationId = "getPaymentMethod",
        summary = "Get a payment method",
        description = "Returns payment method details, including inactive methods. Requires the ADMIN role."
    )
    @ApiResponses(value = [
        ApiResponse(responseCode = "200", description = "Payment method details.",
            useReturnTypeSchema = true, content = [Content(mediaType = "application/json")]),
        ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidRequest"),
        ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
        ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden"),
        ApiResponse(responseCode = "404", ref = "#/components/responses/PaymentMethodNotFound")
    ])
    fun findById(
        @Parameter(description = "Payment method identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable methodId: UUID
    ): PaymentMethodResponse = methods.findById(methodId)

    @PutMapping("/{methodId}")
    @Operation(
        operationId = "updatePaymentMethod",
        summary = "Update a payment method",
        description = "Replaces the code, name and active status. Deactivation blocks new payments and preserves historical records. Requires the ADMIN role."
    )
    @ApiResponses(value = [
        ApiResponse(responseCode = "200", description = "Payment method updated.",
            useReturnTypeSchema = true, content = [Content(mediaType = "application/json")]),
        ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidRequest"),
        ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
        ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden"),
        ApiResponse(responseCode = "404", ref = "#/components/responses/PaymentMethodNotFound"),
        ApiResponse(responseCode = "409", ref = "#/components/responses/PaymentMethodConflict")
    ])
    fun update(
        @Parameter(description = "Payment method identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable methodId: UUID,
        @Valid @RequestBody request: PaymentMethodRequest
    ): PaymentMethodResponse = methods.update(methodId, request)
}
