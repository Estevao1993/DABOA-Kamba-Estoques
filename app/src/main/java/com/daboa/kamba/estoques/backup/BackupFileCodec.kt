package com.daboa.kamba.estoques.backup

/** Composes the logical snapshot codec with the authenticated encrypted envelope. */
object BackupFileCodec {
    fun encode(
        snapshot: BackupSnapshotCodec.Snapshot,
        passphrase: CharArray,
        profile: BackupEnvelope.KdfProfile
    ): ByteArray {
        var plaintext: ByteArray? = null
        try {
            plaintext = BackupSnapshotCodec.encode(snapshot)
            return BackupEnvelope.encrypt(plaintext, passphrase, profile)
        } finally {
            plaintext?.fill(0)
            passphrase.fill('\u0000')
        }
    }

    fun decode(
        encryptedBackup: ByteArray,
        passphrase: CharArray,
        allowedProfiles: Map<Int, BackupEnvelope.KdfProfile>
    ): BackupSnapshotCodec.Snapshot {
        var plaintext: ByteArray? = null
        try {
            plaintext = BackupEnvelope.decrypt(encryptedBackup, passphrase, allowedProfiles)
            return BackupSnapshotCodec.decode(plaintext)
        } finally {
            plaintext?.fill(0)
            passphrase.fill('\u0000')
        }
    }
}
