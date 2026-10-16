package com.daboa.kamba.estoques.security

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHasherTest {
    @Test
    fun samePasswordWithDifferentSaltsProducesDifferentHashes() {
        val password = "Senha-forte-123".toCharArray()
        val firstSalt = PasswordHasher.newSalt()
        val secondSalt = PasswordHasher.newSalt()

        val firstHash = PasswordHasher.derive(password, firstSalt)
        val secondHash = PasswordHasher.derive(password, secondSalt)

        assertFalse(firstSalt.contentEquals(secondSalt))
        assertFalse(firstHash.contentEquals(secondHash))
        assertNotEquals(password.concatToString(), firstHash.decodeToString())
        assertEqualsLength(PasswordHasher.SALT_BYTES, firstSalt.size)
    }

    @Test
    fun verifyAcceptsCorrectPasswordAndRejectsWrongPassword() {
        val password = "Senha-forte-123".toCharArray()
        val salt = PasswordHasher.newSalt()
        val hash = PasswordHasher.derive(password, salt)

        assertTrue(
            PasswordHasher.verify(
                password = "Senha-forte-123".toCharArray(),
                salt = salt,
                expectedHash = hash,
                scheme = PasswordHasher.SCHEME,
                iterations = PasswordHasher.ITERATIONS
            )
        )
        assertFalse(
            PasswordHasher.verify(
                password = "Senha-errada-123".toCharArray(),
                salt = salt,
                expectedHash = hash,
                scheme = PasswordHasher.SCHEME,
                iterations = PasswordHasher.ITERATIONS
            )
        )
        assertFalse(
            PasswordHasher.verify(
                password = password,
                salt = salt,
                expectedHash = hash,
                scheme = "UNKNOWN",
                iterations = PasswordHasher.ITERATIONS
            )
        )
    }

    @Test
    fun invalidCostFailsClosed() {
        assertFalse(
            PasswordHasher.verify(
                password = "Senha-forte-123".toCharArray(),
                salt = ByteArray(PasswordHasher.SALT_BYTES),
                expectedHash = ByteArray(PasswordHasher.KEY_BITS / 8),
                scheme = PasswordHasher.SCHEME,
                iterations = 1
            )
        )
    }

    private fun assertEqualsLength(expected: Int, actual: Int) {
        assertTrue("Expected $expected bytes but got $actual", expected == actual)
    }
}
