package com.daboa.kamba.estoques.data.local

import android.content.Context
import androidx.room.Room
import android.database.sqlite.SQLiteDatabase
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

    @Test fun migrationFromVersion2CreatesSectorsAndProductsAndPreservesCategories() {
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
            .addMigrations(AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4)
            .build()

        try {
            val sqlDb = migratedDb.openHelper.writableDatabase
            val categories = sqlDb.query("SELECT name FROM stock_categories WHERE id = 'category-1'")
            categories.use {
                assertTrue("Existing category should survive migration", it.moveToFirst())
                assertEquals("Bebidas", it.getString(0))
            }

            val sectors = sqlDb.query(
                "SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'stock_sectors'"
            )
            sectors.use { assertTrue("Migration should create stock_sectors", it.moveToFirst()) }

            val index = sqlDb.query(
                "SELECT name FROM sqlite_master WHERE type = 'index' " +
                    "AND name = 'index_stock_sectors_name_normalized'"
            )
            index.use {
                assertTrue("Migration should create the unique normalized-name index", it.moveToFirst())
            }

            val products = sqlDb.query(
                "SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'stock_products'"
            )
            products.use {
                assertTrue("Migration should create stock_products", it.moveToFirst())
            }

            val productIndexes = sqlDb.query("PRAGMA index_list(stock_products)")
            val foundIndexes = mutableMapOf<String, Boolean>()
            productIndexes.use {
                val nameColumn = it.getColumnIndexOrThrow("name")
                val uniqueColumn = it.getColumnIndexOrThrow("unique")
                while (it.moveToNext()) {
                    foundIndexes[it.getString(nameColumn)] = it.getInt(uniqueColumn) == 1
                }
            }
            assertTrue(
                "Migration should create the category index",
                foundIndexes.containsKey("index_stock_products_category_id")
            )
            assertTrue(
                "Migration should create the normalized-name index",
                foundIndexes.containsKey("index_stock_products_name_normalized")
            )
            assertEquals(
                "Normalized product codes must have a unique index",
                true,
                foundIndexes["index_stock_products_code_normalized"]
            )

            val productForeignKeys = sqlDb.query("PRAGMA foreign_key_list(stock_products)")
            var hasCategoryForeignKey = false
            productForeignKeys.use {
                val tableColumn = it.getColumnIndexOrThrow("table")
                val fromColumn = it.getColumnIndexOrThrow("from")
                val toColumn = it.getColumnIndexOrThrow("to")
                val onUpdateColumn = it.getColumnIndexOrThrow("on_update")
                val onDeleteColumn = it.getColumnIndexOrThrow("on_delete")
                while (it.moveToNext()) {
                    if (
                        it.getString(tableColumn) == "stock_categories" &&
                        it.getString(fromColumn) == "category_id" &&
                        it.getString(toColumn) == "id"
                    ) {
                        assertEquals("RESTRICT", it.getString(onUpdateColumn))
                        assertEquals("RESTRICT", it.getString(onDeleteColumn))
                        hasCategoryForeignKey = true
                    }
                }
            }
            assertTrue(
                "Products must reference stock_categories with RESTRICT rules",
                hasCategoryForeignKey
            )

            val foreignKeyViolations = sqlDb.query("PRAGMA foreign_key_check(stock_products)")
            foreignKeyViolations.use {
                assertFalse("Migrated product table must have no foreign-key violations", it.moveToFirst())
            }
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test fun migration1To2CreatesCategoriesAndUniqueNormalizedNameIndex() {
        val sqlDb = database.openHelper.writableDatabase
        sqlDb.execSQL("DROP TABLE IF EXISTS stock_categories")

        AppDatabase.MIGRATION_1_2.migrate(sqlDb)

        val table = sqlDb.query(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'stock_categories'"
        )
        table.use { assertTrue("Migration 1→2 should create stock_categories", it.moveToFirst()) }

        val indexes = sqlDb.query("PRAGMA index_list(stock_categories)")
        var hasUniqueNormalizedIndex = false
        indexes.use {
            val nameColumn = it.getColumnIndexOrThrow("name")
            val uniqueColumn = it.getColumnIndexOrThrow("unique")
            while (it.moveToNext()) {
                if (it.getString(nameColumn) == "index_stock_categories_name_normalized") {
                    hasUniqueNormalizedIndex = it.getInt(uniqueColumn) == 1
                }
            }
        }
        assertTrue("Migration 1→2 should create a unique normalized-name index", hasUniqueNormalizedIndex)
    }

    @Test fun migration2To3CreatesSectorsAndUniqueNormalizedNameIndex() {
        val sqlDb = database.openHelper.writableDatabase
        sqlDb.execSQL("DROP TABLE IF EXISTS stock_sectors")

        AppDatabase.MIGRATION_2_3.migrate(sqlDb)

        val table = sqlDb.query(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'stock_sectors'"
        )
        table.use { assertTrue("Migration 2→3 should create stock_sectors", it.moveToFirst()) }

        val indexes = sqlDb.query("PRAGMA index_list(stock_sectors)")
        var hasUniqueNormalizedIndex = false
        indexes.use {
            val nameColumn = it.getColumnIndexOrThrow("name")
            val uniqueColumn = it.getColumnIndexOrThrow("unique")
            while (it.moveToNext()) {
                if (it.getString(nameColumn) == "index_stock_sectors_name_normalized") {
                    hasUniqueNormalizedIndex = it.getInt(uniqueColumn) == 1
                }
            }
        }
        assertTrue("Migration 2→3 should create a unique normalized-name index", hasUniqueNormalizedIndex)
    }

    @Test fun migration3To4CreatesProductsIndexesAndRestrictedCategoryForeignKey() {
        val sqlDb = database.openHelper.writableDatabase
        sqlDb.execSQL("DROP TABLE IF EXISTS stock_products")

        AppDatabase.MIGRATION_3_4.migrate(sqlDb)

        val table = sqlDb.query(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'stock_products'"
        )
        table.use { assertTrue("Migration 3→4 should create stock_products", it.moveToFirst()) }

        val indexes = sqlDb.query("PRAGMA index_list(stock_products)")
        val foundIndexes = mutableMapOf<String, Boolean>()
        indexes.use {
            val nameColumn = it.getColumnIndexOrThrow("name")
            val uniqueColumn = it.getColumnIndexOrThrow("unique")
            while (it.moveToNext()) foundIndexes[it.getString(nameColumn)] = it.getInt(uniqueColumn) == 1
        }
        assertTrue(foundIndexes.containsKey("index_stock_products_category_id"))
        assertTrue(foundIndexes.containsKey("index_stock_products_name_normalized"))
        assertEquals(true, foundIndexes["index_stock_products_code_normalized"])

        val foreignKeys = sqlDb.query("PRAGMA foreign_key_list(stock_products)")
        var foundCategoryForeignKey = false
        foreignKeys.use {
            val tableColumn = it.getColumnIndexOrThrow("table")
            val fromColumn = it.getColumnIndexOrThrow("from")
            val toColumn = it.getColumnIndexOrThrow("to")
            val updateColumn = it.getColumnIndexOrThrow("on_update")
            val deleteColumn = it.getColumnIndexOrThrow("on_delete")
            while (it.moveToNext()) {
                if (it.getString(tableColumn) == "stock_categories" &&
                    it.getString(fromColumn) == "category_id" &&
                    it.getString(toColumn) == "id"
                ) {
                    assertEquals("RESTRICT", it.getString(updateColumn))
                    assertEquals("RESTRICT", it.getString(deleteColumn))
                    foundCategoryForeignKey = true
                }
            }
        }
        assertTrue("Migration 3→4 should add the restricted category foreign key", foundCategoryForeignKey)
    }

    private fun createVersion2Schema(db: SQLiteDatabase) {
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
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS index_stock_categories_name_normalized " +
                "ON stock_categories(name_normalized)"
        )
    }
}
