package com.igorgoulart.backend.authentication.security

import org.springframework.security.core.CredentialsContainer
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.userdetails.UserDetails
import java.util.UUID

class AuthenticatedUser(
    val id: UUID,
    val email: String,
    private var passwordHash: String?,
    private val active: Boolean,
    private val grantedAuthorities: Collection<GrantedAuthority>
) : UserDetails, CredentialsContainer {

    override fun getUsername(): String = email

    override fun getPassword(): String? = passwordHash

    override fun getAuthorities(): Collection<GrantedAuthority> =
        grantedAuthorities

    override fun isEnabled(): Boolean = active

    override fun isAccountNonExpired(): Boolean = true

    override fun isAccountNonLocked(): Boolean = true

    override fun isCredentialsNonExpired(): Boolean = true

    override fun eraseCredentials() {
        passwordHash = null
    }
}
