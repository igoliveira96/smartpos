package com.igorgoulart.backend.authentication.repository

import com.igorgoulart.backend.authentication.entity.RefreshSession
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID
import java.time.Instant

interface RefreshSessionRepository : JpaRepository<RefreshSession, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from RefreshSession s where s.id = :id")
    fun findLockedById(@Param("id") id: UUID): RefreshSession?

    @Modifying
    @Query("delete from RefreshSession s where s.expiresAt <= :now")
    fun deleteExpired(@Param("now") now: Instant): Int
}
