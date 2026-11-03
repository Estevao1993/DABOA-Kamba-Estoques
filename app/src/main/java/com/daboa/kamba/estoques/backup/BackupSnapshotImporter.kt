package com.daboa.kamba.estoques.backup

import androidx.room.withTransaction
import com.daboa.kamba.estoques.data.local.AppDatabase
import com.daboa.kamba.estoques.data.local.AuthAuditEventEntity
import com.daboa.kamba.estoques.data.local.AuthUserEntity
import com.daboa.kamba.estoques.data.local.CategoryEntity
import com.daboa.kamba.estoques.data.local.SectorEntity

/**
 * Replaces all backup-managed tables in one SQLite transaction.
 *
 * The encrypted envelope must already have been authenticated and decoded before
 * calling this class. Device-local auth_security_state is intentionally untouched.
 * SQLite/Room transaction rollback preserves the previous database on any failure.
 */
class BackupSnapshotImporter(private val database: AppDatabase) {

    suspend fun restore(snapshot: BackupSnapshotCodec.Snapshot) {
        BackupSnapshotCodec.validate(snapshot)
        require(snapshot.users.any { it.isActive && it.isInitialAdmin }) {
            "Backup must contain an active initial administrator"
        }

        val users = snapshot.users.map {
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

        database.withTransaction {
            database.authAuditEventDao().deleteAllForRestore()
            database.categoryDao().deleteAllForRestore()
            database.sectorDao().deleteAllForRestore()
            database.authUserDao().deleteAllForRestore()

            database.authUserDao().insertAllForRestore(users)
            database.authAuditEventDao().insertAllForRestore(events)
            database.categoryDao().insertAllForRestore(categories)
            database.sectorDao().insertAllForRestore(sectors)
        }
    }
}
