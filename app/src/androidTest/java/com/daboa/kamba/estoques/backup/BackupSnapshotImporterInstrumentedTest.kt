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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupSnapshotImporterInstrumentedTest {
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
    fun restore_replacesManagedTablesAndPreservesDeviceSecurityState() = runBlocking {
        seedCurrentDatabase()
        val snapshot = validSnapshot()
        BackupSnapshotImporter(database).restore(snapshot)

        assertEquals(listOf("restored-admin"), database.authUserDao().listAllForBackup().map { it.id })
        assertEquals(listOf(42L), database.authAuditEventDao().listAllForBackup().map { it.id })
        assertEquals(listOf("restored-category"), database.categoryDao().listAllForBackup().map { it.id })
        assertEquals(listOf("restored-sector"), database.sectorDao().listAllForBackup().map { it.id })
        val securityState = database.authSecurityStateDao().getState()
        assertNotNull(securityState)
        assertEquals(3, securityState!!.failedAttempts)
        assertEquals(77L, securityState.blockedUntilUtcMillis)
    }

    @Test
    fun restore_rollsBackAllDeletesWhenAnyInsertFails() = runBlocking {
        seedCurrentDatabase()
        database.openHelper.writableDatabase.execSQL(
            """
            CREATE TRIGGER fail_backup_restore_category
            BEFORE INSERT ON stock_categories
            WHEN NEW.id = 'force-failure'
            BEGIN
                SELECT RAISE(ABORT, 'injected restore failure');
            END
            """.trimIndent()
        )
        val snapshot = validSnapshot().copy(
            categories = listOf(
                validSnapshot().categories.single().copy(id = "force-failure")
            )
        )

        assertThrows(Exception::class.java) {
            runBlocking { BackupSnapshotImporter(database).restore(snapshot) }
        }

        assertEquals(listOf("existing-admin"), database.authUserDao().listAllForBackup().map { it.id })
        assertEquals(listOf("existing-category"), database.categoryDao().listAllForBackup().map { it.id })
        assertEquals(listOf("existing-sector"), database.sectorDao().listAllForBackup().map { it.id })
        assertEquals(listOf(1L), database.authAuditEventDao().listAllForBackup().map { it.id })
    }

    private suspend fun seedCurrentDatabase() {
        database.authUserDao().insertUser(
            AuthUserEntity(
                id = "existing-admin",
                displayName = "Admin antigo",
                loginNormalized = "oldadmin",
                passwordHash = byteArrayOf(1, 2),
                passwordSalt = byteArrayOf(3, 4),
                passwordScheme = "PBKDF2-HMAC-SHA256",
                passwordCost = 120_000,
                isActive = true,
                isInitialAdmin = true,
                createdAtUtcMillis = 1,
                updatedAtUtcMillis = 1
            )
        )
        database.authAuditEventDao().insert(
            AuthAuditEventEntity(
                id = 1,
                eventType = "OLD_EVENT",
                userId = "existing-admin",
                occurredAtUtcMillis = 2,
                resultCode = "SUCCESS"
            )
        )
        database.authSecurityStateDao().saveState(
            AuthSecurityStateEntity(
                failedAttempts = 3,
                windowStartedAtUtcMillis = 10,
                blockedUntilUtcMillis = 77,
                lastObservedTimeUtcMillis = 20
            )
        )
        database.categoryDao().insert(
            CategoryEntity("existing-category", "Antiga", "antiga", true, 1, 1)
        )
        database.sectorDao().insert(
            SectorEntity("existing-sector", "Antigo", "antigo", true, 1, 1)
        )
    }

    private fun validSnapshot() = BackupSnapshotCodec.Snapshot(
        backupId = "restore-test",
        createdAtUtcMillis = 100,
        users = listOf(
            BackupSnapshotCodec.UserRecord(
                id = "restored-admin",
                displayName = "Administrador restaurado",
                loginNormalized = "restoredadmin",
                passwordHash = byteArrayOf(5, 6),
                passwordSalt = byteArrayOf(7, 8),
                passwordScheme = "PBKDF2-HMAC-SHA256",
                passwordCost = 120_000,
                isActive = true,
                isInitialAdmin = true,
                createdAtUtcMillis = 10,
                updatedAtUtcMillis = 20
            )
        ),
        auditEvents = listOf(
            BackupSnapshotCodec.AuditRecord(42, "RESTORE_TEST", "restored-admin", 30, "SUCCESS")
        ),
        categories = listOf(
            BackupSnapshotCodec.CategoryRecord("restored-category", "Bebidas", "bebidas", true, 10, 20)
        ),
        sectors = listOf(
            BackupSnapshotCodec.SectorRecord("restored-sector", "Armazém", "armazem", true, 10, 20)
        )
    )
}
