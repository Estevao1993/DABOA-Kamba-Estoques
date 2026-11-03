package com.daboa.kamba.estoques.backup

import androidx.room.Database
import androidx.room.Entity
import com.daboa.kamba.estoques.data.local.AppDatabase
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupSnapshotEntityCoverageTest {
    @Test
    fun everyRoomEntityIsExplicitlyIncludedOrExcludedFromBackup() {
        val database = AppDatabase::class.java.getAnnotation(Database::class.java)
        val persistedTables = database.entities
            .map { entityClass -> entityClass.java.getAnnotation(Entity::class.java).tableName }
            .toSet()

        val includedInSnapshot = setOf(
            "auth_users",
            "auth_audit_events",
            "stock_categories",
            "stock_sectors"
        )
        val intentionallyExcluded = setOf("auth_security_state")

        assertEquals(
            "Every Room table must be classified for backup or explicit exclusion",
            persistedTables,
            includedInSnapshot + intentionallyExcluded
        )
    }
}
