package com.igorgoulart.backend.authentication.controller

import com.igorgoulart.backend.authentication.dto.LoginRequest
import com.igorgoulart.backend.authentication.dto.RefreshTokenRequest
import com.igorgoulart.backend.authentication.dto.TokenPairResponse
import com.igorgoulart.backend.authentication.service.AuthService
import com.igorgoulart.backend.authentication.service.RefreshTokenService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.headers.Header
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.security.SecurityRequirements
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.slf4j.LoggerFactory
import org.springframework.http.CacheControl
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@Tag(name = "Authentication", description = "Authentication and refresh session management.")
@RequestMapping("/api/v1/auth")
class AuthController(
    private val authService: AuthService,
    private val refreshTokenService: RefreshTokenService
) {

    private val logger = LoggerFactory.getLogger(AuthController::class.java)

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(
        operationId = "login",
        summary = "Log in",
        description = "Authenticates an active user with email and password and returns an access token and a " +
            "refresh token. No Bearer token is required."
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "200",
                description = "User authenticated successfully.",
                content = [
                    Content(
                        mediaType = "application/json",
                        schema = Schema(implementation = TokenPairResponse::class)
                    )
                ],
                headers = [
                    Header(
                        name = "Cache-Control",
                        description = "Prevents session responses from being cached.",
                        schema = Schema(type = "string", example = "no-store")
                    )
                ]
            ),
            ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidRequest"),
            ApiResponse(responseCode = "401", ref = "#/components/responses/InvalidCredentials")
        ]
    )
    fun login(
        @Valid @RequestBody request: LoginRequest
    ): ResponseEntity<TokenPairResponse> {
        logger.info("Iniciando autenticação")
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(authService.login(request))
    }

    @PostMapping("/refresh")
    @SecurityRequirements
    @Operation(
        operationId = "refreshTokens",
        summary = "Renew tokens",
        description = "Rotates the refresh token and returns a new token pair without extending the session " +
            "expiration. Reusing a consumed refresh token revokes the session. No Bearer token is " +
            "required."
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "200",
                description = "Tokens renewed successfully.",
                content = [
                    Content(
                        mediaType = "application/json",
                        schema = Schema(implementation = TokenPairResponse::class)
                    )
                ],
                headers = [
                    Header(
                        name = "Cache-Control",
                        description = "Prevents session responses from being cached.",
                        schema = Schema(type = "string", example = "no-store")
                    )
                ]
            ),
            ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidRequest"),
            ApiResponse(responseCode = "401", ref = "#/components/responses/InvalidRefreshToken")
        ]
    )
    fun refresh(
        @Valid @RequestBody request: RefreshTokenRequest
    ): ResponseEntity<TokenPairResponse> {
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(refreshTokenService.refresh(request.refreshToken))
    }

    @PostMapping("/logout")
    @SecurityRequirements
    @Operation(
        operationId = "logout",
        summary = "Log out",
        description = "Revokes the refresh session. Repeated requests and unknown refresh tokens succeed " +
            "without changes. Access tokens remain subject to current account, authorization and expiration checks. No Bearer token " +
            "is required."
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "204",
                description = "Session revoked successfully.",
                content = [Content()],
                headers = [
                    Header(
                        name = "Cache-Control",
                        description = "Prevents session responses from being cached.",
                        schema = Schema(type = "string", example = "no-store")
                    )
                ]
            ),
            ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidRequest")
        ]
    )
    fun logout(
        @Valid @RequestBody request: RefreshTokenRequest
    ): ResponseEntity<Void> {
        refreshTokenService.logout(request.refreshToken)
        return ResponseEntity.noContent()
            .cacheControl(CacheControl.noStore())
            .build()
    }
}
