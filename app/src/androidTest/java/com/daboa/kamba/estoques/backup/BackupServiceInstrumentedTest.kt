package com.daboa.kamba.estoques.backup

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.daboa.kamba.estoques.data.local.AppDatabase
import com.daboa.kamba.estoques.data.local.AuthUserEntity
import com.daboa.kamba.estoques.data.local.CategoryEntity
import com.daboa.kamba.estoques.data.local.SectorEntity
import com.daboa.kamba.estoques.data.local.ProductEntity
import com.daboa.kamba.estoques.data.local.ProductEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class BackupServiceInstrumentedTest {
    private lateinit var database: AppDatabase
    private lateinit var service: BackupService
    private val profile = BackupEnvelope.KdfProfile(id = 11, iterations = 100_000)

    @Before
    fun setUp() {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        service = BackupService(database, mapOf(profile.id to profile))
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun encryptedBackup_roundTripsThroughProductionServiceWithoutPlaintextLeak() = runBlocking {
        database.authUserDao().insertUser(
            AuthUserEntity(
                id = "admin-1",
                displayName = "Administrador",
                loginNormalized = "admin",
                passwordHash = ByteArray(32) { (it + 1).toByte() },
                passwordSalt = ByteArray(16) { (it + 1).toByte() },
                passwordScheme = "PBKDF2WithHmacSHA256",
                passwordCost = 120_000,
                isActive = true,
                isInitialAdmin = true,
                createdAtUtcMillis = 10,
                updatedAtUtcMillis = 20
            )
        )
        database.categoryDao().insert(
            CategoryEntity("category-1", "Bebidas", "bebidas", true, 10, 20)
        )
        database.sectorDao().insert(
            SectorEntity("sector-1", "Armazém", "armazem", true, 10, 20)
        )
        database.productDao().insert(
            ProductEntity(
                id = "product-1",
                name = "Arroz integral",
                nameNormalized = "arroz integral",
                code = "SKU-1",
                codeNormalized = "sku-1",
                categoryId = "category-1",
                baseUnit = "kg",
                quantityType = "MENSURAVEL",
                isActive = true,
                createdAtUtcMillis = 10,
                updatedAtUtcMillis = 20
            )
        )
        database.productDao().insert(
            ProductEntity(
                id = "product-1",
                name = "Arroz integral",
                nameNormalized = "arroz integral",
                code = "SKU-1",
                codeNormalized = "sku-1",
                categoryId = "category-1",
                baseUnit = "kg",
                quantityType = "MENSURAVEL",
                isActive = true,
                createdAtUtcMillis = 10,
                updatedAtUtcMillis = 20
            )
        )

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val backupFile = File(context.cacheDir, "daboa-service-roundtrip-test.dab")
        val backupUri = Uri.fromFile(backupFile)
        try {
            service.createBackupDocument(
                context.contentResolver,
                backupUri,
                "portable secret".toCharArray(),
                profile.id
            )
            val encrypted = BackupDocumentStore.readDocument(context.contentResolver, backupUri)
            try {
                val encryptedText = String(encrypted, Charsets.ISO_8859_1)
                assertFalse(encryptedText.contains("Bebidas"))
                assertFalse(encryptedText.contains("Administrador"))
            } finally {
                encrypted.fill(0)
            }

            database.categoryDao().deactivate("category-1", 30)
            database.sectorDao().deactivate("sector-1", 30)
            database.productDao().deactivate("product-1", 30)
            assertFalse(database.categoryDao().findById("category-1")!!.isActive)
            assertFalse(database.sectorDao().findById("sector-1")!!.isActive)
            assertFalse(database.productDao().findById("product-1")!!.isActive)

            assertThrows(SecurityException::class.java) {
                runBlocking {
                    service.restoreBackupDocument(
                        context.contentResolver,
                        backupUri,
                        "wrong secret".toCharArray()
                    )
                }
            }
            assertFalse(database.categoryDao().findById("category-1")!!.isActive)

            service.restoreBackupDocument(
                context.contentResolver,
                backupUri,
                "portable secret".toCharArray()
            )
            assertEquals(true, database.categoryDao().findById("category-1")!!.isActive)
            assertEquals(true, database.sectorDao().findById("sector-1")!!.isActive)
            assertEquals(true, database.productDao().findById("product-1")!!.isActive)
            assertNotNull(database.authUserDao().findById("admin-1"))
        } finally {
            backupFile.delete()
        }
    }
}
