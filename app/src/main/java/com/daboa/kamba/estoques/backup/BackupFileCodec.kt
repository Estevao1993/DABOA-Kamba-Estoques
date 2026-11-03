package com.daboa.kamba.estoques.backup

/** Composes the logical snapshot codec with the authenticated encrypted envelope. */
object BackupFileCodec {
    fun encode(
        snapshot: BackupSnapshotCodec.Snapshot,
        passphrase: CharArray,
        profile: BackupEnvelope.KdfProfile
    ): ByteArray {
        val plaintext = BackupSnapshotCodec.encode(snapshot)
        return try {
            BackupEnvelope.encrypt(plaintext, passphrase, profile)
        } finally {
            plaintext.fill(0)
        }
    }

    fun decode(
        encryptedBackup: ByteArray,
        passphrase: CharArray,
        allowedProfiles: Map<Int, BackupEnvelope.KdfProfile>
    ): BackupSnapshotCodec.Snapshot {
        val plaintext = BackupEnvelope.decrypt(encryptedBackup, passphrase, allowedProfiles)
        return try {
            BackupSnapshotCodec.decode(plaintext)
        } finally {
            plaintext.fill(0)
        }
    }
}
