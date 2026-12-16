package com.daboa.kamba.roomv4v5prototype

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.util.Base64
import org.json.JSONObject
import java.nio.charset.StandardCharsets

internal object LegacyV4SqliteFixture {
    const val SCHEMA_ASSET = "4.json"
    const val IDENTITY_HASH = "61086d78822bfbd6886520dc29207056"

    val tableNames = listOf(
        "auth_users",
        "auth_audit_events",
        "auth_security_state",
        "stock_categories",
        "stock_sectors",
        "stock_products"
    )

    private val createStatements = listOf(
        "CREATE TABLE IF NOT EXISTS `auth_users` (`id` TEXT NOT NULL, `display_name` TEXT NOT NULL, `login_normalized` TEXT NOT NULL, `password_hash` BLOB NOT NULL, `password_salt` BLOB NOT NULL, `password_scheme` TEXT NOT NULL, `password_cost` INTEGER NOT NULL, `is_active` INTEGER NOT NULL, `is_initial_admin` INTEGER NOT NULL, `created_at_utc_millis` INTEGER NOT NULL, `updated_at_utc_millis` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        "CREATE TABLE IF NOT EXISTS `auth_audit_events` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `event_type` TEXT NOT NULL, `user_id` TEXT, `occurred_at_utc_millis` INTEGER NOT NULL, `result_code` TEXT NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `auth_security_state` (`id` INTEGER NOT NULL, `failed_attempts` INTEGER NOT NULL, `window_started_at_utc_millis` INTEGER NOT NULL, `blocked_until_utc_millis` INTEGER, `last_observed_time_utc_millis` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        "CREATE TABLE IF NOT EXISTS `stock_categories` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `name_normalized` TEXT NOT NULL, `is_active` INTEGER NOT NULL, `created_at_utc_millis` INTEGER NOT NULL, `updated_at_utc_millis` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        "CREATE TABLE IF NOT EXISTS `stock_sectors` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `name_normalized` TEXT NOT NULL, `is_active` INTEGER NOT NULL, `created_at_utc_millis` INTEGER NOT NULL, `updated_at_utc_millis` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        "CREATE TABLE IF NOT EXISTS `stock_products` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `name_normalized` TEXT NOT NULL, `code` TEXT, `code_normalized` TEXT, `category_id` TEXT NOT NULL, `base_unit` TEXT NOT NULL, `quantity_type` TEXT NOT NULL, `is_active` INTEGER NOT NULL, `created_at_utc_millis` INTEGER NOT NULL, `updated_at_utc_millis` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`category_id`) REFERENCES `stock_categories`(`id`) ON UPDATE RESTRICT ON DELETE RESTRICT )",
        "CREATE UNIQUE INDEX IF NOT EXISTS `index_auth_users_login_normalized` ON `auth_users` (`login_normalized`)",
        "CREATE INDEX IF NOT EXISTS `index_auth_audit_events_occurred_at_utc_millis` ON `auth_audit_events` (`occurred_at_utc_millis`)",
        "CREATE UNIQUE INDEX IF NOT EXISTS `index_stock_categories_name_normalized` ON `stock_categories` (`name_normalized`)",
        "CREATE UNIQUE INDEX IF NOT EXISTS `index_stock_sectors_name_normalized` ON `stock_sectors` (`name_normalized`)",
        "CREATE INDEX IF NOT EXISTS `index_stock_products_category_id` ON `stock_products` (`category_id`)",
        "CREATE INDEX IF NOT EXISTS `index_stock_products_name_normalized` ON `stock_products` (`name_normalized`)",
        "CREATE UNIQUE INDEX IF NOT EXISTS `index_stock_products_code_normalized` ON `stock_products` (`code_normalized`)"
    )

    fun create(context: Context, name: String, populated: Boolean) {
        context.deleteDatabase(name)
        val db = context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null)
        try {
            db.setForeignKeyConstraintsEnabled(true)
            createStatements.forEach { db.execSQL(it) }
            db.execSQL("PRAGMA user_version = 4")
            if (populated) insertRepresentativeRows(db)
        } finally {
            db.close()
        }
    }

