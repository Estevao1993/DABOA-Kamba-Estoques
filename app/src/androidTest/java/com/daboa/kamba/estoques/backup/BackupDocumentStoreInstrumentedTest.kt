package com.daboa.kamba.estoques.backup

import android.content.Context
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class BackupDocumentStoreInstrumentedTest {
    @Test
    fun writeAndRead_verifiesOpaqueEncryptedDocumentBytes() = runBlocking {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(context.cacheDir, "backup-document-store-test.dab")
        val uri = Uri.fromFile(file)
        val encryptedBytes = ByteArray(256) { (it * 31).toByte() }

        try {
            BackupDocumentStore.writeNewDocument(context.contentResolver, uri, encryptedBytes)
            val readBack = BackupDocumentStore.readDocument(context.contentResolver, uri)
            assertArrayEquals(encryptedBytes, readBack)
            readBack.fill(0)
        } finally {
            file.delete()
        }
    }
}
