package com.igorgoulart.backend.authentication.service

import com.igorgoulart.backend.authentication.dto.LoginResponse
import com.igorgoulart.backend.authentication.security.AuthenticatedUser
import org.springframework.beans.factory.annotation.Value
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.stereotype.Service
import java.time.Instant

@Service
class JwtService(
    private val jwtEncoder: JwtEncoder,

    @Value("\${security.jwt.issuer}")
    private val issuer: String,

    @Value("\${security.jwt.audience}")
    private val audience: String,

    @Value("\${security.jwt.expiration-seconds}")
    private val expirationSeconds: Long
) {

    fun generate(user: AuthenticatedUser): LoginResponse {
        val now = Instant.now()

        val claims = JwtClaimsSet.builder()
            .issuer(issuer)
            .subject(user.id.toString())
            .audience(listOf(audience))
            .issuedAt(now)
            .expiresAt(now.plusSeconds(expirationSeconds))
            .claim(
                "authorities",
                user.authorities.mapNotNull { it.authority }
            )
            .build()

        val header = JwsHeader
            .with(MacAlgorithm.HS256)
            .build()

        val token = jwtEncoder.encode(
            JwtEncoderParameters.from(header, claims)
        ).tokenValue

        return LoginResponse(
            accessToken = token,
            expiresIn = expirationSeconds
        )
    }
}
