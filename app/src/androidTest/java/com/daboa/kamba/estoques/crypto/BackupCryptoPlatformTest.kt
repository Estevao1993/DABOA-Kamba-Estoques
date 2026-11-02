package com.daboa.kamba.estoques.crypto

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

@RunWith(AndroidJUnit4::class)
class BackupCryptoPlatformTest {

    @Test
    fun pbkdf2Sha256KnownAnswer_oneIteration() {
        assertPbkdf2(
            password = "password",
            salt = "salt".toByteArray(Charsets.US_ASCII),
            iterations = 1,
            expectedHex = "120fb6cffcf8b32c43e7225256c4f837a86548c92ccc35480805987cb70be17b"
        )
    }

    @Test
    fun pbkdf2Sha256KnownAnswer_twoIterations() {
        assertPbkdf2(
            password = "password",
            salt = "salt".toByteArray(Charsets.US_ASCII),
            iterations = 2,
            expectedHex = "ae4d0c95af6b46d32d0adff928f06dd02a303f8ef3c251dfd6e2d85a95474c43"
        )
    }

    @Test
    fun pbkdf2Sha256KnownAnswer_productionCandidateIterations() {
        assertPbkdf2(
            password = "password",
            salt = "salt".toByteArray(Charsets.US_ASCII),
            iterations = 600_000,
            expectedHex = "669cfe52482116fda1aa2cbe409b2f56c8e4563752b7a28f6eaab614ee005178"
        )
    }

    @Test
    fun pbkdf2Sha256KnownAnswer_unicodeUtf8Vector() {
        assertPbkdf2(
            password = "päss🔐",
            salt = ByteArray(16) { it.toByte() },
            iterations = 2,
            expectedHex = "6c918ee5062c212e37ece5d66a598d8d1feb0c004bc89390cc97495525026130"
        )
    }

    @Test
    fun aes256GcmKnownAnswer_encryptsToExpectedCiphertextAndTag() {
        val key = SecretKeySpec(ByteArray(32) { it.toByte() }, "AES")
        val nonce = ByteArray(12) { it.toByte() }
        val aad = "DABOA-test-AAD-v1".toByteArray(Charsets.UTF_8)
        val plaintext = "DABOA test payload".toByteArray(Charsets.UTF_8)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, nonce))
        cipher.updateAAD(aad)

        assertEquals(
            "0343945484c5b67efe35b7fbd0901402e2b2165d59c96f93cd09bb122c454cb3edc9",
            cipher.doFinal(plaintext).toHex()
        )
    }

    @Test
    fun aes256GcmKnownAnswer_emptyPlaintextAndAad() {
        val key = SecretKeySpec(ByteArray(32), "AES")
        val nonce = ByteArray(12)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, nonce))

        assertEquals(
            "530f8afbc74536b9a963b4f1c4cb738b",
            cipher.doFinal(ByteArray(0)).toHex()
        )
    }

    @Test
    fun aesGcm_rejectsModifiedAuthenticationTag() {
        val key = SecretKeySpec(ByteArray(32) { it.toByte() }, "AES")
        val nonce = ByteArray(12) { it.toByte() }
        val aad = "DABOA-test-AAD-v1".toByteArray(Charsets.UTF_8)
        val plaintext = "DABOA test payload".toByteArray(Charsets.UTF_8)

        val encrypt = Cipher.getInstance("AES/GCM/NoPadding")
        encrypt.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, nonce))
        encrypt.updateAAD(aad)
        val tampered = encrypt.doFinal(plaintext).also { it[it.lastIndex] = (it.last().toInt() xor 1).toByte() }

        val decrypt = Cipher.getInstance("AES/GCM/NoPadding")
        decrypt.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, nonce))
        decrypt.updateAAD(aad)

        assertThrows(Exception::class.java) { decrypt.doFinal(tampered) }
    }

    @Test
    fun aesGcm_rejectsModifiedAdditionalAuthenticatedData() {
        val key = SecretKeySpec(ByteArray(32) { it.toByte() }, "AES")
        val nonce = ByteArray(12) { it.toByte() }
        val plaintext = "DABOA test payload".toByteArray(Charsets.UTF_8)

        val encrypt = Cipher.getInstance("AES/GCM/NoPadding")
        encrypt.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, nonce))
        encrypt.updateAAD("DABOA-test-AAD-v1".toByteArray(Charsets.UTF_8))
        val ciphertext = encrypt.doFinal(plaintext)

        val decrypt = Cipher.getInstance("AES/GCM/NoPadding")
        decrypt.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, nonce))
        decrypt.updateAAD("DABOA-test-AAD-v2".toByteArray(Charsets.UTF_8))

        assertThrows(Exception::class.java) { decrypt.doFinal(ciphertext) }
    }

    @Test
    fun androidKeystore_aes256GcmKeyIsNonExportableAndSupportsRoundTrip() {
        val alias = "daboa-backup-crypto-test-${System.currentTimeMillis()}"
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

        try {
            val generator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                "AndroidKeyStore"
            )
            generator.init(
                KeyGenParameterSpec.Builder(
                    alias,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setKeySize(256)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setRandomizedEncryptionRequired(true)
                    .build()
            )
            val generated = generator.generateKey()
            keyStore.load(null)
            assertNull("Android Keystore key material must not be exportable", generated.encoded)

            val stored = keyStore.getKey(alias, null) as SecretKey
            assertNotNull(stored)

            val plaintext = "DABOA Keystore round-trip".toByteArray(Charsets.UTF_8)
            val encrypt = Cipher.getInstance("AES/GCM/NoPadding")
            encrypt.init(Cipher.ENCRYPT_MODE, stored)
            val nonce = encrypt.iv
            assertEquals(12, nonce.size)
            val ciphertextAndTag = encrypt.doFinal(plaintext)

            val decrypt = Cipher.getInstance("AES/GCM/NoPadding")
            decrypt.init(Cipher.DECRYPT_MODE, stored, GCMParameterSpec(128, nonce))
            assertArrayEquals(plaintext, decrypt.doFinal(ciphertextAndTag))
            assertNull("Reloaded Keystore key material must not be exportable", stored.encoded)
        } finally {
            keyStore.deleteEntry(alias)
        }
    }

    private fun assertPbkdf2(
        password: String,
        salt: ByteArray,
        iterations: Int,
        expectedHex: String
    ) {
        val chars = password.toCharArray()
        val spec = PBEKeySpec(chars, salt, iterations, 256)
        try {
            val derived = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
            assertEquals(expectedHex, derived.toHex())
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }

    private fun ByteArray.toHex(): String =
        joinToString(separator = "") { byte -> "%02x".format(byte.toInt() and 0xff) }
}
