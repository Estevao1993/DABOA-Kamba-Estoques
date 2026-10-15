package com.daboa.kamba.estoques.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AuthUserEntity::class,
        AuthAuditEventEntity::class,
        AuthSecurityStateEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun authUserDao(): AuthUserDao
    abstract fun authAuditEventDao(): AuthAuditEventDao
    abstract fun authSecurityStateDao(): AuthSecurityStateDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "daboa_kamba_estoques.db"
                ).build().also { instance = it }
            }
    }
}
