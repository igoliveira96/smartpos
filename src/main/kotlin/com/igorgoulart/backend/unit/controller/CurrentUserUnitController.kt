package com.igorgoulart.backend.unit.controller

import com.igorgoulart.backend.unit.dto.UserUnitsResponse
import com.igorgoulart.backend.unit.service.UnitService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@Tag(name = "User Units", description = "User unit assignments, including the authenticated user's units.")
@RequestMapping("/api/v1/me/units")
class CurrentUserUnitController(
    private val unitService: UnitService
) {

    @GetMapping
    @Operation(
        operationId = "getMyUnits",
        summary = "Get my units",
        description = "Returns the units assigned to the authenticated user. Requires a Bearer access token."
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "200",
                description = "Assigned units retrieved successfully.",
                content = [
                    Content(
                        mediaType = "application/json",
                        schema = Schema(implementation = UserUnitsResponse::class)
                    )
                ]
            ),
            ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
            ApiResponse(responseCode = "404", ref = "#/components/responses/UserNotFound")
        ]
    )
    fun findMyUnits(
        @Parameter(hidden = true)
        @AuthenticationPrincipal jwt: Jwt
    ): UserUnitsResponse {
        return unitService.findByUserId(UUID.fromString(jwt.subject))
    }
}
