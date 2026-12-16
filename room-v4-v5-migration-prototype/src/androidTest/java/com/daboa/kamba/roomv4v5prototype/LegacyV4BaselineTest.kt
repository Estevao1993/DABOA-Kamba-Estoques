package com.daboa.kamba.roomv4v5prototype

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegacyV4BaselineTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun emptyV4DatabaseOpensAndPassesIntegrityChecks() {
        val name = "legacy-v4-empty.db"
        LegacyV4SqliteFixture.create(context, name, populated = false)
        try {
            assertIndependentFixtureSurvivesRoomReopens(name)
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun populatedV4FixturePreservesLegacyRowsAndAuthenticationBlobsOnReopen() {
        val name = "legacy-v4-populated.db"
        LegacyV4SqliteFixture.create(context, name, populated = true)
        try {
            assertIndependentFixtureSurvivesRoomReopens(name)
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun v4SchemaConstraintsAndAutoincrementMatchTheVersionedSchema() {
        val name = "legacy-v4-constraints.db"
        LegacyV4SqliteFixture.create(context, name, populated = false)
        val db = LegacyV4SqliteFixture.open(context, name)
        try {
            val schema = LegacyV4SqliteFixture.readSchema(context)
            LegacyV4Snapshot.assertMatchesSchema(db, schema)

            val autoIncrementTables = schema.getJSONObject("database").getJSONArray("entities")
                .let { entities ->
                    (0 until entities.length()).mapNotNull { index ->
                        val entity = entities.getJSONObject(index)
                        if (entity.getJSONObject("primaryKey").getBoolean("autoGenerate")) entity.getString("tableName") else null
                    }
                }
            assertEquals("only the exported AUTOINCREMENT table", listOf("auth_audit_events"), autoIncrementTables)

            db.execSQL("INSERT INTO auth_users VALUES(?,?,?,?,?,?,?,?,?,?,?)", userArgs("user-a", "login-a"))
            assertConstraintViolation("auth_users primary key") {
                db.execSQL("INSERT INTO auth_users VALUES(?,?,?,?,?,?,?,?,?,?,?)", userArgs("user-a", "login-b"))
            }
            assertConstraintViolation("auth_users unique login_normalized") {
                db.execSQL("INSERT INTO auth_users VALUES(?,?,?,?,?,?,?,?,?,?,?)", userArgs("user-b", "login-a"))
            }
            assertConstraintViolation("auth_users NOT NULL") {
                db.execSQL(
                    "INSERT INTO auth_users VALUES(?,?,?,?,?,?,?,?,?,?,?)",
                    arrayOf<Any?>("user-null", "Nome", "login-null", null, byteArrayOf(1), "TEST", 1, 1, 0, 1L, 1L)
                )
            }

            db.execSQL("INSERT INTO auth_security_state VALUES(1,1,1,NULL,1)")
            assertConstraintViolation("auth_security_state primary key") {
                db.execSQL("INSERT INTO auth_security_state VALUES(1,2,2,3,4)")
            }

            db.execSQL("INSERT INTO stock_categories VALUES('cat-a','Categoria A','categoria-a',1,1,1)")
            assertConstraintViolation("stock_categories primary key") {
                db.execSQL("INSERT INTO stock_categories VALUES('cat-a','Categoria B','categoria-b',1,2,2)")
            }
            assertConstraintViolation("stock_categories unique name_normalized") {
                db.execSQL("INSERT INTO stock_categories VALUES('cat-b','Categoria B','categoria-a',1,1,1)")
            }
            db.execSQL("INSERT INTO stock_sectors VALUES('sec-a','Setor A','setor-a',1,1,1)")
            assertConstraintViolation("stock_sectors primary key") {
                db.execSQL("INSERT INTO stock_sectors VALUES('sec-a','Setor B','setor-b',1,2,2)")
            }
            assertConstraintViolation("stock_sectors unique name_normalized") {
                db.execSQL("INSERT INTO stock_sectors VALUES('sec-b','Setor B','setor-a',1,1,1)")
            }
            assertConstraintViolation("stock_products foreign key") {
                db.execSQL(
                    "INSERT INTO stock_products VALUES('prod-invalid','Produto','produto',NULL,NULL,'missing-category','un','CONTAVEL',1,1,1)"
                )
            }
            db.execSQL("INSERT INTO stock_products VALUES('prod-a','Produto A','produto-a','code-a','code-a','cat-a','un','CONTAVEL',1,1,1)")
            assertConstraintViolation("stock_products primary key") {
                db.execSQL("INSERT INTO stock_products VALUES('prod-a','Produto B','produto-b','code-b','code-b','cat-a','un','CONTAVEL',1,2,2)")
            }
            assertConstraintViolation("stock_products unique code_normalized") {
                db.execSQL("INSERT INTO stock_products VALUES('prod-b','Produto B','produto-b','code-b','code-a','cat-a','un','CONTAVEL',1,1,1)")
            }
            assertConstraintViolation("stock_products ON DELETE RESTRICT") {
                db.execSQL("DELETE FROM stock_categories WHERE id='cat-a'")
            }
            assertConstraintViolation("stock_products ON UPDATE RESTRICT") {
                db.execSQL("UPDATE stock_categories SET id='cat-renamed' WHERE id='cat-a'")
            }

            db.execSQL("INSERT INTO auth_audit_events VALUES(500,'TEST',NULL,1,'OK')")
            assertConstraintViolation("auth_audit_events primary key") {
                db.execSQL("INSERT INTO auth_audit_events VALUES(500,'DUPLICATE',NULL,2,'FAIL')")
            }
            val firstId = scalarLong(db, "SELECT id FROM auth_audit_events")
            db.execSQL("DELETE FROM auth_audit_events WHERE id=?", arrayOf<Any?>(firstId))
            db.execSQL("INSERT INTO auth_audit_events(event_type,user_id,occurred_at_utc_millis,result_code) VALUES('TEST',NULL,2,'OK')")
            val nextId = scalarLong(db, "SELECT id FROM auth_audit_events")
            assertTrue("AUTOINCREMENT must advance beyond a deleted row id", nextId > firstId)
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    private fun assertIndependentFixtureSurvivesRoomReopens(name: String) {
        val schema = LegacyV4SqliteFixture.readSchema(context)
        val independent = LegacyV4SqliteFixture.open(context, name)
        val initial: DatabaseSnapshot
        try {
            LegacyV4Snapshot.assertMatchesSchema(independent, schema)
            assertIntegrity(independent)
            initial = LegacyV4Snapshot.capture(independent)
        } finally {
            independent.close()
        }

        val firstOpen = openRoom(name)
        try {
            verifyRoomDatabase(firstOpen, schema)
            LegacyV4Snapshot.assertSameDataAndStructure(initial, LegacyV4Snapshot.capture(firstOpen), "initial Room open")
        } finally {
            firstOpen.close()
        }

        for (reopen in 1..2) {
            val db = openRoom(name)
            try {
                verifyRoomDatabase(db, schema)
                LegacyV4Snapshot.assertSameDataAndStructure(initial, LegacyV4Snapshot.capture(db), "Room reopen $reopen")
            } finally {
                db.close()
            }
        }
    }

    private fun openRoom(name: String) =
        Room.databaseBuilder(context, LegacyV4Database::class.java, name).build().also {
            it.openHelper.writableDatabase
        }

    private fun verifyRoomDatabase(db: LegacyV4Database, schema: JSONObject) {
        val sql = db.openHelper.writableDatabase
        LegacyV4Snapshot.assertMatchesSchema(sql, schema)
        assertIntegrity(sql)
        val identityHash = sql.query("SELECT identity_hash FROM room_master_table WHERE id=42").use {
            assertTrue("Room identity hash row must exist", it.moveToFirst())
            it.getString(0)
        }
        assertEquals("Room's v4 identity hash", LegacyV4SqliteFixture.IDENTITY_HASH, identityHash)
    }

    private fun assertIntegrity(db: SQLiteDatabase) {
        val integrity = db.rawQuery("PRAGMA integrity_check", null).use {
            assertTrue("integrity_check must return a result", it.moveToFirst())
            it.getString(0)
        }
        assertEquals("SQLite integrity_check", "ok", integrity)
        assertEquals("SQLite foreign_key_check", 0, db.rawQuery("PRAGMA foreign_key_check", null).use { it.count })
    }

    private fun assertConstraintViolation(property: String, operation: () -> Unit) {
        try {
            operation()
            fail("Expected SQLite to reject $property")
        } catch (_: SQLiteConstraintException) {
        }
    }

    private fun userArgs(id: String, login: String): Array<Any?> =
        arrayOf(id, "Nome", login, byteArrayOf(1, 2), byteArrayOf(3, 4), "TEST", 10, 1, 0, 1L, 2L)

    private fun scalarLong(db: SQLiteDatabase, query: String): Long =
        db.rawQuery(query, null).use { assertTrue("Expected one row for $query", it.moveToFirst()); it.getLong(0) }
}