    fun open(context: Context, name: String): SQLiteDatabase {
        val db = context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null)
        db.setForeignKeyConstraintsEnabled(true)
        return db
    }

    fun readSchema(context: Context): JSONObject =
        context.assets.open(SCHEMA_ASSET).bufferedReader().use { JSONObject(it.readText()) }

    private fun insertRepresentativeRows(db: SQLiteDatabase) {
        db.execSQL(
            "INSERT INTO auth_users VALUES(?,?,?,?,?,?,?,?,?,?,?)",
            arrayOf<Any?>("admin-1", "Administrador", "admin", byteArrayOf(1, 3, 5, 7), byteArrayOf(2, 4, 6, 8), "PBKDF2_TEST", 120000, 1, 1, 1000L, 2000L)
        )
        db.execSQL(
            "INSERT INTO auth_users VALUES(?,?,?,?,?,?,?,?,?,?,?)",
            arrayOf<Any?>("user-2", "Operador", "operador", byteArrayOf(9, 8, 7, 6, 5), byteArrayOf(4, 3, 2, 1), "PBKDF2_TEST", 90000, 1, 0, 1100L, 2100L)
        )
        db.execSQL(
            "INSERT INTO auth_audit_events VALUES(?,?,?,?,?)",
            arrayOf<Any?>(31L, "LOGIN", "admin-1", 2200L, "SUCCESS")
        )
        db.execSQL(
            "INSERT INTO auth_audit_events VALUES(?,?,?,?,?)",
            arrayOf<Any?>(32L, "BOOTSTRAP", null, 2300L, "SYSTEM")
        )
        db.execSQL("INSERT INTO auth_security_state VALUES(?,?,?,?,?)", arrayOf<Any?>(1, 3, 2400L, null, 2500L))
        db.execSQL("INSERT INTO auth_security_state VALUES(?,?,?,?,?)", arrayOf<Any?>(2, 7, 2600L, 2700L, 2800L))
        db.execSQL("INSERT INTO stock_categories VALUES(?,?,?,?,?,?)", arrayOf<Any?>("cat-1", "Alimentos", "alimentos", 1, 2900L, 3000L))
        db.execSQL("INSERT INTO stock_categories VALUES(?,?,?,?,?,?)", arrayOf<Any?>("cat-2", "Bebidas", "bebidas", 1, 2901L, 3001L))
        db.execSQL("INSERT INTO stock_sectors VALUES(?,?,?,?,?,?)", arrayOf<Any?>("sec-1", "Armazém A", "armazem a", 1, 3100L, 3200L))
        db.execSQL("INSERT INTO stock_sectors VALUES(?,?,?,?,?,?)", arrayOf<Any?>("sec-2", "Loja B", "loja b", 0, 3101L, 3201L))
        db.execSQL(
            "INSERT INTO stock_products VALUES(?,?,?,?,?,?,?,?,?,?,?)",
            arrayOf<Any?>("prod-1", "Arroz", "arroz", "789", "789", "cat-1", "kg", "MENSURAVEL", 1, 3300L, 3400L)
        )
        db.execSQL(
            "INSERT INTO stock_products VALUES(?,?,?,?,?,?,?,?,?,?,?)",
            arrayOf<Any?>("prod-2", "Caixa", "caixa", null, null, "cat-2", "un", "CONTAVEL", 1, 3301L, 3401L)
        )
    }
}

internal data class ColumnSnapshot(
    val name: String,
    val type: String,
    val notNull: Boolean,
    val primaryKeyPosition: Int,
    val defaultValue: String?
)

internal data class IndexSnapshot(
    val name: String,
    val unique: Boolean,
    val columns: List<String>,
    val orders: List<String>
)

internal data class ForeignKeySnapshot(
    val table: String,
    val from: String,
    val to: String,
    val onUpdate: String,
    val onDelete: String
)

internal data class TableSnapshot(
    val createSql: String,
    val columns: List<ColumnSnapshot>,
    val indices: List<IndexSnapshot>,
    val foreignKeys: List<ForeignKeySnapshot>
)

internal data class RowSnapshot(val values: Map<String, String>)

internal data class DatabaseSnapshot(
    val userVersion: Int,
    val tables: Map<String, TableSnapshot>,
    val rows: Map<String, List<RowSnapshot>>
)

internal object LegacyV4Snapshot {
    fun capture(db: SQLiteDatabase): DatabaseSnapshot {
        val tables = LegacyV4SqliteFixture.tableNames.associateWith { table ->
            captureTable(db, table)
        }
        val rows = LegacyV4SqliteFixture.tableNames.associateWith { table ->
            captureRows(db, table)
        }
        val version = db.rawQuery("PRAGMA user_version", null).use { it.moveToFirst(); it.getInt(0) }
        return DatabaseSnapshot(version, tables, rows)
    }

