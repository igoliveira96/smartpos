package com.igorgoulart.backend.user.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

@Schema(description = "Data required to create a user.")
data class CreateUserRequest(

    @field:NotBlank
    @field:Size(max = 150)
    @field:Schema(
        description = "User full name.",
        example = "John Smith"
    )
    val name: String,

    @field:NotBlank
    @field:Email
    @field:Size(max = 255)
    @field:Schema(
        description = "User email address.",
        example = "john@example.com",
        format = "email"
    )
    val email: String,

    @field:NotBlank
    @field:Size(min = 15, max = 72)
    @field:Schema(
        description = "Password with 15 to 72 characters and at most 72 UTF-8 bytes.",
        example = "StrongPassword123",
        format = "password",
        accessMode = Schema.AccessMode.WRITE_ONLY
    )
    val password: String
)
