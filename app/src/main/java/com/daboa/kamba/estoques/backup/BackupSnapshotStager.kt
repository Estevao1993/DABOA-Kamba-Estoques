package com.daboa.kamba.estoques.backup

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import com.daboa.kamba.estoques.data.local.AppDatabase
import com.daboa.kamba.estoques.data.local.AuthAuditEventEntity
import com.daboa.kamba.estoques.data.local.AuthUserEntity
import com.daboa.kamba.estoques.data.local.CategoryEntity
import com.daboa.kamba.estoques.data.local.SectorEntity
import java.io.File
import java.util.UUID

/**
 * Builds and verifies a complete isolated Room database. It never opens or replaces
 * the active database; a separate, crash-safe installation coordinator owns that step.
 */
class BackupSnapshotStager(
    private val context: Context,
    private val newStagingId: () -> String = { UUID.randomUUID().toString() }
) {
    data class StagedDatabase internal constructor(
        val databaseName: String,
        val databaseFile: File
    )

    suspend fun stage(snapshot: BackupSnapshotCodec.Snapshot): StagedDatabase {
        BackupSnapshotCodec.validate(snapshot)
        val databaseName = "daboa_restore_stage_${newStagingId()}.db"
        val databaseFile = context.getDatabasePath(databaseName)
        databaseFile.parentFile?.let { check(it.exists() || it.mkdirs()) }

        val staging = Room.databaseBuilder(context, AppDatabase::class.java, databaseName)
            .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
            .build()

        try {
            staging.withTransaction {
                snapshot.users.forEach {
                    staging.authUserDao().insertUser(
                        AuthUserEntity(
                            id = it.id,
                            displayName = it.displayName,
                            loginNormalized = it.loginNormalized,
                            passwordHash = it.passwordHash.copyOf(),
                            passwordSalt = it.passwordSalt.copyOf(),
                            passwordScheme = it.passwordScheme,
                            passwordCost = it.passwordCost,
                            isActive = it.isActive,
                            isInitialAdmin = it.isInitialAdmin,
                            createdAtUtcMillis = it.createdAtUtcMillis,
                            updatedAtUtcMillis = it.updatedAtUtcMillis
                        )
                    )
                }
                snapshot.auditEvents.forEach {
                    staging.authAuditEventDao().insert(
                        AuthAuditEventEntity(
                            id = it.id,
                            eventType = it.eventType,
                            userId = it.userId,
                            occurredAtUtcMillis = it.occurredAtUtcMillis,
                            resultCode = it.resultCode
                        )
                    )
                }
                snapshot.categories.forEach {
                    staging.categoryDao().insert(
                        CategoryEntity(
                            id = it.id,
                            name = it.name,
                            nameNormalized = it.nameNormalized,
                            isActive = it.isActive,
                            createdAtUtcMillis = it.createdAtUtcMillis,
                            updatedAtUtcMillis = it.updatedAtUtcMillis
                        )
                    )
                }
                snapshot.sectors.forEach {
                    staging.sectorDao().insert(
                        SectorEntity(
                            id = it.id,
                            name = it.name,
                            nameNormalized = it.nameNormalized,
                            isActive = it.isActive,
                            createdAtUtcMillis = it.createdAtUtcMillis,
                            updatedAtUtcMillis = it.updatedAtUtcMillis
                        )
                    )
                }
            }

            verifyDatabase(staging, snapshot)
            staging.close()
            check(databaseFile.isFile && databaseFile.length() > 0L) {
                "Staging database file was not materialized"
            }
            return StagedDatabase(databaseName, databaseFile)
        } catch (failure: Throwable) {
            staging.close()
            deleteDatabaseFiles(databaseName)
            throw failure
        }
    }

    fun discard(staged: StagedDatabase) {
        deleteDatabaseFiles(staged.databaseName)
    }

    private suspend fun verifyDatabase(
        database: AppDatabase,
        expected: BackupSnapshotCodec.Snapshot
    ) {
        check(database.authUserDao().listAllForBackup().size == expected.users.size)
        check(database.authAuditEventDao().listAllForBackup().size == expected.auditEvents.size)
        check(database.categoryDao().listAllForBackup().size == expected.categories.size)
        check(database.sectorDao().listAllForBackup().size == expected.sectors.size)

        val integrity = database.openHelper.writableDatabase.query("PRAGMA integrity_check")
        integrity.use {
            check(it.moveToFirst() && it.getString(0) == "ok") { "SQLite integrity check failed" }
        }
        val foreignKeys = database.openHelper.writableDatabase.query("PRAGMA foreign_key_check")
        foreignKeys.use {
            check(!it.moveToFirst()) { "SQLite foreign key check failed" }
        }
    }

    private fun deleteDatabaseFiles(name: String) {
        context.deleteDatabase(name)
        val base = context.getDatabasePath(name)
        File(base.path + "-wal").delete()
        File(base.path + "-shm").delete()
        File(base.path + "-journal").delete()
    }
}