    fun assertMatchesSchema(db: SQLiteDatabase, schema: JSONObject) {
        val database = schema.getJSONObject("database")
        val expectedHash = database.getString("identityHash")
        org.junit.Assert.assertEquals(
            "The versioned schema identity hash is a historical reference, not fixture metadata",
            LegacyV4SqliteFixture.IDENTITY_HASH,
            expectedHash
        )
        org.junit.Assert.assertEquals("fixture PRAGMA user_version", 4, userVersion(db))

        val entities = database.getJSONArray("entities")
        val expectedNames = (0 until entities.length()).map { entities.getJSONObject(it).getString("tableName") }.toSet()
        org.junit.Assert.assertEquals("v4 table names in the reference schema", LegacyV4SqliteFixture.tableNames.toSet(), expectedNames)
        val actualNames = queryStrings(db, "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'")
        org.junit.Assert.assertTrue(
            "Unexpected user tables: ${actualNames - expectedNames - setOf("room_master_table")}",
            expectedNames.containsAll(actualNames - setOf("room_master_table"))
        )
        org.junit.Assert.assertTrue("Missing v4 tables: ${expectedNames - actualNames}", actualNames.containsAll(expectedNames))
        val unexpectedObjects = queryStrings(
            db,
            "SELECT type || ':' || name FROM sqlite_master WHERE type IN ('view', 'trigger') AND name NOT LIKE 'sqlite_%'"
        )
        org.junit.Assert.assertTrue("Unexpected views or triggers: $unexpectedObjects", unexpectedObjects.isEmpty())

        for (index in 0 until entities.length()) {
            val entity = entities.getJSONObject(index)
            val table = entity.getString("tableName")
            val expectedSql = entity.getString("createSql").replace("\${TABLE_NAME}", table)
            val actualSql = tableCreateSql(db, table)
            org.junit.Assert.assertEquals(
                "$table CREATE TABLE definition differs from schema v4",
                normalizeSql(expectedSql),
                normalizeSql(actualSql)
            )

            val expectedColumns = expectedColumns(entity)
            val actualColumns = captureColumns(db, table)
            org.junit.Assert.assertEquals("$table column count", expectedColumns.size, actualColumns.size)
            expectedColumns.zip(actualColumns).forEach { (expected, actual) ->
                org.junit.Assert.assertEquals("$table column ${expected.name} name", expected.name, actual.name)
                org.junit.Assert.assertEquals("$table column ${expected.name} type", expected.type, actual.type)
                org.junit.Assert.assertEquals("$table column ${expected.name} nullability", expected.notNull, actual.notNull)
                org.junit.Assert.assertEquals(
                    "$table column ${expected.name} primary-key position",
                    expected.primaryKeyPosition,
                    actual.primaryKeyPosition
                )
                org.junit.Assert.assertEquals(
                    "$table column ${expected.name} default",
                    expected.defaultValue,
                    actual.defaultValue
                )
            }
            val expectedIndices = expectedIndices(entity)
            val actualIndices = captureIndices(db, table)
            org.junit.Assert.assertEquals(
                "$table index names",
                expectedIndices.map { it.name }.toSet(),
                actualIndices.map { it.name }.toSet()
            )
            expectedIndices.forEach { expectedIndex ->
                val actualIndex = actualIndices.single { it.name == expectedIndex.name }
                org.junit.Assert.assertEquals(
                    "$table index ${expectedIndex.name} uniqueness",
                    expectedIndex.unique,
                    actualIndex.unique
                )
                org.junit.Assert.assertEquals(
                    "$table index ${expectedIndex.name} columns",
                    expectedIndex.columns,
                    actualIndex.columns
                )
                org.junit.Assert.assertEquals(
                    "$table index ${expectedIndex.name} column order",
                    expectedIndex.orders,
                    actualIndex.orders
                )
            }
            for (expectedIndex in (entity.optJSONArray("indices") ?: org.json.JSONArray()).objects()) {
                val indexName = expectedIndex.getString("name")
                val indexSql = expectedIndex.getString("createSql").replace("\${TABLE_NAME}", table)
                org.junit.Assert.assertEquals(
                    "$table index $indexName SQL",
                    normalizeSql(indexSql),
                    normalizeSql(indexCreateSql(db, indexName))
                )
            }

            val expectedForeignKeys = expectedForeignKeys(entity)
            org.junit.Assert.assertEquals("$table foreign keys", expectedForeignKeys, captureForeignKeys(db, table))
        }
    }

