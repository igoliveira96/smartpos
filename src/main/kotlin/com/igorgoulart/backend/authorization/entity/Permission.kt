package com.igorgoulart.backend.authorization.entity

import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "permissions")
class Permission(

    @Id val id: UUID = UUID.randomUUID(),

    @Column(nullable = false, unique = true, length = 100) var name: String,

    @Column(length = 255)
    var description: String? = null,

    @Column(name = "created_at", nullable = false) val createdAt: Instant = Instant.now(),

    @Column(name = "updated_at", nullable = false) var updatedAt: Instant = Instant.now()

) {

    @PreUpdate
    fun onUpdate() {
        updatedAt = Instant.now()
    }
}