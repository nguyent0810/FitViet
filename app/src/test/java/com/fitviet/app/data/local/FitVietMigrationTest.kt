package com.fitviet.app.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import com.fitviet.app.data.local.dao.WorkoutSessionSql
import java.io.File
import java.lang.reflect.Proxy
import java.sql.Connection
import java.sql.DriverManager
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * P0-2 — Room migration test on the plain JVM. Room's `MigrationTestHelper` needs an instrumented
 * (or Robolectric) Android runtime; instead this builds a real SQLite database (sqlite-jdbc) from the
 * exported schema JSON in `app/schemas/`, runs the production [androidx.room.migration.Migration]
 * objects against it through a minimal [SupportSQLiteDatabase] adapter (migrations only call
 * `execSQL`), and then checks the result:
 *  - the migrated tables have the same columns (name, type, NOT NULL, primary key) as a database
 *    freshly created from the next version's schema — the check Room's own open-time validation
 *    does. Column SQL defaults are not compared: Room accepts a database-side default the entity
 *    doesn't declare (see `SettingsEntity.restSeconds`' doc), which is how every migration here adds
 *    NOT NULL columns;
 *  - the data rules of the migration (v26 -> v27 deletes empty open sessions, keeps everything else).
 */
class FitVietMigrationTest {

    private lateinit var connection: Connection

    @Before
    fun setUp() {
        connection = DriverManager.getConnection("jdbc:sqlite::memory:")
    }

    @After
    fun tearDown() {
        connection.close()
    }

    @Test
    fun `migration 26 to 27 produces the v27 schema`() {
        createFromSchema(connection, 26)
        FitVietDatabase.MIGRATION_26_27.migrate(connection.asSupportDatabase())

        DriverManager.getConnection("jdbc:sqlite::memory:").use { fresh ->
            createFromSchema(fresh, 27)
            assertSameColumns(expected = fresh, actual = connection)
        }
    }

    @Test
    fun `the registered migrations chain from the oldest exported schema to the current one`() {
        // v23's schema was never exported (export started with v24), so the chain is replayed from
        // the oldest schema file there is; MIGRATION_23_24 is still checked to start the chain.
        val migrations = FitVietDatabase.ALL_MIGRATIONS.sortedBy { it.startVersion }
        assertEquals(FitVietDatabase.OLDEST_MIGRATABLE_VERSION, migrations.first().startVersion)
        val oldestExported = (FitVietDatabase.OLDEST_MIGRATABLE_VERSION..FitVietDatabase.SCHEMA_VERSION)
            .first { schemaFileOrNull(it) != null }
        createFromSchema(connection, oldestExported)
        var version = oldestExported
        for (migration in migrations.filter { it.startVersion >= oldestExported }) {
            assertEquals("migrations must form an unbroken chain", version, migration.startVersion)
            migration.migrate(connection.asSupportDatabase())
            version = migration.endVersion
        }
        assertEquals(FitVietDatabase.SCHEMA_VERSION, version)

        DriverManager.getConnection("jdbc:sqlite::memory:").use { fresh ->
            createFromSchema(fresh, FitVietDatabase.SCHEMA_VERSION)
            assertSameColumns(expected = fresh, actual = connection)
        }
    }

