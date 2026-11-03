package com.daboa.kamba.estoques.backup

import com.daboa.kamba.estoques.data.local.AppDatabase

/**
 * Application-level backup orchestration. The caller must obtain a one-use
 * passphrase from the user and must never log it or the returned plaintext data.
 */
class BackupService(
    private val database: AppDatabase,
    private val allowedProfiles: Map<Int, BackupEnvelope.KdfProfile>
) {
    suspend fun createEncryptedBackup(
        passphrase: CharArray,
        profileId: Int
    ): ByteArray {
        val profile = allowedProfiles[profileId]
            ?: throw IllegalArgumentException("Unsupported backup KDF profile")
        val snapshot = BackupSnapshotExporter(database).capture()
        return try {
            BackupFileCodec.encode(snapshot, passphrase, profile)
        } finally {
            snapshot.users.forEach {
                it.passwordHash.fill(0)
                it.passwordSalt.fill(0)
            }
        }
    }

    suspend fun restoreEncryptedBackup(
        encryptedBackup: ByteArray,
        passphrase: CharArray
    ) {
        val snapshot = BackupFileCodec.decode(encryptedBackup, passphrase, allowedProfiles)
        try {
            BackupSnapshotImporter(database).restore(snapshot)
        } finally {
            snapshot.users.forEach {
                it.passwordHash.fill(0)
                it.passwordSalt.fill(0)
            }
        }
    }
}
