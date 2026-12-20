package com.igorgoulart.backend.user.controller

import com.igorgoulart.backend.authorization.annotation.AdminOnly
import com.igorgoulart.backend.user.dto.CreateUserRequest
import com.igorgoulart.backend.user.dto.UserResponse
import com.igorgoulart.backend.user.service.UserService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

@RestController
@Tag(name = "Users", description = "User creation and authenticated user profile.")
@RequestMapping("/api/v1/users")
@AdminOnly
class UserController(
    private val userService: UserService
) {

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
        operationId = "createUser",
        summary = "Create a user",
        description = "Creates an active user with a unique email and a securely hashed password. Passwords " +
            "must contain 15 to 72 characters and at most 72 UTF-8 bytes. Requires the ADMIN role."
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "201",
                description = "User created successfully.",
                content = [
                    Content(
                        mediaType = "application/json",
                        schema = Schema(implementation = UserResponse::class)
                    )
                ]
            ),
            ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidRequest"),
            ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
            ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden"),
            ApiResponse(responseCode = "409", ref = "#/components/responses/EmailConflict")
        ]
    )
    fun create(
        @Valid @RequestBody request: CreateUserRequest
    ): UserResponse {
        return userService.create(request)
    }
}