    fun assertSameDataAndStructure(expected: DatabaseSnapshot, actual: DatabaseSnapshot, stage: String) {
        org.junit.Assert.assertEquals("$stage user_version", expected.userVersion, actual.userVersion)
        for (table in LegacyV4SqliteFixture.tableNames) {
            val expectedStructure = checkNotNull(expected.tables[table])
            val actualStructure = checkNotNull(actual.tables[table])
            org.junit.Assert.assertEquals("$stage table $table CREATE SQL", expectedStructure.createSql, actualStructure.createSql)
            org.junit.Assert.assertEquals("$stage table $table columns", expectedStructure.columns, actualStructure.columns)
            org.junit.Assert.assertEquals("$stage table $table indices", expectedStructure.indices, actualStructure.indices)
            org.junit.Assert.assertEquals("$stage table $table foreign keys", expectedStructure.foreignKeys, actualStructure.foreignKeys)

            val expectedRows = checkNotNull(expected.rows[table])
            val actualRows = checkNotNull(actual.rows[table])
            org.junit.Assert.assertEquals("$stage table $table row count", expectedRows.size, actualRows.size)
            expectedRows.zip(actualRows).forEachIndexed { rowIndex, (expectedRow, actualRow) ->
                org.junit.Assert.assertEquals(
                    "$stage table $table row $rowIndex column names",
                    expectedRow.values.keys,
                    actualRow.values.keys
                )
                expectedRow.values.forEach { (column, expectedValue) ->
                    org.junit.Assert.assertEquals(
                        "$stage table $table row $rowIndex column $column",
                        expectedValue,
                        actualRow.values[column]
                    )
                }
            }
        }
    }

    private fun captureTable(db: SQLiteDatabase, table: String): TableSnapshot =
        TableSnapshot(
            tableCreateSql(db, table),
            captureColumns(db, table),
            captureIndices(db, table),
            captureForeignKeys(db, table)
        )

