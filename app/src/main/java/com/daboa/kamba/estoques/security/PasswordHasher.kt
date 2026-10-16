package com.daboa.kamba.estoques.security

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Versioned password hashing for local authentication.
 *
 * The iteration count is a provisional baseline until benchmarked on the target
 * Android device. Keep the scheme and cost persisted with each user so future
 * upgrades can be explicit and verifiable.
 */
object PasswordHasher {
    const val SCHEME = "PBKDF2WithHmacSHA256"
    const val ITERATIONS = 120_000
    const val KEY_BITS = 256
    const val SALT_BYTES = 16
    private const val MAX_ACCEPTED_ITERATIONS = 1_000_000

    private val secureRandom = SecureRandom()

    fun newSalt(): ByteArray = ByteArray(SALT_BYTES).also(secureRandom::nextBytes)

    fun derive(password: CharArray, salt: ByteArray, iterations: Int = ITERATIONS): ByteArray {
        require(password.isNotEmpty()) { "Password must not be empty" }
        require(salt.size >= SALT_BYTES) { "Salt is too short" }
        require(iterations in 10_000..MAX_ACCEPTED_ITERATIONS) { "Unsupported derivation cost" }

        val spec = PBEKeySpec(password, salt, iterations, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance(SCHEME).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun verify(
        password: CharArray,
        salt: ByteArray,
        expectedHash: ByteArray,
        scheme: String,
        iterations: Int
    ): Boolean {
        if (scheme != SCHEME || iterations !in 10_000..MAX_ACCEPTED_ITERATIONS) return false
        var actual: ByteArray? = null
        return try {
            val derived = derive(password, salt, iterations)
            actual = derived
            MessageDigest.isEqual(derived, expectedHash)
        } catch (_: Exception) {
            false
        } finally {
            actual?.fill(0)
        }
    }
}
