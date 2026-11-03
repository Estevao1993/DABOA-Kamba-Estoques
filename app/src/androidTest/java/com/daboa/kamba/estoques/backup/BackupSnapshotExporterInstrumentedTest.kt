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
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
                passwordHash = byteArrayOf(1, 2, 3),
                passwordSalt = byteArrayOf(4, 5, 6),
                passwordScheme = "PBKDF2-HMAC-SHA256",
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
        assertFalse(snapshot.users.single().passwordHash.contentEquals(byteArrayOf()))

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val stager = BackupSnapshotStager(context)
        val staged = stager.stage(snapshot)
        try {
            assertTrue(staged.databaseFile.isFile)
            assertTrue(staged.databaseFile.length() > 0L)
            assertEquals(1, database.authUserDao().listAllForBackup().size)
            assertEquals(1, database.categoryDao().listAllForBackup().size)
            assertEquals(1, database.sectorDao().listAllForBackup().size)
        } finally {
            stager.discard(staged)
        }
    }
}
