package com.igorgoulart.backend.user.controller

import com.igorgoulart.backend.user.dto.UserResponse
import com.igorgoulart.backend.user.service.UserService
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
@Tag(name = "Users", description = "User creation and authenticated user profile.")
@RequestMapping("/api/v1/me")
class CurrentUserController(
    private val userService: UserService
) {

    @GetMapping
    @Operation(
        operationId = "getMyProfile",
        summary = "Get my profile",
        description = "Returns the authenticated user's profile without password information. Requires a Bearer " +
            "access token."
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "200",
                description = "User profile retrieved successfully.",
                content = [
                    Content(
                        mediaType = "application/json",
                        schema = Schema(implementation = UserResponse::class)
                    )
                ]
            ),
            ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
            ApiResponse(responseCode = "404", ref = "#/components/responses/UserNotFound")
        ]
    )
    fun findMe(
        @Parameter(hidden = true)
        @AuthenticationPrincipal jwt: Jwt
    ): UserResponse {
        return userService.findById(UUID.fromString(jwt.subject))
    }
}
