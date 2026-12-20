package com.igorgoulart.backend.authorization.controller

import com.igorgoulart.backend.authorization.annotation.AdminOnly
import com.igorgoulart.backend.authorization.dto.PermissionResponse
import com.igorgoulart.backend.authorization.service.PermissionService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.ArraySchema
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@Tag(name = "Permissions", description = "System permission catalog. Requires the ADMIN role.")
@RequestMapping("/api/v1/permissions")
@AdminOnly
class PermissionController(
    private val permissionService: PermissionService
) {

    @GetMapping
    @Operation(
        operationId = "listPermissions",
        summary = "List permissions",
        description = "Returns all available system permissions. Requires the ADMIN role."
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "200",
                description = "Permissions retrieved successfully.",
                content = [
                    Content(
                        mediaType = "application/json",
                        array = ArraySchema(schema = Schema(implementation = PermissionResponse::class))
                    )
                ]
            ),
            ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
            ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
        ]
    )
    fun findAll(): List<PermissionResponse> {
        return permissionService.findAll()
    }
}
