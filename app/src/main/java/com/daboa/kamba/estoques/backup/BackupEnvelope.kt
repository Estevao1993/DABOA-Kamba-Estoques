package com.daboa.kamba.estoques.backup

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.SecureRandom
import java.text.Normalizer
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Authenticated portable backup envelope. It deliberately has no default production KDF profile. */
object BackupEnvelope {
    private val MAGIC = byteArrayOf(0x44, 0x41, 0x42, 0x4f, 0x41, 0x42, 0x4b, 0x50) // DABOABKP
    private const val MAJOR = 1
    private const val MINOR = 0
    private const val PAYLOAD_FORMAT_SNAPSHOT_V1 = 1
    private const val SALT_BYTES = 16
    private const val NONCE_BYTES = 12
    private const val TAG_BYTES = 16
    private const val KEY_BITS = 256
    private const val HEADER_BYTES = 48
    private const val MAX_CIPHERTEXT_BYTES = 64 * 1024 * 1024 + TAG_BYTES

    data class KdfProfile(val id: Int, val iterations: Int) {
        init {
            require(id in 1..255)
            require(iterations in 100_000..2_000_000)
        }
    }

    fun encrypt(
        plaintext: ByteArray,
        passphrase: CharArray,
        profile: KdfProfile,
        random: SecureRandom = SecureRandom()
    ): ByteArray {
        try {
            require(plaintext.size <= MAX_CIPHERTEXT_BYTES - TAG_BYTES) { "Payload too large" }
            require(passphrase.isNotEmpty()) { "Backup passphrase is required" }

            val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
            val nonce = ByteArray(NONCE_BYTES).also(random::nextBytes)
            var keyBytes: ByteArray? = null
            try {
                val ciphertextLength = plaintext.size + TAG_BYTES
                val header = buildHeader(profile, salt, nonce, ciphertextLength)
                keyBytes = deriveKey(passphrase, salt, profile.iterations)

                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(
                    Cipher.ENCRYPT_MODE,
                    SecretKeySpec(keyBytes, "AES"),
                    GCMParameterSpec(TAG_BYTES * 8, nonce)
                )
                cipher.updateAAD(header)
                val ciphertext = cipher.doFinal(plaintext)
                require(ciphertext.size == ciphertextLength) { "Unexpected GCM output length" }
                return ByteBuffer.allocate(header.size + ciphertext.size)
                    .put(header)
                    .put(ciphertext)
                    .array()
            } finally {
                keyBytes?.fill(0)
                salt.fill(0)
                nonce.fill(0)
            }
        } finally {
            passphrase.fill('\u0000')
        }
    }

    fun decrypt(
        envelope: ByteArray,
        passphrase: CharArray,
        allowedProfiles: Map<Int, KdfProfile>
    ): ByteArray {
        var header: ByteArray? = null
        var magic: ByteArray? = null
        var salt: ByteArray? = null
        var nonce: ByteArray? = null
        var ciphertext: ByteArray? = null
        var keyBytes: ByteArray? = null
        try {
            require(passphrase.isNotEmpty()) { "Backup passphrase is required" }
            require(envelope.size in (HEADER_BYTES + TAG_BYTES)..(HEADER_BYTES + MAX_CIPHERTEXT_BYTES)) {
                "Invalid backup envelope size"
            }
            val parsedHeader = envelope.copyOfRange(0, HEADER_BYTES)
            header = parsedHeader
            val fields = ByteBuffer.wrap(parsedHeader).order(ByteOrder.BIG_ENDIAN)
            val parsedMagic = ByteArray(MAGIC.size).also(fields::get)
            magic = parsedMagic
            require(parsedMagic.contentEquals(MAGIC)) { "Invalid backup magic" }
            val major = fields.get().toInt() and 0xff
            val minor = fields.get().toInt() and 0xff
            val payloadFormat = fields.get().toInt() and 0xff
            val profileId = fields.get().toInt() and 0xff
            val iterations = fields.int
            require(major == MAJOR && minor == MINOR) { "Unsupported backup envelope version" }
            require(payloadFormat == PAYLOAD_FORMAT_SNAPSHOT_V1) { "Unsupported backup payload format" }

            // Resolve a trusted local profile before running an attacker-controlled KDF cost.
            val profile = allowedProfiles[profileId]
                ?: throw IllegalArgumentException("Unsupported backup KDF profile")
            require(iterations == profile.iterations) { "Backup KDF profile parameters do not match" }

            val parsedSalt = ByteArray(SALT_BYTES).also(fields::get)
            salt = parsedSalt
            val parsedNonce = ByteArray(NONCE_BYTES).also(fields::get)
            nonce = parsedNonce
            val ciphertextLength = fields.int
            require(ciphertextLength in TAG_BYTES..MAX_CIPHERTEXT_BYTES) { "Invalid ciphertext length" }
            require(envelope.size.toLong() == HEADER_BYTES.toLong() + ciphertextLength) {
                "Truncated backup or unexpected trailing bytes"
            }

            val parsedCiphertext = envelope.copyOfRange(HEADER_BYTES, envelope.size)
            ciphertext = parsedCiphertext
            val derivedKey = deriveKey(passphrase, parsedSalt, profile.iterations)
            keyBytes = derivedKey
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(derivedKey, "AES"),
                GCMParameterSpec(TAG_BYTES * 8, parsedNonce)
            )
            cipher.updateAAD(parsedHeader)
            return cipher.doFinal(parsedCiphertext)
        } catch (e: AEADBadTagException) {
            throw SecurityException("Backup authentication failed", e)
        } finally {
            keyBytes?.fill(0)
            ciphertext?.fill(0)
            salt?.fill(0)
            nonce?.fill(0)
            magic?.fill(0)
            header?.fill(0)
            passphrase.fill('\u0000')
        }
    }

    private fun buildHeader(
        profile: KdfProfile,
        salt: ByteArray,
        nonce: ByteArray,
        ciphertextLength: Int
    ): ByteArray = ByteBuffer.allocate(HEADER_BYTES)
        .order(ByteOrder.BIG_ENDIAN)
        .put(MAGIC)
        .put(MAJOR.toByte())
        .put(MINOR.toByte())
        .put(PAYLOAD_FORMAT_SNAPSHOT_V1.toByte())
        .put(profile.id.toByte())
        .putInt(profile.iterations)
        .put(salt)
        .put(nonce)
        .putInt(ciphertextLength)
        .array()

    private fun deriveKey(passphrase: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val normalizedPassphrase = Normalizer.normalize(String(passphrase), Normalizer.Form.NFC).toCharArray()
        val spec = PBEKeySpec(normalizedPassphrase, salt, iterations, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
        } finally {
            spec.clearPassword()
            normalizedPassphrase.fill('\u0000')
        }
    }
}
