package com.daboa.kamba.estoques.backup

import android.content.ContentResolver
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/**
 * Bounded SAF document I/O. The UI must create a new document for each backup;
 * overwriting an existing document is intentionally not offered by this helper.
 */
object BackupDocumentStore {
    const val MAX_BACKUP_FILE_BYTES = 64 * 1024 * 1024 + 64

    suspend fun writeNewDocument(
        contentResolver: ContentResolver,
        destination: Uri,
        encryptedBackup: ByteArray
    ) = withContext(Dispatchers.IO) {
        require(encryptedBackup.size in 1..MAX_BACKUP_FILE_BYTES) { "Invalid backup size" }
        val output = requireNotNull(contentResolver.openOutputStream(destination, "w")) {
            "Unable to open backup destination"
        }
        output.use { stream ->
            stream.write(encryptedBackup)
            stream.flush()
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
            var total = 0
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                total += read
                require(total <= MAX_BACKUP_FILE_BYTES) { "Backup file exceeds the maximum supported size" }
                output.write(buffer, 0, read)
            }
            buffer.fill(0)
            output.toByteArray()
        }
    }
}
