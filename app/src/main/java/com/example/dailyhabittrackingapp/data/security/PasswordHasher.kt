package com.example.dailyhabittrackingapp.data.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class PasswordDigest(
    val salt: String,
    val hash: String
)

object PasswordHasher {
    private const val SALT_SIZE_BYTES = 16
    private const val HASH_SIZE_BITS = 256
    private const val ITERATIONS = 120_000
    private val random = SecureRandom()

    fun hash(password: CharArray): PasswordDigest {
        require(password.isNotEmpty()) { "Password must not be empty" }
        val salt = ByteArray(SALT_SIZE_BYTES).also(random::nextBytes)
        return PasswordDigest(
            salt = encode(salt),
            hash = encode(derive(password, salt))
        )
    }

    fun verify(password: CharArray, digest: PasswordDigest): Boolean {
        if (password.isEmpty() || digest.salt.isBlank() || digest.hash.isBlank()) return false
        return runCatching {
            val expected = decode(digest.hash)
            val actual = derive(password, decode(digest.salt))
            MessageDigest.isEqual(expected, actual)
        }.getOrDefault(false)
    }

    private fun derive(password: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password, salt, ITERATIONS, HASH_SIZE_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun encode(value: ByteArray): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value)

    private fun decode(value: String): ByteArray =
        Base64.getUrlDecoder().decode(value)
}
