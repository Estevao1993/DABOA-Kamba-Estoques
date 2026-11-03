package com.daboa.kamba.estoques.backup

import android.content.ContentResolver
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.security.MessageDigest

/**
 * Bounded SAF document I/O. The UI should create a new document for each backup.
 * A write is successful only after close + read-back digest verification.
 */
object BackupDocumentStore {
    const val MIN_BACKUP_FILE_BYTES = 48 + 16
    const val MAX_BACKUP_FILE_BYTES = 64 * 1024 * 1024 + 64

    suspend fun writeNewDocument(
        contentResolver: ContentResolver,
        destination: Uri,
        encryptedBackup: ByteArray
    ) = withContext(Dispatchers.IO) {
        require(encryptedBackup.size in MIN_BACKUP_FILE_BYTES..MAX_BACKUP_FILE_BYTES) {
            "Invalid encrypted backup size"
        }
        val output = requireNotNull(contentResolver.openOutputStream(destination, "wt")) {
            "Unable to open backup destination"
        }
        output.use { stream ->
            stream.write(encryptedBackup)
            stream.flush()
        }

        val readBack = readDocument(contentResolver, destination)
        try {
            val expected = MessageDigest.getInstance("SHA-256").digest(encryptedBackup)
            val actual = MessageDigest.getInstance("SHA-256").digest(readBack)
            check(readBack.size == encryptedBackup.size && MessageDigest.isEqual(expected, actual)) {
                "Backup destination verification failed"
            }
        } finally {
            readBack.fill(0)
        }
    }

    suspend fun readDocument(
        contentResolver: ContentResolver,
        source: Uri
    ): ByteArray = withContext(Dispatchers.IO) {
        val input = requireNotNull(contentResolver.openInputStream(source)) {
            "Unable to open backup source"
        }
        input.use { stream ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            try {
                var total = 0
                while (true) {
                    val read = stream.read(buffer)
                    if (read < 0) break
                    total += read
                    require(total <= MAX_BACKUP_FILE_BYTES) {
                        "Backup file exceeds the maximum supported size"
                    }
                    output.write(buffer, 0, read)
                }
                require(total >= MIN_BACKUP_FILE_BYTES) { "Backup file is too small" }
                output.toByteArray()
            } finally {
                buffer.fill(0)
            }
        }
    }
}
