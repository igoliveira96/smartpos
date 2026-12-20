package com.igorgoulart.backend.unit.controller

import com.igorgoulart.backend.authorization.annotation.AdminOnly
import com.igorgoulart.backend.unit.dto.AssignUnitsRequest
import com.igorgoulart.backend.unit.dto.UserUnitsResponse
import com.igorgoulart.backend.unit.service.UnitService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@Tag(name = "User Units", description = "User unit assignments, including the authenticated user's units.")
@RequestMapping("/api/v1/users/{userId}/units")
@AdminOnly
class UserUnitController(
    private val unitService: UnitService
) {

    @GetMapping
    @Operation(
        operationId = "getUserUnits",
        summary = "Get user units",
        description = "Returns the units assigned to the specified user. Requires the ADMIN role."
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "200",
                description = "User units retrieved successfully.",
                content = [
                    Content(
                        mediaType = "application/json",
                        schema = Schema(implementation = UserUnitsResponse::class)
                    )
                ]
            ),
            ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidRequest"),
            ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
            ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden"),
            ApiResponse(responseCode = "404", ref = "#/components/responses/UserNotFound")
        ]
    )
    fun findByUserId(
        @Parameter(description = "User identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable userId: UUID
    ): UserUnitsResponse {
        return unitService.findByUserId(userId)
    }

    @PutMapping
    @Operation(
        operationId = "assignUserUnits",
        summary = "Assign user units",
        description = "Replaces all existing unit assignments with the provided active units. An empty list " +
            "removes all assignments. Requires the ADMIN role."
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "200",
                description = "User units assigned successfully.",
                content = [
                    Content(
                        mediaType = "application/json",
                        schema = Schema(implementation = UserUnitsResponse::class)
                    )
                ]
            ),
            ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidUnitAssignment"),
            ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
            ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden"),
            ApiResponse(responseCode = "404", ref = "#/components/responses/UserNotFound")
        ]
    )
    fun assignUnits(
        @Parameter(description = "User identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable userId: UUID,
        @Valid @RequestBody request: AssignUnitsRequest
    ): UserUnitsResponse {
        return unitService.assignUnits(userId, request)
    }
}
