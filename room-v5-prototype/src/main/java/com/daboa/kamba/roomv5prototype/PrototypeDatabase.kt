package com.daboa.kamba.roomv5prototype

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabase.Callback
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PrototypeProductEntity::class,
        PrototypeLocationEntity::class,
        PrototypeLotEntity::class,
        PrototypeLocalBalanceEntity::class,
        PrototypeTransitAccountEntity::class,
        PrototypeTransitBalanceEntity::class,
        PrototypeMovementEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class PrototypeDatabase : RoomDatabase() {
    companion object {
        val partialIndexCallback = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                db.execSQL("DROP INDEX IF EXISTS ux_local_balance_without_lot")
                db.execSQL("DROP INDEX IF EXISTS ux_local_balance_with_lot")
                db.execSQL(
                    """
                    CREATE UNIQUE INDEX ux_local_balance_without_lot
                    ON prototype_local_balance_projection(product_id, location_id, bucket_type)
                    WHERE lot_id IS NULL
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE UNIQUE INDEX ux_local_balance_with_lot
                    ON prototype_local_balance_projection(product_id, location_id, bucket_type, lot_id)
                    WHERE lot_id IS NOT NULL
                    """.trimIndent()
                )
            }
        }
    }
}
