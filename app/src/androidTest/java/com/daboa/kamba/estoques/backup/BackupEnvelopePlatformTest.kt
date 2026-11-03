package com.daboa.kamba.estoques.backup

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupEnvelopePlatformTest {
    private val profile = BackupEnvelope.KdfProfile(id = 9, iterations = 100_000)
    private val profiles = mapOf(profile.id to profile)

    @Test
    fun androidProvider_encryptsAndDecryptsSnapshotPayload() {
        val payload = "DABOA Android crypto provider".toByteArray()
        val encrypted = BackupEnvelope.encrypt(payload, "portable backup secret".toCharArray(), profile)
        val restored = BackupEnvelope.decrypt(
            encrypted,
            "portable backup secret".toCharArray(),
            profiles
        )
        assertArrayEquals(payload, restored)
    }

    @Test
    fun androidProvider_normalizesUnicodePassphraseToNfc() {
        val payload = byteArrayOf(4, 5, 6)
        val encrypted = BackupEnvelope.encrypt(payload, "caf\u00e9".toCharArray(), profile)
        val restored = BackupEnvelope.decrypt(encrypted, "cafe\u0301".toCharArray(), profiles)
        assertArrayEquals(payload, restored)
    }

    @Test
    fun androidProvider_rejectsWrongPassphraseAndTampering() {
        val encrypted = BackupEnvelope.encrypt(byteArrayOf(7, 8, 9), "correct".toCharArray(), profile)
        assertThrows(SecurityException::class.java) {
            BackupEnvelope.decrypt(encrypted, "wrong".toCharArray(), profiles)
        }

        val tampered = encrypted.copyOf().also {
            it[it.lastIndex] = (it.last().toInt() xor 1).toByte()
        }
        assertThrows(SecurityException::class.java) {
            BackupEnvelope.decrypt(tampered, "correct".toCharArray(), profiles)
        }
    }
}
