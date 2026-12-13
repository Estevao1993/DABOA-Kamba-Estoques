package com.daboa.kamba.roomv5prototype

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomV5SqlitePrototypeTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val databaseName = "room_v5_sqlite_prototype_test.db"

    @After
    fun cleanUp() {
        context.deleteDatabase(databaseName)
    }

    @Test
    fun partialIndexesAreInstalledAndRoomCanReopenDatabase() {
        context.deleteDatabase(databaseName)

        openDatabase().close()

        val db = openDatabase()
        val sqliteVersion = db.openHelper.readableDatabase.query("SELECT sqlite_version()")
        assertTrue(sqliteVersion.moveToFirst())
        val version = sqliteVersion.getString(0)
        sqliteVersion.close()

        val partialIndexes = db.openHelper.readableDatabase.query(
            "PRAGMA index_list('prototype_local_balance_projection')"
        )
        val partialByName = mutableMapOf<String, Int>()
        while (partialIndexes.moveToNext()) {
            val name = partialIndexes.getString(partialIndexes.getColumnIndexOrThrow("name"))
            val partialColumn = partialIndexes.getColumnIndex("partial")
            if (partialColumn >= 0) {
                partialByName[name] = partialIndexes.getInt(partialColumn)
            }
        }
        partialIndexes.close()

        assertEquals(1, partialByName["ux_local_balance_without_lot"])
        assertEquals(1, partialByName["ux_local_balance_with_lot"])

        db.close()

        // A second Room open forces schema validation against the persisted partial indexes.
        openDatabase().close()
        assertTrue("SQLite version must be reported", version.isNotBlank())
    }

    @Test
    fun partialIndexesEnforceUniquenessForNullAndNonNullLots() {
        val db = openDatabase()
        val sql = db.openHelper.writableDatabase

        sql.execSQL("INSERT INTO prototype_products(id) VALUES (?)", arrayOf("p1"))
        sql.execSQL("INSERT INTO prototype_locations(id) VALUES (?)", arrayOf("l1"))
        sql.execSQL("INSERT INTO prototype_lots(id, product_id) VALUES (?, ?)", arrayOf("lot1", "p1"))
        sql.execSQL("INSERT INTO prototype_lots(id, product_id) VALUES (?, ?)", arrayOf("lot2", "p1"))

        insertLocalBalance(sql, "b1", "p1", "l1", null)
        assertConstraint { insertLocalBalance(sql, "b2", "p1", "l1", null) }

        insertLocalBalance(sql, "b3", "p1", "l1", "lot1")
        assertConstraint { insertLocalBalance(sql, "b4", "p1", "l1", "lot1") }
        insertLocalBalance(sql, "b5", "p1", "l1", "lot2")

        db.close()
    }

    @Test
    fun nullableLedgerSequenceAllowsDraftsButConfirmedSequenceIsUnique() {
        val db = openDatabase()
        val sql = db.openHelper.writableDatabase

        sql.execSQL(
            "INSERT INTO prototype_movements(id, movement_status, ledger_sequence) VALUES (?, ?, ?)",
            arrayOf("draft1", "DRAFT", null)
        )
        sql.execSQL(
            "INSERT INTO prototype_movements(id, movement_status, ledger_sequence) VALUES (?, ?, ?)",
            arrayOf("draft2", "DRAFT", null)
        )
        sql.execSQL(
            "INSERT INTO prototype_movements(id, movement_status, ledger_sequence) VALUES (?, ?, ?)",
            arrayOf("confirmed1", "CONFIRMED", 1L)
        )
        assertConstraint {
            sql.execSQL(
                "INSERT INTO prototype_movements(id, movement_status, ledger_sequence) VALUES (?, ?, ?)",
                arrayOf("confirmed2", "CONFIRMED", 1L)
            )
        }

        db.close()
    }

    private fun openDatabase() = Room.databaseBuilder(
        context,
        PrototypeDatabase::class.java,
        databaseName
    )
        .addCallback(PrototypeDatabase.partialIndexCallback)
        .allowMainThreadQueries()
        .build()

    private fun insertLocalBalance(
        db: androidx.sqlite.db.SupportSQLiteDatabase,
        id: String,
        productId: String,
        locationId: String,
        lotId: String?
    ) {
        db.execSQL(
            """
            INSERT INTO prototype_local_balance_projection
                (id, product_id, location_id, bucket_type, lot_id, quantity_atoms, quantity_scale)
            VALUES (?, ?, ?, 'AVAILABLE', ?, 100, 0)
            """.trimIndent(),
            arrayOf(id, productId, locationId, lotId)
        )
    }

    private fun assertConstraint(block: () -> Unit) {
        var failed = false
        try {
            block()
        } catch (_: SQLiteConstraintException) {
            failed = true
        }
        assertTrue("Expected SQLite constraint violation", failed)
    }
}
