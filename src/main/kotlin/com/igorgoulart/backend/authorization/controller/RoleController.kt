package com.igorgoulart.backend.authorization.controller

import com.igorgoulart.backend.authorization.annotation.AdminOnly
import com.igorgoulart.backend.authorization.dto.RoleResponse
import com.igorgoulart.backend.authorization.service.RoleService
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
@Tag(name = "Roles", description = "System role catalog and associated permissions. Requires the ADMIN role.")
@RequestMapping("/api/v1/roles")
@AdminOnly
class RoleController(
    private val roleService: RoleService
) {

    @GetMapping
    @Operation(
        operationId = "listRoles",
        summary = "List roles",
        description = "Returns all available roles and their permissions. Requires the ADMIN role."
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "200",
                description = "Roles retrieved successfully.",
                content = [
                    Content(
                        mediaType = "application/json",
                        array = ArraySchema(schema = Schema(implementation = RoleResponse::class))
                    )
                ]
            ),
            ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
            ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
        ]
    )
    fun findAll(): List<RoleResponse> {
        return roleService.findAll()
    }
}
