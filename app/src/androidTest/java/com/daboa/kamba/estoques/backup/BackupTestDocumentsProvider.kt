package com.daboa.kamba.estoques.backup

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File

/**
 * Test-only content provider for exercising ContentResolver document I/O.
 * It intentionally is not a DocumentsProvider: Android reserves that API for
 * system-authorized document providers protected by MANAGE_DOCUMENTS.
 */
class BackupTestDocumentsProvider : ContentProvider() {
    private lateinit var documentFile: File

    override fun onCreate(): Boolean {
        val appContext = requireNotNull(context)
        documentFile = File(appContext.cacheDir, DOCUMENT_NAME)
        return true
    }

    override fun getType(uri: Uri): String = DOCUMENT_MIME_TYPE

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int = 0

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        require(uri.authority == context?.packageName + AUTHORITY_SUFFIX)
        require(uri.path == DOCUMENT_PATH)
        return ParcelFileDescriptor.open(documentFile, ParcelFileDescriptor.parseMode(mode))
    }

    companion object {
        const val AUTHORITY_SUFFIX = ".backup-test-documents"
        const val DOCUMENT_PATH = "/backup-document"
        const val DOCUMENT_NAME = "backup-provider-document.dab"
        const val DOCUMENT_MIME_TYPE = "application/octet-stream"
    }
}