    @Test
    fun `migration 26 to 27 deletes only empty open sessions and keeps settings`() {
        createFromSchema(connection, 26)
        insertRow("settings", mapOf("id" to 0, "displayName" to "An", "restSeconds" to 90))
        // 1: open, with a set (resumable)   2: open, empty (junk)   3: finished, empty   4: finished, with sets
        insertRow("workout_sessions", mapOf("id" to 1, "dayLabel" to "Push", "startedAt" to 1_000))
        insertRow("workout_sessions", mapOf("id" to 2, "dayLabel" to "Push", "startedAt" to 2_000))
        insertRow("workout_sessions", mapOf("id" to 3, "dayLabel" to "Pull", "startedAt" to 3_000, "completedAt" to 3_500))
        insertRow("workout_sessions", mapOf("id" to 4, "dayLabel" to "Legs", "startedAt" to 4_000, "completedAt" to 4_500))
        insertRow("set_logs", mapOf("sessionId" to 1, "exerciseId" to 1, "weightKg" to 40.0, "reps" to 8, "isDone" to 1))
        insertRow("set_logs", mapOf("sessionId" to 4, "exerciseId" to 1, "weightKg" to 60.0, "reps" to 5, "isDone" to 1))

        FitVietDatabase.MIGRATION_26_27.migrate(connection.asSupportDatabase())

        assertEquals(listOf(1L, 3L, 4L), longs("SELECT id FROM workout_sessions ORDER BY id"))
        assertEquals(listOf(0L, 0L, 0L), longs("SELECT endedEarly FROM workout_sessions ORDER BY id"))
        assertEquals(2, longs("SELECT COUNT(*) FROM set_logs").single().toInt())
        connection.createStatement().use { statement ->
            statement.executeQuery(
                "SELECT displayName, restSeconds, bodySex, birthYear, heightCm, activityLevel, targetKcal, bodyProfilePrompted FROM settings",
            ).use { row ->
                assertTrue(row.next())
                assertEquals("An", row.getString(1))
                assertEquals(90, row.getInt(2))
                for (column in 3..7) {
                    row.getObject(column)
                    assertTrue("column $column should start empty", row.wasNull())
                }
                assertEquals(0, row.getInt(8))
            }
        }
    }

    @Test
    fun `start-up cleanup closes stale sessions with sets as ended early and deletes empty ones`() {
        createFromSchema(connection, FitVietDatabase.SCHEMA_VERSION)
        val cutoff = 10_000L
        // 1: stale, with sets   2: recent, with a set   3: stale, empty   4: stale but finished
        insertRow("workout_sessions", mapOf("id" to 1, "dayLabel" to "Push", "startedAt" to 1_000))
        insertRow("workout_sessions", mapOf("id" to 2, "dayLabel" to "Pull", "startedAt" to 20_000))
        insertRow("workout_sessions", mapOf("id" to 3, "dayLabel" to "Legs", "startedAt" to 2_000))
        insertRow("workout_sessions", mapOf("id" to 4, "dayLabel" to "Push", "startedAt" to 3_000, "completedAt" to 3_600, "totalVolumeKg" to 99.0))
        insertRow("set_logs", mapOf("sessionId" to 1, "exerciseId" to 1, "weightKg" to 40.0, "reps" to 8, "isDone" to 1))
        insertRow("set_logs", mapOf("sessionId" to 1, "exerciseId" to 1, "weightKg" to 42.5, "reps" to 6, "isDone" to 1))
        insertRow("set_logs", mapOf("sessionId" to 2, "exerciseId" to 1, "weightKg" to 50.0, "reps" to 5, "isDone" to 1))
        insertRow("set_logs", mapOf("sessionId" to 4, "exerciseId" to 1, "weightKg" to 60.0, "reps" to 5, "isDone" to 1))

        connection.createStatement().use { statement ->
            statement.execute(WorkoutSessionSql.CLOSE_STALE_SESSIONS.replace(":cutoffMillis", cutoff.toString()))
            statement.execute(FitVietDatabase.DELETE_EMPTY_OPEN_SESSIONS_SQL)
        }

        assertEquals(listOf(1L, 2L, 4L), longs("SELECT id FROM workout_sessions ORDER BY id"))
        assertEquals(listOf(1L, 0L, 0L), longs("SELECT endedEarly FROM workout_sessions ORDER BY id"))
        assertEquals(listOf(1_000L), longs("SELECT completedAt FROM workout_sessions WHERE id = 1"))
        assertEquals(listOf(0L), longs("SELECT COUNT(*) FROM workout_sessions WHERE id = 2 AND completedAt IS NOT NULL"))
        assertEquals(listOf(3_600L), longs("SELECT completedAt FROM workout_sessions WHERE id = 4"))
        connection.createStatement().use { statement ->
            statement.executeQuery("SELECT totalVolumeKg FROM workout_sessions WHERE id IN (1, 4) ORDER BY id").use { rows ->
                assertTrue(rows.next())
                assertEquals(40.0 * 8 + 42.5 * 6, rows.getDouble(1), 1e-9)
                assertTrue(rows.next())
                assertEquals(99.0, rows.getDouble(1), 1e-9)
            }
        }
    }

