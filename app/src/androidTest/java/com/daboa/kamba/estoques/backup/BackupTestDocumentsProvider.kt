package com.daboa.kamba.estoques.backup

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsProvider
import java.io.File

/**
 * Test-only DocumentsProvider used to exercise ContentResolver I/O with content:// URIs.
 * It deliberately stores opaque bytes and does not interpret backup contents.
 */
class BackupTestDocumentsProvider : DocumentsProvider() {
    private lateinit var documentFile: File

    override fun onCreate(): Boolean {
        val context = requireNotNull(context)
        documentFile = File(context.cacheDir, "backup-provider-document.dab")
        return true
    }

    override fun queryRoots(projection: Array<out String>?): Cursor {
        val columns = projection ?: arrayOf(
            DocumentsContract.Root.COLUMN_ROOT_ID,
            DocumentsContract.Root.COLUMN_FLAGS,
            DocumentsContract.Root.COLUMN_TITLE,
            DocumentsContract.Root.COLUMN_DOCUMENT_ID,
            DocumentsContract.Root.COLUMN_MIME_TYPES,
            DocumentsContract.Root.COLUMN_AVAILABLE_BYTES
        )
        return MatrixCursor(columns).apply {
            addRow(columns.map { column ->
                when (column) {
                    DocumentsContract.Root.COLUMN_ROOT_ID -> ROOT_ID
                    DocumentsContract.Root.COLUMN_FLAGS -> DocumentsContract.Root.FLAG_SUPPORTS_CREATE
                    DocumentsContract.Root.COLUMN_TITLE -> "DABOA backup test provider"
                    DocumentsContract.Root.COLUMN_DOCUMENT_ID -> DOCUMENT_ID
                    DocumentsContract.Root.COLUMN_MIME_TYPES -> "application/octet-stream"
                    DocumentsContract.Root.COLUMN_AVAILABLE_BYTES -> documentFile.parentFile?.usableSpace ?: 0L
                    else -> null
                }
            })
        }
    }

    override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor {
        require(documentId == DOCUMENT_ID)
        val columns = projection ?: DOCUMENT_COLUMNS
        return documentCursor(columns)
    }

    override fun queryChildDocuments(
        parentDocumentId: String,
        projection: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        require(parentDocumentId == ROOT_ID)
        val columns = projection ?: DOCUMENT_COLUMNS
        return documentCursor(columns)
    }

    override fun openDocument(
        documentId: String,
        mode: String,
        signal: CancellationSignal?
    ): ParcelFileDescriptor {
        require(documentId == DOCUMENT_ID)
        return ParcelFileDescriptor.open(documentFile, ParcelFileDescriptor.parseMode(mode))
    }

    private fun documentCursor(columns: Array<out String>): Cursor =
        MatrixCursor(columns).apply {
            addRow(columns.map { column ->
                when (column) {
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID -> DOCUMENT_ID
                    DocumentsContract.Document.COLUMN_MIME_TYPE -> "application/octet-stream"
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME -> documentFile.name
                    DocumentsContract.Document.COLUMN_FLAGS -> 0
                    DocumentsContract.Document.COLUMN_SIZE -> if (documentFile.exists()) documentFile.length() else 0L
                    else -> null
                }
            })
        }

    companion object {
        const val ROOT_ID = "daboa-backup-root"
        const val DOCUMENT_ID = "daboa-backup-document"
        val DOCUMENT_COLUMNS = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_FLAGS,
            DocumentsContract.Document.COLUMN_SIZE
        )
    }
}
