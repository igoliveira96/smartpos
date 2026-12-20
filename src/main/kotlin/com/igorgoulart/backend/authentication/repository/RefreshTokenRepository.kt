package com.igorgoulart.backend.authentication.repository

import com.igorgoulart.backend.authentication.entity.RefreshToken
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface RefreshTokenRepository : JpaRepository<RefreshToken, UUID> {

    fun findByTokenHash(tokenHash: String): RefreshToken?

    @Query(
        "select t.sessionId from RefreshToken t " +
                "where t.tokenHash = :hash"
    )
    fun findSessionIdByTokenHash(
        @Param("hash") hash: String
    ): UUID?
}
