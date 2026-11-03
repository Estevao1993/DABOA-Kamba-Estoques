package com.daboa.kamba.estoques.backup

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.daboa.kamba.estoques.data.local.AppDatabase
import com.daboa.kamba.estoques.data.local.AuthAuditEventEntity
import com.daboa.kamba.estoques.data.local.AuthSecurityStateEntity
import com.daboa.kamba.estoques.data.local.AuthUserEntity
import com.daboa.kamba.estoques.data.local.CategoryEntity
import com.daboa.kamba.estoques.data.local.SectorEntity
import com.daboa.kamba.estoques.data.local.ProductEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupSnapshotExporterInstrumentedTest {
    private lateinit var database: AppDatabase

    @Before
    fun setUp() {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun capture_includesAllCurrentBackupEntitiesAndExcludesDeviceSecurityState() = runBlocking {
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
        database.authAuditEventDao().insert(
            AuthAuditEventEntity(
                eventType = "LOGIN",
                userId = "admin-1",
                occurredAtUtcMillis = 30,
                resultCode = "SUCCESS"
            )
        )
        database.authSecurityStateDao().saveState(
            AuthSecurityStateEntity(
                failedAttempts = 4,
                windowStartedAtUtcMillis = 10,
                blockedUntilUtcMillis = 99,
                lastObservedTimeUtcMillis = 30
            )
        )
        database.categoryDao().insert(
            CategoryEntity(
                id = "category-1",
                name = "Bebidas",
                nameNormalized = "bebidas",
                isActive = false,
                createdAtUtcMillis = 11,
                updatedAtUtcMillis = 22
            )
        )
        database.sectorDao().insert(
            SectorEntity(
                id = "sector-1",
                name = "Armazém",
                nameNormalized = "armazem",
                isActive = true,
                createdAtUtcMillis = 12,
                updatedAtUtcMillis = 23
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
                createdAtUtcMillis = 13,
                updatedAtUtcMillis = 24
            )
        )

        val snapshot = BackupSnapshotExporter(
            database = database,
            nowUtcMillis = { 1234L },
            newBackupId = { "backup-fixed" }
        ).capture()

        assertEquals("backup-fixed", snapshot.backupId)
        assertEquals(1234L, snapshot.createdAtUtcMillis)
        assertEquals(listOf("admin-1"), snapshot.users.map { it.id })
        assertEquals(listOf("LOGIN"), snapshot.auditEvents.map { it.eventType })
        assertEquals(listOf("category-1"), snapshot.categories.map { it.id })
        assertEquals(listOf("sector-1"), snapshot.sectors.map { it.id })
        assertEquals(listOf("product-1"), snapshot.products.map { it.id })
        assertFalse(snapshot.users.single().passwordHash.contentEquals(byteArrayOf()))

        assertEquals(1, database.authUserDao().listAllForBackup().size)
        assertEquals(1, database.categoryDao().listAllForBackup().size)
        assertEquals(1, database.sectorDao().listAllForBackup().size)
        assertEquals(1, database.productDao().listAllForBackup().size)
    }
}
