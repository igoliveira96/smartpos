package com.igorgoulart.backend.authentication.service

import com.igorgoulart.backend.authentication.dto.LoginRequest
import com.igorgoulart.backend.authentication.dto.TokenPairResponse
import com.igorgoulart.backend.authentication.security.AuthenticatedUser
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.stereotype.Service

@Service
class AuthService(
    private val authenticationManager: AuthenticationManager,
    private val refreshTokenService: RefreshTokenService
) {

    fun login(request: LoginRequest): TokenPairResponse {
        val authentication = authenticationManager.authenticate(
            UsernamePasswordAuthenticationToken.unauthenticated(
                request.email.trim().lowercase(),
                request.password
            )
        )

        val user = authentication.principal as AuthenticatedUser

        return refreshTokenService.issue(user)
    }
}
