package com.daboa.kamba.roomv4v5prototype

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        AuthUserEntity::class,
        AuthAuditEventEntity::class,
        AuthSecurityStateEntity::class,
        CategoryEntity::class,
        SectorEntity::class,
        ProductEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class LegacyV4Database : RoomDatabase()
