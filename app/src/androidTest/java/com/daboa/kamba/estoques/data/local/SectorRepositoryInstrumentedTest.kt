package com.daboa.kamba.estoques.data.local

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SectorRepositoryInstrumentedTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: SectorRepository

    @Before fun setUp() {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        repository = SectorRepository(database)
    }

    @After fun tearDown() { database.close() }

    @Test fun createRejectsDuplicatesIgnoringCaseAndAccents() = runBlocking {
        assertTrue(repository.create("Armazém") is SectorResult.Success)
        assertEquals(SectorResult.DuplicateName, repository.create("ARMAZEM"))
    }

    @Test fun renameAndDeactivateKeepHistoricalRecord() = runBlocking {
        val created = repository.create("Cozinha", 100L) as SectorResult.Success
        val renamed = repository.rename(created.sector.id, "Cozinha principal", 200L) as SectorResult.Success
        assertEquals("Cozinha principal", renamed.sector.name)
        val deactivated = repository.deactivate(created.sector.id, 300L) as SectorResult.Success
        assertFalse(deactivated.sector.isActive)
        assertTrue(repository.listActive().isEmpty())
        assertEquals("Cozinha principal", database.sectorDao().findById(created.sector.id)?.name)
    }

    @Test fun invalidNameDoesNotCreateRecord() = runBlocking {
        assertTrue(repository.create(" ").let { it is SectorResult.Invalid })
        assertTrue(repository.listActive().isEmpty())
    }

    @Test fun searchFindsActiveSectorByNormalizedText() = runBlocking {
        repository.create("Depósito central")
        assertEquals(1, repository.search("DEPOSITO").size)
    }

    @Test fun migrationFromVersion2CreatesSectorsAndPreservesCategories() {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        val dbName = "sector-migration-v2-test.db"
        context.deleteDatabase(dbName)

        val legacyDb = context.openOrCreateDatabase(dbName, Context.MODE_PRIVATE, null)
        createVersion2Schema(legacyDb)
        legacyDb.execSQL(
            "INSERT INTO stock_categories " +
                "(id, name, name_normalized, is_active, created_at_utc_millis, updated_at_utc_millis) " +
                "VALUES ('category-1', 'Bebidas', 'bebidas', 1, 10, 10)"
        )
        legacyDb.version = 2
        legacyDb.close()

        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(
                AppDatabaseMigrationAccess.migration1To2,
                AppDatabaseMigrationAccess.migration2To3
            )
            .build()

        try {
            val categories = migratedDb.openHelper.writableDatabase
                .query("SELECT name FROM stock_categories WHERE id = 'category-1'")
            categories.use {
                assertTrue("Existing category should survive migration", it.moveToFirst())
                assertEquals("Bebidas", it.getString(0))
            }

            val sectors = migratedDb.openHelper.writableDatabase
                .query("SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'stock_sectors'")
            sectors.use { assertTrue("Migration should create stock_sectors", it.moveToFirst()) }

            val index = migratedDb.openHelper.writableDatabase
                .query("SELECT name FROM sqlite_master WHERE type = 'index' AND name = 'index_stock_sectors_name_normalized'")
            index.use { assertTrue("Migration should create the unique normalized-name index", it.moveToFirst()) }
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    private fun createVersion2Schema(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS auth_users (
                id TEXT NOT NULL,
                display_name TEXT NOT NULL,
                login_normalized TEXT NOT NULL,
                password_hash BLOB NOT NULL,
                password_salt BLOB NOT NULL,
                password_scheme TEXT NOT NULL,
                password_cost INTEGER NOT NULL,
                is_active INTEGER NOT NULL,
                is_initial_admin INTEGER NOT NULL,
                created_at_utc_millis INTEGER NOT NULL,
                updated_at_utc_millis INTEGER NOT NULL,
                PRIMARY KEY(id)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_auth_users_login_normalized ON auth_users(login_normalized)")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS auth_audit_events (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                event_type TEXT NOT NULL,
                user_id TEXT,
                occurred_at_utc_millis INTEGER NOT NULL,
                result_code TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_auth_audit_events_occurred_at_utc_millis ON auth_audit_events(occurred_at_utc_millis)")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS auth_security_state (
                id INTEGER NOT NULL,
                failed_attempts INTEGER NOT NULL,
                window_started_at_utc_millis INTEGER NOT NULL,
                blocked_until_utc_millis INTEGER,
                last_observed_time_utc_millis INTEGER NOT NULL,
                PRIMARY KEY(id)
            )
            """.trimIndent()
        )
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
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_stock_categories_name_normalized ON stock_categories(name_normalized)")
    }
}
