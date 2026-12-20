package com.igorgoulart.backend.user.entity

import com.igorgoulart.backend.authorization.entity.Role
import com.igorgoulart.backend.unit.entity.StoreUnit
import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "users")
class User(

    @Id val id: UUID = UUID.randomUUID(),

    @Column(nullable = false, length = 150) var name: String,

    @Column(nullable = false, length = 255) var email: String,

    @Column(name = "password_hash", nullable = false) var passwordHash: String,

    @Column(nullable = false) var active: Boolean = true,

    @Column(name = "created_at", nullable = false) val createdAt: Instant = Instant.now(),

    @Column(name = "updated_at", nullable = false) var updatedAt: Instant = Instant.now(),

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "user_roles",
        joinColumns = [JoinColumn(name = "user_id")],
        inverseJoinColumns = [JoinColumn(name = "role_id")]
    )
    var roles: MutableSet<Role> = mutableSetOf(),

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "user_units",
        joinColumns = [JoinColumn(name = "user_id")],
        inverseJoinColumns = [JoinColumn(name = "unit_id")]
    )
    var units: MutableSet<StoreUnit> = mutableSetOf()
) {

    @PreUpdate
    fun onUpdate() {
        updatedAt = Instant.now()
    }
}
