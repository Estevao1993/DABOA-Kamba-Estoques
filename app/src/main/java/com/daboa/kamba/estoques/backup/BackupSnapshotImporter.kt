package com.daboa.kamba.estoques.backup

import androidx.room.withTransaction
import com.daboa.kamba.estoques.data.local.AppDatabase
import com.daboa.kamba.estoques.data.local.AuthAuditEventEntity
import com.daboa.kamba.estoques.data.local.AuthUserEntity
import com.daboa.kamba.estoques.data.local.CategoryEntity
import com.daboa.kamba.estoques.data.local.SectorEntity
import com.daboa.kamba.estoques.data.local.ProductEntity

/**
 * Replaces backup-managed rows inside one Room/SQLite transaction.
 *
 * SQLite's transaction journal/WAL is the rollback mechanism: if the process is
 * interrupted before commit, recovery restores the previous complete table set.
 * Device-local auth_security_state is intentionally preserved.
 */
class BackupSnapshotImporter(private val database: AppDatabase) {

    suspend fun restore(snapshot: BackupSnapshotCodec.Snapshot) {
        restoreInternal(snapshot, {}, {})
    }

    internal suspend fun restoreWithFailureInjection(
        snapshot: BackupSnapshotCodec.Snapshot,
        beforeCommit: suspend () -> Unit
    ) {
        restoreInternal(snapshot, {}, beforeCommit)
    }

    internal suspend fun restoreWithMappingFailureInjection(
        snapshot: BackupSnapshotCodec.Snapshot,
        afterUsersMapped: (List<AuthUserEntity>) -> Unit
    ) {
        restoreInternal(snapshot, afterUsersMapped, {})
    }

    private suspend fun restoreInternal(
        snapshot: BackupSnapshotCodec.Snapshot,
        afterUsersMapped: (List<AuthUserEntity>) -> Unit,
        beforeCommit: suspend () -> Unit
    ) {
        var users: List<AuthUserEntity> = emptyList()
        try {
            BackupSnapshotCodec.validate(snapshot)
            require(snapshot.users.any { it.isActive && it.isInitialAdmin }) {
                "Backup must contain an active initial administrator"
            }

            users = snapshot.users.map {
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
            }
            afterUsersMapped(users)

            val events = snapshot.auditEvents.map {
                AuthAuditEventEntity(
                    id = it.id,
                    eventType = it.eventType,
                    userId = it.userId,
                    occurredAtUtcMillis = it.occurredAtUtcMillis,
                    resultCode = it.resultCode
                )
            }
            val categories = snapshot.categories.map {
                CategoryEntity(
                    id = it.id,
                    name = it.name,
                    nameNormalized = it.nameNormalized,
                    isActive = it.isActive,
                    createdAtUtcMillis = it.createdAtUtcMillis,
                    updatedAtUtcMillis = it.updatedAtUtcMillis
                )
            }
            val sectors = snapshot.sectors.map {
                SectorEntity(
                    id = it.id,
                    name = it.name,
                    nameNormalized = it.nameNormalized,
                    isActive = it.isActive,
                    createdAtUtcMillis = it.createdAtUtcMillis,
                    updatedAtUtcMillis = it.updatedAtUtcMillis
                )
            }
            val products = snapshot.products.map {
                ProductEntity(
                    id = it.id,
                    name = it.name,
                    nameNormalized = it.nameNormalized,
                    code = it.code,
                    codeNormalized = it.codeNormalized,
                    categoryId = it.categoryId,
                    baseUnit = it.baseUnit,
                    quantityType = it.quantityType,
                    isActive = it.isActive,
                    createdAtUtcMillis = it.createdAtUtcMillis,
                    updatedAtUtcMillis = it.updatedAtUtcMillis
                )
            }

            database.withTransaction {
                database.authAuditEventDao().deleteAllForRestore()
                database.productDao().deleteAllForRestore()
                database.categoryDao().deleteAllForRestore()
                database.sectorDao().deleteAllForRestore()
                database.authUserDao().deleteAllForRestore()

                database.authUserDao().insertAllForRestore(users)
                database.authAuditEventDao().insertAllForRestore(events)
                database.categoryDao().insertAllForRestore(categories)
                database.sectorDao().insertAllForRestore(sectors)
                database.productDao().insertAllForRestore(products)

                verifyRestoredRows(snapshot)
                beforeCommit()
            }
        } finally {
            users.forEach {
                it.passwordHash.fill(0)
                it.passwordSalt.fill(0)
            }
        }
    }