    // ---- helpers ----

    // Unit tests run with the module directory as working directory.
    private fun schemaFileOrNull(version: Int): File? =
        File("schemas/${FitVietDatabase::class.qualifiedName}/$version.json").takeIf { it.exists() }

    private fun schemaFile(version: Int): File =
        checkNotNull(schemaFileOrNull(version)) { "Missing exported schema for version $version" }

    private fun createFromSchema(target: Connection, version: Int) {
        val database = JSONObject(schemaFile(version).readText()).getJSONObject("database")
        val entities = database.getJSONArray("entities")
        target.createStatement().use { statement ->
            for (i in 0 until entities.length()) {
                val entity = entities.getJSONObject(i)
                val table = entity.getString("tableName")
                statement.execute(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                val indices = entity.optJSONArray("indices") ?: continue
                for (j in 0 until indices.length()) {
                    statement.execute(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", table))
                }
            }
        }
    }

    /** Inserts a row filling every NOT NULL column the test doesn't care about with a zero value. */
    private fun insertRow(table: String, values: Map<String, Any>) {
        val columns = mutableListOf<Pair<String, Any?>>()
        connection.createStatement().use { statement ->
            statement.executeQuery("PRAGMA table_info(`$table`)").use { info ->
                while (info.next()) {
                    val name = info.getString("name")
                    val notNull = info.getInt("notnull") == 1
                    val isPk = info.getInt("pk") > 0
                    val value: Any? = when {
                        values.containsKey(name) -> values[name]
                        isPk -> continue
                        !notNull -> null
                        info.getString("type").equals("TEXT", ignoreCase = true) -> ""
                        else -> 0
                    }
                    columns += name to value
                }
            }
        }
        val sql = "INSERT INTO `$table` (${columns.joinToString { "`${it.first}`" }}) VALUES (${columns.joinToString { "?" }})"
        connection.prepareStatement(sql).use { statement ->
            columns.forEachIndexed { index, (_, value) -> statement.setObject(index + 1, value) }
            statement.executeUpdate()
        }
    }

    private fun longs(sql: String): List<Long> = connection.createStatement().use { statement ->
        statement.executeQuery(sql).use { rows ->
            buildList { while (rows.next()) add(rows.getLong(1)) }
        }
    }

    private data class Column(val name: String, val type: String, val notNull: Boolean, val primaryKeyPosition: Int)

    private fun columnsByTable(db: Connection): Map<String, Set<Column>> {
        val tables = db.createStatement().use { statement ->
            statement.executeQuery("SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%'").use { rows ->
                buildList { while (rows.next()) add(rows.getString(1)) }
            }
        }
        return tables.associateWith { table ->
            db.createStatement().use { statement ->
                statement.executeQuery("PRAGMA table_info(`$table`)").use { info ->
                    buildSet {
                        while (info.next()) {
                            add(Column(info.getString("name"), info.getString("type").uppercase(), info.getInt("notnull") == 1, info.getInt("pk")))
                        }
                    }
                }
            }
        }
    }

    private fun assertSameColumns(expected: Connection, actual: Connection) {
        val expectedColumns = columnsByTable(expected)
        val actualColumns = columnsByTable(actual)
        assertEquals(expectedColumns.keys, actualColumns.keys)
        for ((table, columns) in expectedColumns) {
            assertEquals("columns of $table", columns, actualColumns.getValue(table))
        }
    }
}

/** Just enough of [SupportSQLiteDatabase] for a Migration: `execSQL(String)`. Anything else fails
 * loudly, so a migration that starts using another call shows up here instead of passing silently. */
private fun Connection.asSupportDatabase(): SupportSQLiteDatabase =
    Proxy.newProxyInstance(
        SupportSQLiteDatabase::class.java.classLoader,
        arrayOf(SupportSQLiteDatabase::class.java),
    ) { _, method, args ->
        when {
            method.name == "execSQL" && args?.size == 1 -> {
                createStatement().use { it.execute(args[0] as String) }
                null
            }
            method.name == "toString" -> "JdbcSupportSQLiteDatabase"
            else -> throw UnsupportedOperationException("SupportSQLiteDatabase.${method.name} is not supported by the test adapter")
        }
    } as SupportSQLiteDatabase
