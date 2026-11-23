package com.daboa.kamba.estoques.backup

import android.content.Context
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupDocumentStoreInstrumentedTest {
    @Test
    fun writeAndRead_verifiesOpaqueEncryptedDocumentBytesThroughContentProvider() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val testContext: Context = instrumentation.context
        val authority = "${testContext.packageName}${BackupTestDocumentsProvider.AUTHORITY_SUFFIX}"
        val uri = Uri.Builder()
            .scheme("content")
            .authority(authority)
            .path(BackupTestDocumentsProvider.DOCUMENT_PATH)
            .build()
        val encryptedBytes = ByteArray(256) { (it * 31).toByte() }

        try {
            assertEquals("content", uri.scheme)
            assertEquals(authority, uri.authority)
            BackupDocumentStore.writeNewDocument(testContext.contentResolver, uri, encryptedBytes)
            val readBack = BackupDocumentStore.readDocument(testContext.contentResolver, uri)
            try {
                assertArrayEquals(encryptedBytes, readBack)
            } finally {
                readBack.fill(0)
            }
        } finally {
            encryptedBytes.fill(0)
        }
    }
}
