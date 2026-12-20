package com.igorgoulart.backend.authentication.service

import com.igorgoulart.backend.authentication.dto.LoginRequest
import com.igorgoulart.backend.authentication.dto.TokenPairResponse
import com.igorgoulart.backend.authentication.security.AuthenticatedUser
import com.igorgoulart.backend.shared.observability.inSpan
import io.micrometer.tracing.Tracer
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.stereotype.Service

@Service
class AuthService(
    private val authenticationManager: AuthenticationManager,
    private val refreshTokenService: RefreshTokenService,
    private val tracer: Tracer
) {

    fun login(request: LoginRequest): TokenPairResponse = tracer.inSpan("auth.login") {
        val authentication = tracer.inSpan("auth.authenticate") {
            authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(
                    request.email.trim().lowercase(),
                    request.password
                )
            )
        }

        val user = authentication.principal as AuthenticatedUser

        refreshTokenService.issue(user)
    }
}
