package com.igorgoulart.backend.config.security

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.*
import java.util.Base64
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

@Configuration
class JwtConfig {

    @Bean
    fun jwtSecretKey(
        @Value("\${security.jwt.secret}") secret: String
    ): SecretKey {
        val bytes = Base64.getDecoder().decode(secret)

        require(bytes.size >= 32) {
            "JWT_SECRET deve conter pelo menos 32 bytes aleatórios"
        }

        return SecretKeySpec(bytes, "HmacSHA256")
    }

    @Bean
    fun jwtEncoder(key: SecretKey): JwtEncoder {
        return NimbusJwtEncoder.withSecretKey(key)
            .algorithm(MacAlgorithm.HS256)
            .build()
    }

    @Bean
    fun jwtDecoder(
        key: SecretKey,
        @Value("\${security.jwt.issuer}") issuer: String,
        @Value("\${security.jwt.audience}") audience: String
    ): JwtDecoder {
        return NimbusJwtDecoder.withSecretKey(key)
            .macAlgorithm(MacAlgorithm.HS256)
            .build()
            .apply {
                setJwtValidator(
                    JwtValidators.createDefaultWithValidators(
                        JwtIssuerValidator(issuer),
                        JwtAudienceValidator(audience)
                    )
                )
            }
    }
}