    private fun captureColumns(db: SQLiteDatabase, table: String): List<ColumnSnapshot> =
        db.rawQuery("PRAGMA table_info(`$table`)", null).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        ColumnSnapshot(
                            cursor.getString(cursor.getColumnIndexOrThrow("name")),
                            cursor.getString(cursor.getColumnIndexOrThrow("type")).uppercase(),
                            cursor.getInt(cursor.getColumnIndexOrThrow("notnull")) != 0,
                            cursor.getInt(cursor.getColumnIndexOrThrow("pk")),
                            if (cursor.isNull(cursor.getColumnIndexOrThrow("dflt_value"))) null
                            else cursor.getString(cursor.getColumnIndexOrThrow("dflt_value"))
                        )
                    )
                }
            }
        }

    private fun captureIndices(db: SQLiteDatabase, table: String): List<IndexSnapshot> {
        val names = db.rawQuery("PRAGMA index_list(`$table`)", null).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    if (cursor.getString(cursor.getColumnIndexOrThrow("origin")) == "c") {
                        add(
                            Triple(
                                cursor.getString(cursor.getColumnIndexOrThrow("name")),
                                cursor.getInt(cursor.getColumnIndexOrThrow("unique")) != 0,
                                cursor.getInt(cursor.getColumnIndexOrThrow("partial")) != 0
                            )
                        )
                    }
                }
            }
        }
        return names.map { (name, unique, partial) ->
            org.junit.Assert.assertFalse("$table index $name must not be partial", partial)
            val entries = db.rawQuery("PRAGMA index_xinfo(`$name`)", null).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        if (cursor.getInt(cursor.getColumnIndexOrThrow("key")) != 0) {
                            add(
                                cursor.getInt(cursor.getColumnIndexOrThrow("seqno")) to
                                    (cursor.getString(cursor.getColumnIndexOrThrow("name")) to
                                        if (cursor.getInt(cursor.getColumnIndexOrThrow("desc")) == 0) "ASC" else "DESC")
                            )
                        }
                    }
                }.sortedBy { it.first }.map { it.second }
            }
            IndexSnapshot(name, unique, entries.map { it.first }, entries.map { it.second })
        }.sortedBy { it.name }
    }

    private fun captureForeignKeys(db: SQLiteDatabase, table: String): List<ForeignKeySnapshot> =
        db.rawQuery("PRAGMA foreign_key_list(`$table`)", null).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        ForeignKeySnapshot(
                            cursor.getString(cursor.getColumnIndexOrThrow("table")),
                            cursor.getString(cursor.getColumnIndexOrThrow("from")),
                            cursor.getString(cursor.getColumnIndexOrThrow("to")),
                            cursor.getString(cursor.getColumnIndexOrThrow("on_update")).uppercase(),
                            cursor.getString(cursor.getColumnIndexOrThrow("on_delete")).uppercase()
                        )
                    )
                }
            }.sortedWith(compareBy({ it.table }, { it.from }, { it.to }))
        }

    private fun captureRows(db: SQLiteDatabase, table: String): List<RowSnapshot> =
        db.rawQuery("SELECT * FROM `$table`", null).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val values = cursor.columnNames.indices.associate { index ->
                        cursor.columnNames[index] to cursor.typedValue(index)
                    }
                    add(RowSnapshot(values))
                }
            }.sortedBy { row -> row.values.entries.joinToString("|") { "${it.key}=${it.value}" } }
        }

    private fun Cursor.typedValue(index: Int): String =
        when (getType(index)) {
            Cursor.FIELD_TYPE_NULL -> "NULL"
            Cursor.FIELD_TYPE_INTEGER -> "INTEGER:${getLong(index)}"
            Cursor.FIELD_TYPE_FLOAT -> "REAL:${java.lang.Double.doubleToLongBits(getDouble(index))}"
            Cursor.FIELD_TYPE_BLOB -> "BLOB:${Base64.encodeToString(getBlob(index), Base64.NO_WRAP)}"
            Cursor.FIELD_TYPE_STRING -> "TEXT:${Base64.encodeToString(getString(index).toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)}"
            else -> error("Unsupported SQLite value type ${getType(index)} in ${getColumnName(index)}")
        }

    private fun expectedColumns(entity: JSONObject): List<ColumnSnapshot> {
        val fields = entity.getJSONArray("fields")
        val primaryKey = entity.getJSONObject("primaryKey").getJSONArray("columnNames")
        return (0 until fields.length()).map { index ->
            val field = fields.getJSONObject(index)
            val name = field.getString("columnName")
            ColumnSnapshot(
                name,
                field.getString("affinity"),
                field.optBoolean("notNull", false),
                (0 until primaryKey.length()).indexOfFirst { primaryKey.getString(it) == name } + 1,
                null
            )
        }
    }

    private fun expectedIndices(entity: JSONObject): List<IndexSnapshot> {
        val indices = entity.optJSONArray("indices") ?: return emptyList()
        return (0 until indices.length()).map { index ->
            val item = indices.getJSONObject(index)
            val columns = item.getJSONArray("columnNames").strings()
            val jsonOrders = item.getJSONArray("orders").strings()
            IndexSnapshot(item.getString("name"), item.getBoolean("unique"), columns, jsonOrders.ifEmpty { List(columns.size) { "ASC" } })
        }.sortedBy { it.name }
    }

    private fun expectedForeignKeys(entity: JSONObject): List<ForeignKeySnapshot> {
        val foreignKeys = entity.optJSONArray("foreignKeys") ?: return emptyList()
        return buildList {
            for (index in 0 until foreignKeys.length()) {
                val item = foreignKeys.getJSONObject(index)
                val columns = item.getJSONArray("columns").strings()
                val referenced = item.getJSONArray("referencedColumns").strings()
                require(columns.size == referenced.size) { "Invalid foreign key definition in ${entity.getString("tableName")}" }
                columns.indices.forEach { column ->
                    add(
                        ForeignKeySnapshot(
                            item.getString("table"),
                            columns[column],
                            referenced[column],
                            item.getString("onUpdate").uppercase(),
                            item.getString("onDelete").uppercase()
                        )
                    )
                }
            }
        }.sortedWith(compareBy({ it.table }, { it.from }, { it.to }))
    }

    private fun userVersion(db: SQLiteDatabase): Int =
        db.rawQuery("PRAGMA user_version", null).use { it.moveToFirst(); it.getInt(0) }

    private fun queryStrings(db: SQLiteDatabase, sql: String): Set<String> =
        db.rawQuery(sql, null).use { cursor ->
            buildSet { while (cursor.moveToNext()) add(cursor.getString(0)) }
        }

    private fun tableCreateSql(db: SQLiteDatabase, table: String): String =
        db.rawQuery("SELECT sql FROM sqlite_master WHERE type='table' AND name=?", arrayOf(table)).use {
            check(it.moveToFirst()) { "Missing table $table" }
            it.getString(0)
        }

    private fun indexCreateSql(db: SQLiteDatabase, index: String): String =
        db.rawQuery("SELECT sql FROM sqlite_master WHERE type='index' AND name=?", arrayOf(index)).use {
            check(it.moveToFirst()) { "Missing index $index" }
            it.getString(0)
        }

    private fun normalizeSql(sql: String): String =
        sql.replace("IF NOT EXISTS", "", ignoreCase = true)
            .replace("`", "")
            .replace("\"", "")
            .replace("[", "")
            .replace("]", "")
            .filterNot(Char::isWhitespace)
            .removeSuffix(";")
            .uppercase()

    private fun org.json.JSONArray.strings(): List<String> =
        (0 until length()).map { getString(it) }

    private fun org.json.JSONArray.objects(): List<JSONObject> =
        (0 until length()).map { getJSONObject(it) }
}
