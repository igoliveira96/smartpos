package com.igorgoulart.backend.authentication.service

import com.igorgoulart.backend.authentication.dto.TokenPairResponse
import com.igorgoulart.backend.authentication.entity.RefreshSession
import com.igorgoulart.backend.authentication.entity.RefreshToken
import com.igorgoulart.backend.authentication.exception.InvalidRefreshTokenException
import com.igorgoulart.backend.authentication.repository.RefreshSessionRepository
import com.igorgoulart.backend.authentication.repository.RefreshTokenRepository
import com.igorgoulart.backend.authentication.security.AuthenticatedUser
import com.igorgoulart.backend.authentication.security.RefreshTokenCodec
import com.igorgoulart.backend.shared.observability.inSpan
import io.micrometer.tracing.Tracer
import org.springframework.beans.factory.annotation.Value
import org.springframework.security.authentication.DisabledException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.temporal.ChronoUnit

@Service
class RefreshTokenService(
    private val sessionRepository: RefreshSessionRepository,
    private val tokenRepository: RefreshTokenRepository,
    private val codec: RefreshTokenCodec,
    private val userDetailsService: CustomUserDetailsService,
    private val jwtService: JwtService,
    @Value("\${security.refresh-token.expiration-seconds}")
    private val expirationSeconds: Long,
    private val tracer: Tracer
) {

    init {
        require(expirationSeconds > 0) { "Refresh token expiration must be positive" }
    }

    @Transactional
    fun issue(user: AuthenticatedUser): TokenPairResponse = tracer.inSpan("auth.refresh.issue") {
        if (!user.isEnabled) throw DisabledException("Invalid credentials")

        val session = sessionRepository.save(
            RefreshSession(
                userId = user.id,
                expiresAt = Instant.now().truncatedTo(ChronoUnit.MICROS).plusSeconds(expirationSeconds)
            )
        )

        tokenPair(user, session, createToken(session))
    }

    @Transactional(noRollbackFor = [InvalidRefreshTokenException::class])
    fun refresh(rawToken: String): TokenPairResponse = tracer.inSpan("auth.refresh.rotate") {
        val hash = codec.hash(rawToken)
        val session = lockSession(hash) ?: throw InvalidRefreshTokenException()

        val token = tokenRepository.findByTokenHash(hash)
            ?: throw InvalidRefreshTokenException()
        val now = Instant.now()

        if (session.revokedAt != null || !session.expiresAt.isAfter(now)) {
            throw InvalidRefreshTokenException()
        }

        if (token.usedAt != null) {
            session.revokedAt = now
            throw InvalidRefreshTokenException()
        }

        val user = userDetailsService.loadById(session.userId)
        if (user == null || !user.isEnabled) {
            session.revokedAt = now
            throw InvalidRefreshTokenException()
        }

        token.usedAt = now
        tokenPair(user, session, createToken(session))
    }

    @Transactional
    fun logout(rawToken: String): Unit = tracer.inSpan("auth.refresh.logout") {
        val session = lockSession(codec.hash(rawToken))
        if (session != null && session.revokedAt == null) {
            session.revokedAt = Instant.now()
        }
    }

    @Transactional
    fun deleteExpiredSessions(): Int {
        return sessionRepository.deleteExpired(Instant.now())
    }

    private fun lockSession(hash: String): RefreshSession? {
        val sessionId = tokenRepository.findSessionIdByTokenHash(hash) ?: return null
        return sessionRepository.findLockedById(sessionId)
    }

    private fun createToken(session: RefreshSession): String {
        val rawToken = codec.generate()
        tokenRepository.save(
            RefreshToken(sessionId = session.id, tokenHash = codec.hash(rawToken))
        )
        return rawToken
    }

    private fun tokenPair(
        user: AuthenticatedUser,
        session: RefreshSession,
        rawRefreshToken: String
    ): TokenPairResponse {
        val access = try {
            jwtService.generate(user)
        } finally {
            user.eraseCredentials()
        }

        return TokenPairResponse(
            accessToken = access.accessToken,
            tokenType = access.tokenType,
            expiresIn = access.expiresIn,
            refreshToken = rawRefreshToken,
            refreshExpiresAt = session.expiresAt
        )
    }
}
