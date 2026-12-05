package com.example.dailyhabittrackingapp.data.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHasherTest {
    @Test
    fun `hash can verify the original password without storing plaintext`() {
        val digest = PasswordHasher.hash("correct horse battery staple".toCharArray())

        assertTrue(PasswordHasher.verify("correct horse battery staple".toCharArray(), digest))
        assertFalse(PasswordHasher.verify("wrong password".toCharArray(), digest))
        assertNotEquals("correct horse battery staple", digest.hash)
        assertTrue(digest.salt.isNotBlank())
    }

    @Test
    fun `same password receives a different salt`() {
        val first = PasswordHasher.hash("same password".toCharArray())
        val second = PasswordHasher.hash("same password".toCharArray())

        assertNotEquals(first.salt, second.salt)
        assertNotEquals(first.hash, second.hash)
    }
}
