package com.daboa.kamba.estoques.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupFileCodecTest {
    @Test
    fun encode_clearsPassphraseWhenSnapshotValidationFails() {
        val profile = BackupEnvelope.KdfProfile(id = 3, iterations = 100_000)
        val invalid = BackupSnapshotCodec.Snapshot(
            backupId = "",
            createdAtUtcMillis = 0,
            users = emptyList(),
            auditEvents = emptyList(),
            categories = emptyList(),
            sectors = emptyList(),
            products = emptyList()
        )
        val passphrase = "valid backup phrase".toCharArray()
        assertThrows(IllegalArgumentException::class.java) {
            BackupFileCodec.encode(invalid, passphrase, profile)
        }
        assertTrue(passphrase.all { it == '\u0000' })
    }

    @Test
    fun completeFileRoundTrip_encryptsAndRestoresLogicalSnapshot() {
        val profile = BackupEnvelope.KdfProfile(id = 3, iterations = 100_000)
        val snapshot = BackupSnapshotCodec.Snapshot(
            backupId = "portable-backup-1",
            createdAtUtcMillis = 1_800_000_000_000,
            users = emptyList(),
            auditEvents = emptyList(),
            categories = emptyList(),
            sectors = emptyList(),
            products = emptyList()
        )

        val file = BackupFileCodec.encode(snapshot, "unique backup passphrase".toCharArray(), profile)
        assertTrue(file.take(8).toByteArray().contentEquals("DABOABKP".toByteArray()))
        val restored = BackupFileCodec.decode(
            file,
            "unique backup passphrase".toCharArray(),
            mapOf(profile.id to profile)
        )

        assertEquals(snapshot.backupId, restored.backupId)
        assertEquals(snapshot.createdAtUtcMillis, restored.createdAtUtcMillis)
        assertTrue(restored.users.isEmpty())
        assertTrue(restored.auditEvents.isEmpty())
        assertTrue(restored.categories.isEmpty())
        assertTrue(restored.sectors.isEmpty())
        assertTrue(restored.products.isEmpty())
    }
}
