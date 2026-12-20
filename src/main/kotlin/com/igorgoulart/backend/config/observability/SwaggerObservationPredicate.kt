package com.igorgoulart.backend.config.observability

import io.micrometer.observation.Observation
import io.micrometer.observation.ObservationPredicate
import org.springframework.http.server.observation.ServerRequestObservationContext
import org.springframework.stereotype.Component

@Component
class SwaggerObservationPredicate : ObservationPredicate {

    private val excludedPaths = listOf(
        "/v3/api-docs",
        "/v3/api-docs.yaml",
        "/swagger",
        "/swagger-ui",
        "/swagger-ui.html"
    )

    override fun test(
        name: String,
        context: Observation.Context
    ): Boolean {
        if (context !is ServerRequestObservationContext) {
            return true
        }

        val request = context.carrier
        val path = request?.requestURI?.removePrefix(request.contextPath)

        return excludedPaths.none { excluded ->
            path == excluded || path?.startsWith("$excluded/") == true
        }
    }
}
