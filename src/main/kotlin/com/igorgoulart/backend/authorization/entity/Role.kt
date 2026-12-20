package com.igorgoulart.backend.authorization.entity

import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "roles")
open class Role(

    @Id
    open val id: UUID = UUID.randomUUID(),

    @Column(nullable = false, unique = true, length = 50)
    open var name: String,

    @Column(length = 255)
    open var description: String? = null,

    @Column(name = "created_at", nullable = false)
    open val createdAt: Instant = Instant.now(),

    @Column(name = "updated_at", nullable = false)
    open var updatedAt: Instant = Instant.now(),

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "role_permissions",
        joinColumns = [
            JoinColumn(name = "role_id")
        ],
        inverseJoinColumns = [
            JoinColumn(name = "permission_id")
        ]
    )
    open var permissions: MutableSet<Permission> = mutableSetOf()

) {

    @PreUpdate
    fun onUpdate() {
        updatedAt = Instant.now()
    }
}
