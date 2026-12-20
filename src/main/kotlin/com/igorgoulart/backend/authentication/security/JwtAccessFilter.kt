package com.igorgoulart.backend.authentication.security

import com.igorgoulart.backend.authentication.service.CustomUserDetailsService
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.web.filter.OncePerRequestFilter
import java.util.UUID

class JwtAccessFilter(private val userDetailsService: CustomUserDetailsService) : OncePerRequestFilter() {
    override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, chain: FilterChain) {
        val context = SecurityContextHolder.getContext()
        val authentication = context.authentication as? JwtAuthenticationToken
        if (authentication != null) {
            val jwt = authentication.token
            val userId = try {
                jwt.subject?.let(UUID::fromString)
            } catch (_: IllegalArgumentException) {
                null
            }
            val currentAuthorities = userId?.let(userDetailsService::findActiveAuthorities)
            if (userId == null || currentAuthorities == null) {
                reject(response)
                return
            }

            // A token may lose privileges immediately. New privileges require a fresh token.
            val effectiveAuthorities = authentication.authorities.filter { it.authority in currentAuthorities }
            context.authentication = JwtAuthenticationToken(jwt, effectiveAuthorities, authentication.name).apply {
                details = authentication.details
            }
        }
        chain.doFilter(request, response)
    }

    private fun reject(response: HttpServletResponse) {
        SecurityContextHolder.clearContext()
        response.setHeader("WWW-Authenticate", "Bearer error=\"invalid_token\"")
        response.sendError(HttpServletResponse.SC_UNAUTHORIZED)
    }
}