    private suspend fun verifyRestoredRows(expected: BackupSnapshotCodec.Snapshot) {
        val users = database.authUserDao().listAllForBackup()
        val events = database.authAuditEventDao().listAllForBackup()
        val categories = database.categoryDao().listAllForBackup()
        val sectors = database.sectorDao().listAllForBackup()
        val products = database.productDao().listAllForBackup()

        check(users.size == expected.users.size)
        expected.users.forEach { item ->
            val actual = users.singleOrNull { it.id == item.id }
                ?: error("Restored user is missing")
            check(actual.displayName == item.displayName)
            check(actual.loginNormalized == item.loginNormalized)
            check(actual.passwordHash.contentEquals(item.passwordHash))
            check(actual.passwordSalt.contentEquals(item.passwordSalt))
            check(actual.passwordScheme == item.passwordScheme && actual.passwordCost == item.passwordCost)
            check(actual.isActive == item.isActive && actual.isInitialAdmin == item.isInitialAdmin)
            check(actual.createdAtUtcMillis == item.createdAtUtcMillis)
            check(actual.updatedAtUtcMillis == item.updatedAtUtcMillis)
        }

        check(events.size == expected.auditEvents.size)
        expected.auditEvents.forEach { item ->
            val actual = events.singleOrNull { it.id == item.id }
                ?: error("Restored audit event is missing")
            check(actual.eventType == item.eventType && actual.userId == item.userId)
            check(actual.occurredAtUtcMillis == item.occurredAtUtcMillis)
            check(actual.resultCode == item.resultCode)
        }

        check(categories.size == expected.categories.size)
        expected.categories.forEach { item ->
            val actual = categories.singleOrNull { it.id == item.id }
                ?: error("Restored category is missing")
            check(actual.name == item.name && actual.nameNormalized == item.nameNormalized)
            check(actual.isActive == item.isActive)
            check(actual.createdAtUtcMillis == item.createdAtUtcMillis)
            check(actual.updatedAtUtcMillis == item.updatedAtUtcMillis)
        }

        check(sectors.size == expected.sectors.size)
        expected.sectors.forEach { item ->
            val actual = sectors.singleOrNull { it.id == item.id }
                ?: error("Restored sector is missing")
            check(actual.name == item.name && actual.nameNormalized == item.nameNormalized)
            check(actual.isActive == item.isActive)
            check(actual.createdAtUtcMillis == item.createdAtUtcMillis)
            check(actual.updatedAtUtcMillis == item.updatedAtUtcMillis)
        }

        check(products.size == expected.products.size)
        expected.products.forEach { item ->
            val actual = products.singleOrNull { it.id == item.id }
                ?: error("Restored product is missing")
            check(actual.name == item.name && actual.nameNormalized == item.nameNormalized)
            check(actual.code == item.code && actual.codeNormalized == item.codeNormalized)
            check(actual.categoryId == item.categoryId)
            check(actual.baseUnit == item.baseUnit && actual.quantityType == item.quantityType)
            check(actual.isActive == item.isActive)
            check(actual.createdAtUtcMillis == item.createdAtUtcMillis)
            check(actual.updatedAtUtcMillis == item.updatedAtUtcMillis)
        }

        val integrity = database.openHelper.writableDatabase.query("PRAGMA integrity_check")
        integrity.use {
            check(it.moveToFirst() && it.getString(0) == "ok") { "SQLite integrity check failed during restore" }
        }
        val foreignKeys = database.openHelper.writableDatabase.query("PRAGMA foreign_key_check")
        foreignKeys.use {
            check(!it.moveToFirst()) { "SQLite foreign key check failed during restore" }
        }
    }
}
