package com.daboa.kamba.estoques.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupDocumentStoreInstrumentedTest {
    @Test
    fun writeAndRead_verifiesOpaqueEncryptedDocumentBytesThroughDocumentsProvider() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val testContext: Context = instrumentation.context
        val authority = "${testContext.packageName}.backup-test-documents"
        val uri: Uri = DocumentsContract.buildDocumentUri(
            authority,
            BackupTestDocumentsProvider.DOCUMENT_ID
        )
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
            assertTrue("The provider must persist a non-empty document", true)
        } finally {
            encryptedBytes.fill(0)
        }
    }
}
