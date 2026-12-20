package com.igorgoulart.backend.config.security

import org.junit.jupiter.api.Test
import kotlin.test.assertTrue
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals

class PasswordConfigTest {

    private val passwordEncoder =
        PasswordConfig().passwordEncoder()

    @Test
    fun `should encode password correctly`() {
        val password = "SmartPOS@2026!"

        val encoded = passwordEncoder.encode(password)

        assertNotEquals(password, encoded)
        assertTrue(passwordEncoder.matches(password, encoded))
    }

    @Test
    fun `should reject incorrect password`() {
        val encoded = passwordEncoder.encode("correctPassword")

        assertFalse(
            passwordEncoder.matches("wrongPassword", encoded)
        )
    }

    @Test
    fun `should generate different hashes for same password`() {
        val password = "SmartPOS@2026!"

        val firstHash = passwordEncoder.encode(password)
        val secondHash = passwordEncoder.encode(password)

        assertNotEquals(firstHash, secondHash)
    }
}
