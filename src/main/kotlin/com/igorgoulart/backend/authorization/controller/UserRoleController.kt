package com.igorgoulart.backend.authorization.controller

import com.igorgoulart.backend.authorization.annotation.AdminOnly
import com.igorgoulart.backend.authorization.dto.AssignRolesRequest
import com.igorgoulart.backend.authorization.dto.UserRolesResponse
import com.igorgoulart.backend.authorization.service.UserRoleService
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
@Tag(name = "User Roles", description = "User role assignments and effective permissions. Requires the ADMIN role.")
@RequestMapping("/api/v1/users/{userId}/roles")
@AdminOnly
class UserRoleController(
    private val userRoleService: UserRoleService
) {

    @GetMapping
    @Operation(
        operationId = "getUserRoles",
        summary = "Get user roles",
        description = "Returns the user's roles and effective permissions. Inactive users have no effective " +
            "permissions. Requires the ADMIN role."
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "200",
                description = "User roles retrieved successfully.",
                content = [
                    Content(
                        mediaType = "application/json",
                        schema = Schema(implementation = UserRolesResponse::class)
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
    ): UserRolesResponse {
        return userRoleService.findByUserId(userId)
    }

    @PutMapping
    @Operation(
        operationId = "assignUserRoles",
        summary = "Assign user roles",
        description = "Replaces all existing roles with the provided roles. Role names are trimmed and " +
            "converted to uppercase; at least one role is required. Requires the ADMIN role."
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "200",
                description = "User roles assigned successfully.",
                content = [
                    Content(
                        mediaType = "application/json",
                        schema = Schema(implementation = UserRolesResponse::class)
                    )
                ]
            ),
            ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidRoleAssignment"),
            ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
            ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden"),
            ApiResponse(responseCode = "404", ref = "#/components/responses/UserNotFound")
        ]
    )
    fun assignRoles(
        @Parameter(description = "User identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable userId: UUID,
        @Valid @RequestBody request: AssignRolesRequest
    ): UserRolesResponse {
        return userRoleService.assignRoles(userId, request)
    }
}
