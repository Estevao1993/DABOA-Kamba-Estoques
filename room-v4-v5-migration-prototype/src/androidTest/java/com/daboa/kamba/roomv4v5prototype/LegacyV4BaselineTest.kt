package com.daboa.kamba.roomv4v5prototype

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegacyV4BaselineTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun emptyV4DatabaseOpensAndPassesIntegrityChecks() {
        val name = "legacy-v4-empty.db"
        context.deleteDatabase(name)
        val db = Room.databaseBuilder(context, LegacyV4Database::class.java, name).build()
        val sql = db.openHelper.writableDatabase
        assertEquals(4, sql.query("PRAGMA user_version").use { it.moveToFirst(); it.getInt(0) })
        assertEquals("ok", sql.query("PRAGMA integrity_check").use { it.moveToFirst(); it.getString(0) })
        assertEquals(0, sql.query("PRAGMA foreign_key_check").use { it.count })
        db.close()
        val reopened = Room.databaseBuilder(context, LegacyV4Database::class.java, name).build()
        reopened.openHelper.writableDatabase
        reopened.close()
        context.deleteDatabase(name)
    }

    @Test
    fun populatedV4FixturePreservesLegacyRowsAndAuthenticationBlobsOnReopen() {
        val name = "legacy-v4-populated.db"
        context.deleteDatabase(name)
        val db = Room.databaseBuilder(context, LegacyV4Database::class.java, name).build()
        val sql = db.openHelper.writableDatabase
        sql.execSQL("INSERT INTO auth_users VALUES(?,?,?,?,?,?,?,?,?,?,?)", arrayOf<Any>("admin-1","Administrador","admin",byteArrayOf(1,3,5,7),byteArrayOf(2,4,6,8),"PBKDF2_TEST",120000,1,1,1000L,2000L))
        sql.execSQL("INSERT INTO auth_users VALUES(?,?,?,?,?,?,?,?,?,?,?)", arrayOf<Any>("user-2","Operador","operador",byteArrayOf(9,8,7),byteArrayOf(6,5,4),"PBKDF2_TEST",120000,1,0,1100L,2100L))
        sql.execSQL("INSERT INTO auth_audit_events(event_type,user_id,occurred_at_utc_millis,result_code) VALUES(?,?,?,?)", arrayOf<Any>("LOGIN","admin-1",2200L,"SUCCESS"))
        sql.execSQL("INSERT INTO auth_audit_events(event_type,user_id,occurred_at_utc_millis,result_code) VALUES(?,?,?,?)", arrayOf<Any?>("BOOTSTRAP",null,2300L,"SYSTEM"))
        sql.execSQL("INSERT INTO auth_security_state VALUES(1,3,2400,NULL,2500)")
        sql.execSQL("INSERT INTO stock_categories VALUES('cat-1','Alimentos','alimentos',1,2600,2700)")
        sql.execSQL("INSERT INTO stock_categories VALUES('cat-2','Bebidas','bebidas',1,2601,2701)")
        sql.execSQL("INSERT INTO stock_sectors VALUES('sec-1','Armazém A','armazem a',1,2800,2900)")
        sql.execSQL("INSERT INTO stock_sectors VALUES('sec-2','Loja B','loja b',0,2801,2901)")
        sql.execSQL("INSERT INTO stock_products VALUES('prod-1','Arroz','arroz','789','789','cat-1','kg','MENSURAVEL',1,3000,3100)")
        sql.execSQL("INSERT INTO stock_products VALUES('prod-2','Caixa','caixa',NULL,NULL,'cat-2','un','CONTAVEL',1,3001,3101)")
        val hashBefore = sql.query("SELECT password_hash FROM auth_users WHERE id='admin-1'").use { it.moveToFirst(); it.getBlob(0) }
        val saltBefore = sql.query("SELECT password_salt FROM auth_users WHERE id='admin-1'").use { it.moveToFirst(); it.getBlob(0) }
        assertEquals(2, sql.query("SELECT id FROM auth_users").use { it.count })
        assertEquals(2, sql.query("SELECT id FROM auth_audit_events").use { it.count })
        assertEquals(1, sql.query("SELECT id FROM auth_security_state").use { it.count })
        assertEquals(2, sql.query("SELECT id FROM stock_categories").use { it.count })
        assertEquals(2, sql.query("SELECT id FROM stock_sectors").use { it.count })
        assertEquals(2, sql.query("SELECT id FROM stock_products").use { it.count })
        assertTrue(sql.query("PRAGMA foreign_key_check").use { it.count == 0 })
        db.close()

        val reopened = Room.databaseBuilder(context, LegacyV4Database::class.java, name).build()
        val after = reopened.openHelper.writableDatabase
        assertEquals(4, after.query("PRAGMA user_version").use { it.moveToFirst(); it.getInt(0) })
        assertEquals("ok", after.query("PRAGMA integrity_check").use { it.moveToFirst(); it.getString(0) })
        assertEquals(0, after.query("PRAGMA foreign_key_check").use { it.count })
        assertEquals(2, after.query("SELECT id FROM auth_users").use { it.count })
        assertEquals(2, after.query("SELECT id FROM auth_audit_events").use { it.count })
        assertEquals(1, after.query("SELECT id FROM auth_security_state").use { it.count })
        assertEquals(2, after.query("SELECT id FROM stock_categories").use { it.count })
        assertEquals(2, after.query("SELECT id FROM stock_sectors").use { it.count })
        assertEquals(2, after.query("SELECT id FROM stock_products").use { it.count })
        val hashAfter = after.query("SELECT password_hash FROM auth_users WHERE id='admin-1'").use { it.moveToFirst(); it.getBlob(0) }
        val saltAfter = after.query("SELECT password_salt FROM auth_users WHERE id='admin-1'").use { it.moveToFirst(); it.getBlob(0) }
        assertTrue(hashBefore.contentEquals(hashAfter))
        assertTrue(saltBefore.contentEquals(saltAfter))
        assertEquals(3, after.query("SELECT failed_attempts FROM auth_security_state WHERE id=1").use { it.moveToFirst(); it.getInt(0) })
        assertEquals(1, after.query("SELECT id FROM auth_audit_events WHERE user_id IS NULL").use { it.count })
        reopened.close()
        context.deleteDatabase(name)
    }
}
