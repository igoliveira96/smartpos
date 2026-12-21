package com.igorgoulart.backend.config.security

import com.igorgoulart.backend.authentication.security.JwtAccessFilter
import com.igorgoulart.backend.authentication.service.CustomUserDetailsService
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.env.Environment
import org.springframework.core.env.Profiles
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter
import org.springframework.security.web.SecurityFilterChain

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
class SecurityConfig {

    @Bean
    fun securityFilterChain(
        http: HttpSecurity,
        jwtAuthenticationConverter: JwtAuthenticationConverter,
        userDetailsService: CustomUserDetailsService,
        environment: Environment
    ): SecurityFilterChain {

        http
            .csrf { it.disable() }
            .sessionManagement {
                it.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            }
            .authorizeHttpRequests {
                it.requestMatchers(
                    HttpMethod.POST,
                    "/api/v1/auth/login",
                    "/api/v1/auth/refresh",
                    "/api/v1/auth/logout"
                ).permitAll()

                val documentation = it.requestMatchers(
                    "/swagger", "/swagger-ui.html", "/swagger-ui/**",
                    "/v3/api-docs", "/v3/api-docs.yaml", "/v3/api-docs/**"
                )
                if (environment.acceptsProfiles(Profiles.of("dev & !prod")) &&
                    environment.getProperty("security.docs.enabled", Boolean::class.java, false)) {
                    documentation.permitAll()
                } else {
                    documentation.denyAll()
                }

                it.requestMatchers(
                    HttpMethod.POST,
                    "/api/v1/users"
                ).hasRole("ADMIN")

                it.requestMatchers(
                    HttpMethod.GET,
                    "/api/v1/me",
                    "/api/v1/me/units"
                ).authenticated()

                it.requestMatchers(
                    HttpMethod.GET,
                    "/api/v1/roles",
                    "/api/v1/permissions",
                    "/api/v1/users/*/roles",
                    "/api/v1/users/*/units"
                ).hasRole("ADMIN")

                it.requestMatchers(
                    HttpMethod.PUT,
                    "/api/v1/users/*/roles",
                    "/api/v1/users/*/units"
                ).hasRole("ADMIN")

                it.requestMatchers(
                    HttpMethod.POST,
                    "/api/v1/units"
                ).hasRole("ADMIN")

                it.requestMatchers(
                    HttpMethod.GET,
                    "/api/v1/products",
                    "/api/v1/products/*",
                    "/api/v1/units/*/products",
                    "/api/v1/units/*/products/*",
                    "/api/v1/units/*/products/*/stock",
                    "/api/v1/units/*/products/*/stock/movements"
                ).hasRole("ADMIN")

                it.requestMatchers(
                    HttpMethod.POST,
                    "/api/v1/products",
                    "/api/v1/units/*/products",
                    "/api/v1/units/*/products/*/stock/movements"
                ).hasRole("ADMIN")

                it.requestMatchers(
                    HttpMethod.PUT,
                    "/api/v1/products/*",
                    "/api/v1/units/*/products/*"
                ).hasRole("ADMIN")

                it.requestMatchers(
                    HttpMethod.GET,
                    "/api/v1/payment-methods",
                    "/api/v1/payment-methods/*",
                    "/api/v1/units/*/sales",
                    "/api/v1/units/*/sales/*"
                ).hasRole("ADMIN")

                it.requestMatchers(
                    HttpMethod.POST,
                    "/api/v1/payment-methods",
                    "/api/v1/units/*/sales",
                    "/api/v1/units/*/sales/*/complete",
                    "/api/v1/units/*/sales/*/cancel",
                    "/api/v1/units/*/sales/*/refund"
                ).hasRole("ADMIN")

                it.requestMatchers(
                    HttpMethod.PUT,
                    "/api/v1/payment-methods/*"
                ).hasRole("ADMIN")

                it.requestMatchers(
                    HttpMethod.POST,
                    "/api/v1/units/*/assistant/chat"
                ).hasRole("ADMIN")

                it.anyRequest().denyAll()
            }
            .httpBasic { it.disable() }
            .formLogin { it.disable() }
            .oauth2ResourceServer {
                it.jwt { jwt ->
                    jwt.jwtAuthenticationConverter(
                        jwtAuthenticationConverter
                    )
                }
            }

        http.addFilterAfter(
            JwtAccessFilter(userDetailsService),
            org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter::class.java
        )
        return http.build()
    }

    @Bean
    fun jwtAuthenticationConverter(): JwtAuthenticationConverter {
        val authoritiesConverter = JwtGrantedAuthoritiesConverter()
            .apply {
                setAuthoritiesClaimName("authorities")
                setAuthorityPrefix("")
            }

        return JwtAuthenticationConverter().apply {
            setJwtGrantedAuthoritiesConverter(authoritiesConverter)
        }
    }
}
