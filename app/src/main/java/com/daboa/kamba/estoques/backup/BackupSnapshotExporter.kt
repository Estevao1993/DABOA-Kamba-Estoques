package com.daboa.kamba.estoques.backup

import androidx.room.withTransaction
import com.daboa.kamba.estoques.data.local.AppDatabase
import java.util.UUID

/**
 * Captures the currently implemented Room entities in one read transaction.
 * The caller must pass the returned snapshot only to the encrypted backup pipeline.
 */
class BackupSnapshotExporter internal constructor(
    private val database: AppDatabase,
    private val nowUtcMillis: () -> Long = System::currentTimeMillis,
    private val newBackupId: () -> String = { UUID.randomUUID().toString() },
    private val afterUsersCopied: (List<BackupSnapshotCodec.UserRecord>) -> Unit = {}
) {
    suspend fun capture(): BackupSnapshotCodec.Snapshot = database.withTransaction {
        var users: List<BackupSnapshotCodec.UserRecord> = emptyList()
        var ownershipTransferred = false
        try {
            users = database.authUserDao().listAllForBackup().map {
                BackupSnapshotCodec.UserRecord(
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
            afterUsersCopied(users)

            val auditEvents = database.authAuditEventDao().listAllForBackup().map {
                BackupSnapshotCodec.AuditRecord(
                    id = it.id,
                    eventType = it.eventType,
                    userId = it.userId,
                    occurredAtUtcMillis = it.occurredAtUtcMillis,
                    resultCode = it.resultCode
                )
            }
            val categories = database.categoryDao().listAllForBackup().map {
                BackupSnapshotCodec.CategoryRecord(
                    id = it.id,
                    name = it.name,
                    nameNormalized = it.nameNormalized,
                    isActive = it.isActive,
                    createdAtUtcMillis = it.createdAtUtcMillis,
                    updatedAtUtcMillis = it.updatedAtUtcMillis
                )
            }
            val sectors = database.sectorDao().listAllForBackup().map {
                BackupSnapshotCodec.SectorRecord(
                    id = it.id,
                    name = it.name,
                    nameNormalized = it.nameNormalized,
                    isActive = it.isActive,
                    createdAtUtcMillis = it.createdAtUtcMillis,
                    updatedAtUtcMillis = it.updatedAtUtcMillis
                )
            }
            val products = database.productDao().listAllForBackup().map {
                BackupSnapshotCodec.ProductRecord(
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

            val snapshot = BackupSnapshotCodec.Snapshot(
                backupId = newBackupId(),
                createdAtUtcMillis = nowUtcMillis(),
                users = users,
                auditEvents = auditEvents,
                categories = categories,
                sectors = sectors,
                products = products
            )
            ownershipTransferred = true
            snapshot
        } finally {
            if (!ownershipTransferred) {
                users.forEach {
                    it.passwordHash.fill(0)
                    it.passwordSalt.fill(0)
                }
            }
        }
    }
}
