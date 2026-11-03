package com.daboa.kamba.estoques.backup

import android.content.ContentResolver
import android.net.Uri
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
        var snapshot: BackupSnapshotCodec.Snapshot? = null
        try {
            val profile = allowedProfiles[profileId]
                ?: throw IllegalArgumentException("Unsupported backup KDF profile")
            snapshot = BackupSnapshotExporter(database).capture()
            return BackupFileCodec.encode(snapshot, passphrase, profile)
        } finally {
            snapshot?.users?.forEach {
                it.passwordHash.fill(0)
                it.passwordSalt.fill(0)
            }
            passphrase.fill('\u0000')
        }
    }

    suspend fun createBackupDocument(
        contentResolver: ContentResolver,
        destination: Uri,
        passphrase: CharArray,
        profileId: Int
    ) {
        val encrypted = createEncryptedBackup(passphrase, profileId)
        try {
            BackupDocumentStore.writeNewDocument(contentResolver, destination, encrypted)
        } finally {
            encrypted.fill(0)
        }
    }

    suspend fun restoreBackupDocument(
        contentResolver: ContentResolver,
        source: Uri,
        passphrase: CharArray
    ) {
        var encrypted: ByteArray? = null
        try {
            encrypted = BackupDocumentStore.readDocument(contentResolver, source)
            restoreEncryptedBackup(encrypted, passphrase)
        } finally {
            encrypted?.fill(0)
            passphrase.fill('\u0000')
        }
    }

    suspend fun restoreEncryptedBackup(
        encryptedBackup: ByteArray,
        passphrase: CharArray
    ) {
        var snapshot: BackupSnapshotCodec.Snapshot? = null
        try {
            snapshot = BackupFileCodec.decode(encryptedBackup, passphrase, allowedProfiles)
            BackupSnapshotImporter(database).restore(snapshot)
        } finally {
            snapshot?.users?.forEach {
                it.passwordHash.fill(0)
                it.passwordSalt.fill(0)
            }
            passphrase.fill('\u0000')
        }
    }
}
