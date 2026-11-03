package com.daboa.kamba.estoques.backup

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupEnvelopeTest {
    private val profile = BackupEnvelope.KdfProfile(id = 7, iterations = 100_000)
    private val profiles = mapOf(profile.id to profile)

    @Test
    fun encryptDecrypt_roundTripsAndAuthenticatesPayload() {
        val plaintext = "DABOA snapshot payload".toByteArray()
        val encrypted = BackupEnvelope.encrypt(plaintext, "backup phrase".toCharArray(), profile)
        val restored = BackupEnvelope.decrypt(encrypted, "backup phrase".toCharArray(), profiles)
        assertArrayEquals(plaintext, restored)
    }

    @Test
    fun encryptDecrypt_normalizesPassphraseToUnicodeNfc() {
        val payload = byteArrayOf(10, 20, 30)
        val encrypted = BackupEnvelope.encrypt(payload, "caf\u00e9".toCharArray(), profile)
        val restored = BackupEnvelope.decrypt(encrypted, "cafe\u0301".toCharArray(), profiles)
        assertArrayEquals(payload, restored)
    }

    @Test
    fun decrypt_rejectsWrongPassphrase() {
        val encrypted = BackupEnvelope.encrypt(byteArrayOf(1, 2, 3), "correct".toCharArray(), profile)
        assertThrows(SecurityException::class.java) {
            BackupEnvelope.decrypt(encrypted, "incorrect".toCharArray(), profiles)
        }
    }

    @Test
    fun decrypt_rejectsModifiedAuthenticatedHeader() {
        val encrypted = BackupEnvelope.encrypt(byteArrayOf(1, 2, 3), "secret".toCharArray(), profile)
        encrypted[32] = (encrypted[32].toInt() xor 1).toByte() // GCM nonce is authenticated through operation parameters.
        assertThrows(SecurityException::class.java) {
            BackupEnvelope.decrypt(encrypted, "secret".toCharArray(), profiles)
        }
    }

    @Test
    fun decrypt_rejectsModifiedCiphertextOrTag() {
        val encrypted = BackupEnvelope.encrypt(byteArrayOf(1, 2, 3), "secret".toCharArray(), profile)
        encrypted[encrypted.lastIndex] = (encrypted.last().toInt() xor 1).toByte()
        assertThrows(SecurityException::class.java) {
            BackupEnvelope.decrypt(encrypted, "secret".toCharArray(), profiles)
        }
    }

    @Test
    fun decrypt_rejectsUnknownKdfProfileBeforeDerivation() {
        val encrypted = BackupEnvelope.encrypt(byteArrayOf(1), "secret".toCharArray(), profile)
        assertThrows(IllegalArgumentException::class.java) {
            BackupEnvelope.decrypt(encrypted, "secret".toCharArray(), emptyMap())
        }
    }

    @Test
    fun decrypt_rejectsIterationCountNotMatchingTrustedProfile() {
        val encrypted = BackupEnvelope.encrypt(byteArrayOf(1), "secret".toCharArray(), profile)
        encrypted[15] = (encrypted[15].toInt() xor 1).toByte()
        assertThrows(IllegalArgumentException::class.java) {
            BackupEnvelope.decrypt(encrypted, "secret".toCharArray(), profiles)
        }
    }

    @Test
    fun decrypt_rejectsTruncationAndTrailingBytes() {
        val encrypted = BackupEnvelope.encrypt(byteArrayOf(1, 2), "secret".toCharArray(), profile)
        assertThrows(IllegalArgumentException::class.java) {
            BackupEnvelope.decrypt(encrypted.copyOf(encrypted.size - 1), "secret".toCharArray(), profiles)
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupEnvelope.decrypt(encrypted + byteArrayOf(0), "secret".toCharArray(), profiles)
        }
    }

    @Test
    fun encrypt_usesFreshSaltAndNonceForEachBackup() {
        val first = BackupEnvelope.encrypt(byteArrayOf(1), "secret".toCharArray(), profile)
        val second = BackupEnvelope.encrypt(byteArrayOf(1), "secret".toCharArray(), profile)
        assertFalse(first.copyOfRange(16, 44).contentEquals(second.copyOfRange(16, 44)))
    }
}
