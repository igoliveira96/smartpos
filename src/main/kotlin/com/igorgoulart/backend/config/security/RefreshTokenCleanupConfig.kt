package com.igorgoulart.backend.config.security

import com.igorgoulart.backend.authentication.service.RefreshTokenService
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableScheduling
import org.springframework.scheduling.annotation.Scheduled

@Configuration
@EnableScheduling
@ConditionalOnProperty(
    prefix = "security.refresh-token",
    name = ["cleanup-enabled"],
    havingValue = "true",
    matchIfMissing = true
)
class RefreshTokenCleanupConfig(
    private val refreshTokenService: RefreshTokenService
) {

    @Scheduled(cron = "\${security.refresh-token.cleanup-cron:0 0 3 * * *}")
    fun deleteExpiredSessions() {
        refreshTokenService.deleteExpiredSessions()
    }
}
