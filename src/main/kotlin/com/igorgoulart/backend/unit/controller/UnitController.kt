package com.igorgoulart.backend.unit.controller

import com.igorgoulart.backend.authorization.annotation.AdminOnly
import com.igorgoulart.backend.unit.dto.CreateUnitRequest
import com.igorgoulart.backend.unit.dto.UnitResponse
import com.igorgoulart.backend.unit.service.UnitService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@Tag(name = "Units", description = "Store unit management. Requires the ADMIN role.")
@RequestMapping("/api/v1/units")
@AdminOnly
class UnitController(
    private val unitService: UnitService
) {

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
        operationId = "createUnit",
        summary = "Create a unit",
        description = "Creates an active unit with a unique code stored in uppercase. Requires the ADMIN role."
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "201",
                description = "Unit created successfully.",
                content = [
                    Content(
                        mediaType = "application/json",
                        schema = Schema(implementation = UnitResponse::class)
                    )
                ]
            ),
            ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidRequest"),
            ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
            ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden"),
            ApiResponse(responseCode = "409", ref = "#/components/responses/UnitCodeConflict")
        ]
    )
    fun create(
        @Valid @RequestBody request: CreateUnitRequest
    ): UnitResponse {
        return unitService.create(request)
    }
}
