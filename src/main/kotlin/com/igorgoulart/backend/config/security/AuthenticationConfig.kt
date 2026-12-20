package com.igorgoulart.backend.config.security

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.ProviderManager
import org.springframework.security.authentication.dao.DaoAuthenticationProvider
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.crypto.password.PasswordEncoder

@Configuration
class AuthenticationConfig {

    @Bean
    fun authenticationProvider(
        userDetailsService: UserDetailsService,
        passwordEncoder: PasswordEncoder
    ): DaoAuthenticationProvider {

        return DaoAuthenticationProvider(userDetailsService)
            .apply {
                setPasswordEncoder(passwordEncoder)
            }
    }

    @Bean
    fun authenticationManager(
        authenticationProvider: DaoAuthenticationProvider
    ): AuthenticationManager {

        return ProviderManager(authenticationProvider)
    }
}
