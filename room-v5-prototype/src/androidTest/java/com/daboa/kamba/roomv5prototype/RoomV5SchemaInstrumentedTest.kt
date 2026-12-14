package com.daboa.kamba.roomv5prototype

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RoomV5SchemaInstrumentedTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val databaseName = "room_v5_schema_probe.db"
    private var database: PrototypeDatabase? = null

    private fun openDatabase(): PrototypeDatabase =
        Room.databaseBuilder(context, PrototypeDatabase::class.java, databaseName)
            .addCallback(PrototypeDatabase.partialIndexCallback)
            .allowMainThreadQueries()
            .build()
            .also { database = it }

    @After
    fun tearDown() {
        database?.close()
        context.deleteDatabase(databaseName)
    }

    @Test
    fun partialUniqueIndexes_enforceNullAndNonNullLot_andRoomReopens() {
        val db = openDatabase()
        val sqlDb = db.openHelper.writableDatabase

        sqlDb.execSQL("INSERT INTO prototype_products(id) VALUES ('p1')")
        sqlDb.execSQL("INSERT INTO prototype_locations(id) VALUES ('l1')")
        sqlDb.execSQL("INSERT INTO prototype_lots(id, product_id) VALUES ('lot1', 'p1')")
        sqlDb.execSQL("INSERT INTO prototype_lots(id, product_id) VALUES ('lot2', 'p1')")

        sqlDb.execSQL(
            """
            INSERT INTO prototype_local_balance_projection
            (id, product_id, location_id, bucket_type, lot_id, quantity_atoms, quantity_scale)
            VALUES ('b1', 'p1', 'l1', 'AVAILABLE', NULL, 10, 0)
            """.trimIndent()
        )
        var nullDuplicateRejected = false
        try {
            sqlDb.execSQL(
                """
                INSERT INTO prototype_local_balance_projection
                (id, product_id, location_id, bucket_type, lot_id, quantity_atoms, quantity_scale)
                VALUES ('b2', 'p1', 'l1', 'AVAILABLE', NULL, 5, 0)
                """.trimIndent()
            )
        } catch (_: SQLiteConstraintException) {
            nullDuplicateRejected = true
        }
        assertTrue("duplicate NULL-lot bucket must be rejected", nullDuplicateRejected)

        sqlDb.execSQL(
            """
            INSERT INTO prototype_local_balance_projection
            (id, product_id, location_id, bucket_type, lot_id, quantity_atoms, quantity_scale)
            VALUES ('b3', 'p1', 'l1', 'AVAILABLE', 'lot1', 7, 0)
            """.trimIndent()
        )
        var nonNullDuplicateRejected = false
        try {
            sqlDb.execSQL(
                """
                INSERT INTO prototype_local_balance_projection
                (id, product_id, location_id, bucket_type, lot_id, quantity_atoms, quantity_scale)
                VALUES ('b4', 'p1', 'l1', 'AVAILABLE', 'lot1', 3, 0)
                """.trimIndent()
            )
        } catch (_: SQLiteConstraintException) {
            nonNullDuplicateRejected = true
        }
        assertTrue("duplicate non-NULL-lot bucket must be rejected", nonNullDuplicateRejected)

        sqlDb.execSQL(
            """
            INSERT INTO prototype_local_balance_projection
            (id, product_id, location_id, bucket_type, lot_id, quantity_atoms, quantity_scale)
            VALUES ('b5', 'p1', 'l1', 'AVAILABLE', 'lot2', 4, 0)
            """.trimIndent()
        )

        val indexSql = sqlDb.query(
            "SELECT sql FROM sqlite_master WHERE type='index' AND name='ux_local_balance_without_lot'"
        ).use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        assertNotNull(indexSql)
        assertTrue(indexSql!!.contains("WHERE lot_id IS NULL", ignoreCase = true))

        db.close()
        database = null

        // A second open forces Room's schema validation against the partial indexes.
        val reopened = openDatabase()
        val count = reopened.openHelper.writableDatabase.query(
            "SELECT COUNT(*) FROM prototype_local_balance_projection"
        ).use { cursor -> cursor.moveToFirst(); cursor.getInt(0) }
        assertEquals(3, count)
    }

    @Test
    fun transitProjection_isUniquePerTransitAccount_andForeignKeysAreEnforced() {
        val db = openDatabase()
        val sqlDb = db.openHelper.writableDatabase
        sqlDb.execSQL("INSERT INTO prototype_products(id) VALUES ('p1')")
        sqlDb.execSQL("INSERT INTO prototype_transit_accounts(id, product_id, lot_id, opened_atoms) VALUES ('ta1', 'p1', NULL, 20)")
        sqlDb.execSQL("INSERT INTO prototype_transit_balance_projection(id, transit_account_id, quantity_atoms) VALUES ('tb1', 'ta1', 20)")

        var duplicateRejected = false
        try {
            sqlDb.execSQL("INSERT INTO prototype_transit_balance_projection(id, transit_account_id, quantity_atoms) VALUES ('tb2', 'ta1', 10)")
        } catch (_: SQLiteConstraintException) {
            duplicateRejected = true
        }
        assertTrue("one projection row per transit account", duplicateRejected)

        var missingForeignKeyRejected = false
        try {
            sqlDb.execSQL("INSERT INTO prototype_transit_balance_projection(id, transit_account_id, quantity_atoms) VALUES ('tb3', 'missing', 1)")
        } catch (_: SQLiteConstraintException) {
            missingForeignKeyRejected = true
        }
        assertTrue("foreign key must reject missing transit account", missingForeignKeyRejected)
    }

    @Test
    fun nullableUniqueLedgerSequence_allowsDrafts_butRejectsDuplicateConfirmedSequence() {
        val db = openDatabase()
        val sqlDb = db.openHelper.writableDatabase
        sqlDb.execSQL("INSERT INTO prototype_movements(id, movement_status, ledger_sequence) VALUES ('draft1', 'DRAFT', NULL)")
        sqlDb.execSQL("INSERT INTO prototype_movements(id, movement_status, ledger_sequence) VALUES ('draft2', 'DRAFT', NULL)")
        sqlDb.execSQL("INSERT INTO prototype_movements(id, movement_status, ledger_sequence) VALUES ('m1', 'CONFIRMED', 1)")

        var duplicateRejected = false
        try {
            sqlDb.execSQL("INSERT INTO prototype_movements(id, movement_status, ledger_sequence) VALUES ('m2', 'CONFIRMED', 1)")
        } catch (_: SQLiteConstraintException) {
            duplicateRejected = true
        }
        assertTrue("ledger sequence must be unique", duplicateRejected)
    }

    @Test
    fun transactionRollback_doesNotLeavePartialMovement() {
        val db = openDatabase()
        val sqlDb = db.openHelper.writableDatabase
        val movementId = UUID.randomUUID().toString()
        sqlDb.beginTransaction()
        try {
            sqlDb.execSQL(
                "INSERT INTO prototype_movements(id, movement_status, ledger_sequence) VALUES (?, 'CONFIRMED', 9)",
                arrayOf(movementId)
            )
            // Simulate a later failure before the operation commits.
            throw IllegalStateException("forced rollback probe")
        } catch (_: IllegalStateException) {
            // Expected: transaction is not marked successful.
        } finally {
            sqlDb.endTransaction()
        }
        val count = sqlDb.query(
            "SELECT COUNT(*) FROM prototype_movements WHERE id = ?",
            arrayOf(movementId)
        ).use { cursor -> cursor.moveToFirst(); cursor.getInt(0) }
        assertEquals(0, count)
    }
}
