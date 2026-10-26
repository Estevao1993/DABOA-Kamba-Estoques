package com.daboa.kamba.estoques.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
abstract class AppDatabase : RoomDatabase() {
    abstract fun authUserDao(): AuthUserDao
    abstract fun authAuditEventDao(): AuthAuditEventDao
    abstract fun authSecurityStateDao(): AuthSecurityStateDao
    abstract fun categoryDao(): CategoryDao
    abstract fun sectorDao(): SectorDao
    abstract fun productDao(): ProductDao

    companion object {
        internal val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS stock_categories (
                        id TEXT NOT NULL,
                        name TEXT NOT NULL,
                        name_normalized TEXT NOT NULL,
                        is_active INTEGER NOT NULL,
                        created_at_utc_millis INTEGER NOT NULL,
                        updated_at_utc_millis INTEGER NOT NULL,
                        PRIMARY KEY(id)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_stock_categories_name_normalized " +
                        "ON stock_categories(name_normalized)"
                )
            }
        }

        internal val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS stock_sectors (
                        id TEXT NOT NULL,
                        name TEXT NOT NULL,
                        name_normalized TEXT NOT NULL,
                        is_active INTEGER NOT NULL,
                        created_at_utc_millis INTEGER NOT NULL,
                        updated_at_utc_millis INTEGER NOT NULL,
                        PRIMARY KEY(id)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_stock_sectors_name_normalized " +
                        "ON stock_sectors(name_normalized)"
                )
            }
        }


        internal val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS stock_products (
                        id TEXT NOT NULL,
                        name TEXT NOT NULL,
                        name_normalized TEXT NOT NULL,
                        code TEXT,
                        code_normalized TEXT,
                        category_id TEXT NOT NULL,
                        base_unit TEXT NOT NULL,
                        quantity_type TEXT NOT NULL,
                        is_active INTEGER NOT NULL,
                        created_at_utc_millis INTEGER NOT NULL,
                        updated_at_utc_millis INTEGER NOT NULL,
                        PRIMARY KEY(id),
                        FOREIGN KEY(category_id) REFERENCES stock_categories(id) ON UPDATE RESTRICT ON DELETE RESTRICT
                    )
                    """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_stock_products_category_id ON stock_products(category_id)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_stock_products_name_normalized ON stock_products(name_normalized)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_stock_products_code_normalized ON stock_products(code_normalized)")
            }
        }

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "daboa_kamba_estoques.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { instance = it }
            }
    }
}
