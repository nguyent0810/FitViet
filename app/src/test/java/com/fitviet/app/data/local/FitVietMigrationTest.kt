package com.fitviet.app.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import com.fitviet.app.data.local.dao.SetLogSql
import com.fitviet.app.data.local.dao.WorkoutSessionSql
import java.io.File
import java.lang.reflect.Proxy
import java.sql.Connection
import java.sql.DriverManager
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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
 *    The indexes (name, uniqueness, columns) and foreign keys are compared too;
 *  - the data rules of the migration (v26 -> v27 deletes empty open sessions, keeps everything else;
 *    v27 -> v28 backfills unique sync ids and `updatedAt`, keeps every row);
 *  - the v28 SQL that has to hold on real data: the `updatedAt` triggers, soft deletes, and warm-up
 *    sets left out of volume and personal records.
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

    @Test
    fun `migration 27 to 28 produces the v28 schema`() {
        createFromSchema(connection, 27)
        FitVietDatabase.MIGRATION_27_28.migrate(connection.asSupportDatabase())

        DriverManager.getConnection("jdbc:sqlite::memory:").use { fresh ->
            createFromSchema(fresh, 28)
            assertSameColumns(expected = fresh, actual = connection)
        }
    }

    @Test
    fun `migration 27 to 28 backfills unique sync ids and keeps every row`() {
        createFromSchema(connection, 27)
        seedV27Data()

        FitVietDatabase.MIGRATION_27_28.migrate(connection.asSupportDatabase())

        assertV27DataMigrated()
    }

    @Test
    fun `migrations 26 to 27 to 28 keep the data of a v26 install`() {
        createFromSchema(connection, 26)
        seedV27Data() // every table and column used here already exists at v26
        insertRow("workout_sessions", mapOf("id" to 9, "dayLabel" to "Junk", "startedAt" to 9_000)) // empty open session

        FitVietDatabase.MIGRATION_26_27.migrate(connection.asSupportDatabase())
        FitVietDatabase.MIGRATION_27_28.migrate(connection.asSupportDatabase())

        assertV27DataMigrated()
        DriverManager.getConnection("jdbc:sqlite::memory:").use { fresh ->
            createFromSchema(fresh, 28)
            assertSameColumns(expected = fresh, actual = connection)
        }
    }

    @Test
    fun `updatedAt triggers stamp every update unless the statement sets updatedAt itself`() {
        createFromSchema(connection, FitVietDatabase.SCHEMA_VERSION)
        SyncSchema.createTriggers(connection.asSupportDatabase())
        SyncSchema.createTriggers(connection.asSupportDatabase()) // idempotent: runs on every open
        insertRow("meals", mapOf("id" to 1, "epochDay" to 20_000, "nameVi" to "Phở", "kcal" to 450, "uuid" to "a", "updatedAt" to 1_000))
        insertRow("workout_sessions", mapOf("id" to 1, "dayLabel" to "Push", "startedAt" to 1_000, "uuid" to "s", "updatedAt" to 1_000))

        execute("UPDATE meals SET kcal = 500 WHERE id = 1")
        val touched = longs("SELECT updatedAt FROM meals WHERE id = 1").single()
        assertTrue("updatedAt should be stamped with the current time, was $touched", touched > 1_600_000_000_000L)

        execute("UPDATE meals SET kcal = 550, updatedAt = 42 WHERE id = 1")
        assertEquals(listOf(42L), longs("SELECT updatedAt FROM meals WHERE id = 1"))

        // A DAO @Query UPDATE that never mentions updatedAt is covered too.
        execute(WorkoutSessionSql.CLOSE_STALE_SESSIONS.replace(":cutoffMillis", "999999"))
        assertEquals(listOf(1_000L), longs("SELECT updatedAt FROM workout_sessions WHERE id = 1")) // no sets: not closed, untouched
        insertRow("set_logs", mapOf("sessionId" to 1, "exerciseId" to 1, "weightKg" to 40.0, "reps" to 8, "isDone" to 1, "uuid" to "l"))
        execute(WorkoutSessionSql.CLOSE_STALE_SESSIONS.replace(":cutoffMillis", "999999"))
        assertTrue(longs("SELECT updatedAt FROM workout_sessions WHERE id = 1").single() > 1_600_000_000_000L)

        assertEquals(SyncSchema.SYNCED_TABLES.size.toLong(), longs("SELECT COUNT(*) FROM sqlite_master WHERE type = 'trigger'").single())
    }

    @Test
    fun `every synced table has uuid, updatedAt and deletedAt in the v28 schema`() {
        createFromSchema(connection, FitVietDatabase.SCHEMA_VERSION)
        val columns = columnsByTable(connection)
        for (table in SyncSchema.SYNCED_TABLES) {
            val byName = columns.getValue(table).associateBy { it.name }
            assertEquals("$table.uuid", Column("uuid", "TEXT", true, 0), byName["uuid"])
            assertEquals("$table.updatedAt", Column("updatedAt", "INTEGER", true, 0), byName["updatedAt"])
            assertEquals("$table.deletedAt", Column("deletedAt", "INTEGER", false, 0), byName["deletedAt"])
            assertTrue("$table needs a unique uuid index", indexesByTable(connection).getValue(table).contains(Index("index_${table}_uuid", true, listOf("uuid"))))
        }
    }

    @Test
    fun `warm-up and deleted sets are left out of volume, personal records and the set breakdown`() {
        createFromSchema(connection, FitVietDatabase.SCHEMA_VERSION)
        insertRow("exercises", mapOf("id" to 1, "nameVi" to "Squat", "muscleGroupCode" to "QUADS", "uuid" to "e1"))
        insertRow("workout_sessions", mapOf("id" to 1, "dayLabel" to "Legs", "startedAt" to 1_000, "completedAt" to 2_000, "uuid" to "s1"))
        insertRow("workout_sessions", mapOf("id" to 2, "dayLabel" to "Legs", "startedAt" to 3_000, "uuid" to "s2")) // open, stale
        // Session 1: a heavy warm-up single, a deleted set, and the real work set.
        insertRow("set_logs", mapOf("sessionId" to 1, "exerciseId" to 1, "weightKg" to 200.0, "reps" to 1, "isDone" to 1, "isWarmup" to 1, "uuid" to "w"))
        insertRow("set_logs", mapOf("sessionId" to 1, "exerciseId" to 1, "weightKg" to 150.0, "reps" to 5, "isDone" to 1, "deletedAt" to 1_500, "uuid" to "d"))
        insertRow("set_logs", mapOf("sessionId" to 1, "exerciseId" to 1, "weightKg" to 100.0, "reps" to 5, "isDone" to 1, "uuid" to "k"))
        // Session 2: one warm-up and one work set.
        insertRow("set_logs", mapOf("sessionId" to 2, "exerciseId" to 1, "weightKg" to 20.0, "reps" to 10, "isDone" to 1, "isWarmup" to 1, "uuid" to "w2"))
        insertRow("set_logs", mapOf("sessionId" to 2, "exerciseId" to 1, "weightKg" to 60.0, "reps" to 8, "isDone" to 1, "uuid" to "k2"))

        assertEquals(listOf(100L), longs(SetLogSql.PERSONAL_BESTS.replace(":limit", "5"), column = 3))
        assertEquals(listOf(100L), longs(SetLogSql.STRONGEST_SET.replace(":exerciseId", "1")))
        assertEquals(listOf(100L), longs(SetLogSql.COMPLETED_SET_BREAKDOWN.replace(":sinceMillis", "0"), column = 4))
        assertEquals(emptyList<Long>(), longs(SetLogSql.COMPLETED_SET_BREAKDOWN.replace(":sinceMillis", "2001"), column = 4))

        execute(WorkoutSessionSql.CLOSE_STALE_SESSIONS.replace(":cutoffMillis", "10000"))
        connection.createStatement().use { statement ->
            statement.executeQuery("SELECT totalVolumeKg FROM workout_sessions WHERE id = 2").use { row ->
                assertTrue(row.next())
                assertEquals(60.0 * 8, row.getDouble(1), 1e-9)
            }
        }

        // Soft-deleting the session hides its sets from records as well.
        execute(WorkoutSessionSql.SOFT_DELETE_SESSION.replace(":nowMillis", "5000").replace(":sessionId", "1"))
        execute(WorkoutSessionSql.SOFT_DELETE_SESSION_SETS.replace(":nowMillis", "5000").replace(":sessionId", "1"))
        assertEquals(listOf(60L), longs(SetLogSql.PERSONAL_BESTS.replace(":limit", "5"), column = 3))
        assertEquals(listOf(4L), longs("SELECT COUNT(*) FROM set_logs WHERE deletedAt IS NOT NULL OR isWarmup = 1"))
    }

    // ---- W2-G: v28 -> v29 (set types, RPE, per-set notes) ----

    @Test
    fun `migration 28 to 29 produces the v29 schema`() {
        createFromSchema(connection, 28)
        FitVietDatabase.MIGRATION_28_29.migrate(connection.asSupportDatabase())

        DriverManager.getConnection("jdbc:sqlite::memory:").use { fresh ->
            createFromSchema(fresh, 29)
            assertSameColumns(expected = fresh, actual = connection)
        }
    }

    @Test
    fun `migration 28 to 29 backfills set types from isWarmup and keeps every row and its updatedAt`() {
        createFromSchema(connection, 28)
        // A v28 install has run at least once, so its updatedAt triggers exist.
        SyncSchema.createTriggers(connection.asSupportDatabase())
        insertRow("exercises", mapOf("id" to 1, "nameVi" to "Squat", "uuid" to "e1"))
        insertRow("workout_sessions", mapOf("id" to 1, "dayLabel" to "Legs", "startedAt" to 1_000, "completedAt" to 2_000, "uuid" to "s1", "updatedAt" to 2_000))
        insertRow("set_logs", mapOf("id" to 1, "sessionId" to 1, "exerciseId" to 1, "weightKg" to 20.0, "reps" to 10, "isDone" to 1, "isWarmup" to 1, "uuid" to "w", "updatedAt" to 2_000))
        insertRow("set_logs", mapOf("id" to 2, "sessionId" to 1, "exerciseId" to 1, "weightKg" to 100.0, "reps" to 5, "isDone" to 1, "uuid" to "k", "updatedAt" to 2_000))
        insertRow("set_logs", mapOf("id" to 3, "sessionId" to 1, "exerciseId" to 1, "weightKg" to 90.0, "reps" to 5, "isDone" to 1, "deletedAt" to 1_900, "uuid" to "d", "updatedAt" to 1_900))

        FitVietDatabase.MIGRATION_28_29.migrate(connection.asSupportDatabase())
        SyncSchema.createTriggers(connection.asSupportDatabase()) // what the next open does

        assertEquals(listOf("WARMUP", "NORMAL", "NORMAL"), strings("SELECT setType FROM set_logs ORDER BY id"))
        assertEquals(listOf(2_000L, 2_000L, 1_900L), longs("SELECT updatedAt FROM set_logs ORDER BY id")) // not an edit
        assertEquals(listOf(3L), longs("SELECT COUNT(*) FROM set_logs WHERE rpe IS NULL AND note IS NULL"))
        assertEquals(listOf(1L, 0L, 0L), longs("SELECT isWarmup FROM set_logs ORDER BY id"))
        assertEquals(listOf(1L), longs("SELECT COUNT(*) FROM sqlite_master WHERE type = 'trigger' AND name = '${SyncSchema.triggerName("set_logs")}'"))
        // A later real edit is stamped again.
        execute("UPDATE set_logs SET rpe = 8.5 WHERE id = 2")
        assertTrue(longs("SELECT updatedAt FROM set_logs WHERE id = 2").single() > 1_600_000_000_000L)
    }

    @Test
    fun `a v26 backup migrates through 27 and 28 to 29 with its sets intact`() {
        createFromSchema(connection, 26)
        seedV27Data()

        FitVietDatabase.MIGRATION_26_27.migrate(connection.asSupportDatabase())
        FitVietDatabase.MIGRATION_27_28.migrate(connection.asSupportDatabase())
        FitVietDatabase.MIGRATION_28_29.migrate(connection.asSupportDatabase())

        assertV27DataMigrated()
        assertEquals(listOf(3L), longs("SELECT COUNT(*) FROM set_logs WHERE setType = 'NORMAL'"))
        DriverManager.getConnection("jdbc:sqlite::memory:").use { fresh ->
            createFromSchema(fresh, 29)
            assertSameColumns(expected = fresh, actual = connection)
        }
    }

    // ---- R2 library expansion: v29 -> v30 (exercise taxonomy, variants, bilingual instructions) ----

    @Test
    fun `migration 29 to 30 produces the v30 schema`() {
        createFromSchema(connection, 29)
        FitVietDatabase.MIGRATION_29_30.migrate(connection.asSupportDatabase())

        DriverManager.getConnection("jdbc:sqlite::memory:").use { fresh ->
            createFromSchema(fresh, 30)
            assertSameColumns(expected = fresh, actual = connection)
        }
    }

    @Test
    fun `migration 29 to 30 keeps exercise ids, history and updatedAt and starts the new columns empty`() {
        createFromSchema(connection, 29)
        SyncSchema.createTriggers(connection.asSupportDatabase())
        insertRow("exercises", mapOf("id" to 7, "nameVi" to "Squat tạ đòn", "nameEn" to "Barbell Squat", "uuid" to "e7", "updatedAt" to 1_000))
        insertRow("exercises", mapOf("id" to 42, "nameVi" to "Bài của tôi", "isCustom" to 1, "uuid" to "e42", "updatedAt" to 2_000))
        insertRow("workout_sessions", mapOf("id" to 1, "dayLabel" to "Legs", "startedAt" to 1_000, "completedAt" to 2_000, "uuid" to "s1", "updatedAt" to 2_000))
        insertRow("set_logs", mapOf("id" to 1, "sessionId" to 1, "exerciseId" to 7, "weightKg" to 100.0, "reps" to 5, "isDone" to 1, "uuid" to "l1", "updatedAt" to 2_000))
        insertRow("set_logs", mapOf("id" to 2, "sessionId" to 1, "exerciseId" to 42, "weightKg" to 20.0, "reps" to 12, "isDone" to 1, "uuid" to "l2", "updatedAt" to 2_000))

        FitVietDatabase.MIGRATION_29_30.migrate(connection.asSupportDatabase())
        SyncSchema.createTriggers(connection.asSupportDatabase())

        assertEquals(listOf(7L, 42L), longs("SELECT id FROM exercises ORDER BY id"))
        assertEquals(listOf(1_000L, 2_000L), longs("SELECT updatedAt FROM exercises ORDER BY id")) // not an edit
        assertEquals(listOf(7L, 42L), longs("SELECT exerciseId FROM set_logs ORDER BY id"))
        assertEquals(listOf("", ""), strings("SELECT movementPattern FROM exercises ORDER BY id"))
        assertEquals(listOf("[]", "[]"), strings("SELECT equipmentCodes FROM exercises ORDER BY id"))
        assertEquals(listOf("[]", "[]"), strings("SELECT instructionsEn FROM exercises ORDER BY id"))
        assertEquals(listOf("[]", "[]"), strings("SELECT aliases FROM exercises ORDER BY id"))
        assertEquals(listOf(1L, 1L), longs("SELECT planEligible FROM exercises ORDER BY id"))
        assertEquals(listOf(2L), longs("SELECT COUNT(*) FROM exercises WHERE catalogKey IS NULL AND familyKey IS NULL AND inclineDeg IS NULL"))
        assertEquals(listOf(1L), longs("SELECT COUNT(*) FROM sqlite_master WHERE type = 'index' AND name = 'index_exercises_familyKey'"))
    }

    @Test
    fun `the catalog refresh rewrites seed rows without counting as an edit, later edits are stamped`() {
        createFromSchema(connection, 30)
        SyncSchema.createTriggers(connection.asSupportDatabase())
        insertRow("exercises", mapOf("id" to 1, "nameVi" to "Squat tạ đòn", "uuid" to "e1", "updatedAt" to 1_000))

        // What DatabaseSeeder.refreshCatalogRows does around its batch update.
        execute("DROP TRIGGER IF EXISTS `${SyncSchema.triggerName("exercises")}`")
        execute("UPDATE exercises SET movementPattern = 'SQUAT', catalogKey = 'barbell-squat', familyKey = 'barbell-squat' WHERE id = 1")
        execute(SyncSchema.createTriggerSql("exercises"))

        assertEquals(listOf("SQUAT"), strings("SELECT movementPattern FROM exercises"))
        assertEquals(listOf(1_000L), longs("SELECT updatedAt FROM exercises"))
        execute("UPDATE exercises SET deletedAt = 5 WHERE id = 1")
        assertTrue(longs("SELECT updatedAt FROM exercises").single() > 1_600_000_000_000L)
    }

    @Test
    fun `a controlled rename keeps the row, its history and updatedAt`() {
        createFromSchema(connection, 30)
        SyncSchema.createTriggers(connection.asSupportDatabase())
        insertRow("exercises", mapOf("id" to 5, "nameVi" to "Cử tạ thẳng (Snatch)", "catalogKey" to "snatch", "uuid" to "e5", "updatedAt" to 1_000))
        insertRow("workout_sessions", mapOf("id" to 1, "dayLabel" to "Oly", "startedAt" to 1_000, "completedAt" to 2_000, "uuid" to "s1", "updatedAt" to 2_000))
        insertRow("set_logs", mapOf("id" to 1, "sessionId" to 1, "exerciseId" to 5, "weightKg" to 60.0, "reps" to 2, "isDone" to 1, "uuid" to "l1", "updatedAt" to 2_000))

        // What DatabaseSeeder.syncExercises does with a CatalogSync rename: an update by id, trigger off.
        execute("DROP TRIGGER IF EXISTS `${SyncSchema.triggerName("exercises")}`")
        execute("UPDATE exercises SET nameVi = 'Cử giật (Snatch)' WHERE id = 5")
        execute(SyncSchema.createTriggerSql("exercises"))

        assertEquals(listOf(1L), longs("SELECT COUNT(*) FROM exercises"))
        assertEquals(listOf("Cử giật (Snatch)"), strings("SELECT e.nameVi FROM set_logs s JOIN exercises e ON e.id = s.exerciseId"))
        assertEquals(listOf(1_000L), longs("SELECT updatedAt FROM exercises"))
        assertEquals(listOf("e5"), strings("SELECT uuid FROM exercises"))
    }

    @Test
    fun `a v26 install migrates through every step to 30 with its data intact`() {
        createFromSchema(connection, 26)
        seedV27Data()

        FitVietDatabase.MIGRATION_26_27.migrate(connection.asSupportDatabase())
        FitVietDatabase.MIGRATION_27_28.migrate(connection.asSupportDatabase())
        FitVietDatabase.MIGRATION_28_29.migrate(connection.asSupportDatabase())
        FitVietDatabase.MIGRATION_29_30.migrate(connection.asSupportDatabase())

        assertV27DataMigrated()
        assertEquals(listOf(1L, 2L), longs("SELECT id FROM exercises ORDER BY id"))
        assertEquals(listOf("Squat", "Bench"), strings("SELECT nameVi FROM exercises ORDER BY id"))
        DriverManager.getConnection("jdbc:sqlite::memory:").use { fresh ->
            createFromSchema(fresh, 30)
            assertSameColumns(expected = fresh, actual = connection)
        }
    }

    @Test
    fun `drop sets count toward volume but never toward personal records or strength estimates`() {
        createFromSchema(connection, FitVietDatabase.SCHEMA_VERSION)
        insertRow("exercises", mapOf("id" to 1, "nameVi" to "Bench", "muscleGroupCode" to "CHEST", "uuid" to "e1"))
        insertRow("workout_sessions", mapOf("id" to 1, "dayLabel" to "Push", "startedAt" to 1_000, "completedAt" to 2_000, "uuid" to "s1"))
        insertRow("workout_sessions", mapOf("id" to 2, "dayLabel" to "Push", "startedAt" to 3_000, "uuid" to "s2")) // open, stale
        // Top set 100 x 3 (to failure), then a long drop 90 x 10: by Epley the drop "looks" stronger.
        insertRow("set_logs", mapOf("sessionId" to 1, "exerciseId" to 1, "setIndex" to 0, "weightKg" to 100.0, "reps" to 3, "isDone" to 1, "setType" to "FAILURE", "uuid" to "t"))
        insertRow("set_logs", mapOf("sessionId" to 1, "exerciseId" to 1, "setIndex" to 1, "weightKg" to 90.0, "reps" to 10, "isDone" to 1, "setType" to "DROP", "uuid" to "d"))
        // Session 2: a drop heavier than anything before (a data-entry slip) must not become the record.
        insertRow("set_logs", mapOf("sessionId" to 2, "exerciseId" to 1, "setIndex" to 0, "weightKg" to 60.0, "reps" to 8, "isDone" to 1, "setType" to "NORMAL", "uuid" to "n2"))
        insertRow("set_logs", mapOf("sessionId" to 2, "exerciseId" to 1, "setIndex" to 1, "weightKg" to 120.0, "reps" to 2, "isDone" to 1, "setType" to "DROP", "uuid" to "d2"))

        assertEquals(listOf(100L), longs(SetLogSql.PERSONAL_BESTS.replace(":limit", "5"), column = 3))
        assertEquals(listOf(100L), longs(SetLogSql.STRONGEST_SET.replace(":exerciseId", "1")))
        // The set breakdown (muscle volume, weekly charts) keeps drops: they are real work.
        assertEquals(listOf(100L, 90L), longs(SetLogSql.COMPLETED_SET_BREAKDOWN.replace(":sinceMillis", "0") + " ORDER BY s.setIndex", column = 4))

        execute(WorkoutSessionSql.CLOSE_STALE_SESSIONS.replace(":cutoffMillis", "10000"))
        connection.createStatement().use { statement ->
            statement.executeQuery("SELECT totalVolumeKg FROM workout_sessions WHERE id = 2").use { row ->
                assertTrue(row.next())
                assertEquals(60.0 * 8 + 120.0 * 2, row.getDouble(1), 1e-9) // drop volume counts
            }
        }
        assertEquals(listOf(100L), longs(SetLogSql.PERSONAL_BESTS.replace(":limit", "5"), column = 3))
    }

    // ---- v27 -> v28 fixtures ----

    private fun seedV27Data() {
        insertRow("settings", mapOf("id" to 0, "displayName" to "An"))
        insertRow("exercises", mapOf("id" to 1, "nameVi" to "Squat"))
        insertRow("exercises", mapOf("id" to 2, "nameVi" to "Bench"))
        insertRow("foods", mapOf("id" to 1, "nameVi" to "Phở bò", "kcalPer100g" to 120, "source" to "SEED"))
        // 1: plan-less, finished   2: plan-less, open with a set   3: finished, no completedAt fallback needed
        insertRow("workout_sessions", mapOf("id" to 1, "dayLabel" to "Push", "startedAt" to 1_000, "completedAt" to 1_500, "totalVolumeKg" to 320.0))
        insertRow("workout_sessions", mapOf("id" to 2, "dayLabel" to "Pull", "startedAt" to 2_000))
        insertRow("workout_sessions", mapOf("id" to 3, "dayLabel" to "Legs", "startedAt" to 3_000, "completedAt" to 3_600))
        insertRow("set_logs", mapOf("id" to 1, "sessionId" to 1, "exerciseId" to 1, "weightKg" to 40.0, "reps" to 8, "isDone" to 1))
        insertRow("set_logs", mapOf("id" to 2, "sessionId" to 2, "exerciseId" to 2, "weightKg" to 50.0, "reps" to 5, "isDone" to 1))
        insertRow("set_logs", mapOf("id" to 3, "sessionId" to 3, "exerciseId" to 1, "weightKg" to 60.0, "reps" to 5, "isDone" to 1))
        insertRow("meals", mapOf("id" to 1, "epochDay" to 20_000, "slot" to "LUNCH", "nameVi" to "Phở", "kcal" to 450, "proteinG" to 25))
        insertRow("meals", mapOf("id" to 2, "epochDay" to 20_001, "slot" to "DINNER", "nameVi" to "Cơm", "kcal" to 600))
        insertRow("measurements", mapOf("id" to 1, "epochDay" to 20_000, "weightKg" to 70.5, "waistCm" to 80.0))
        insertRow("reminders", mapOf("id" to 1, "hour" to 7, "label" to "Sáng"))
        insertRow("reminders", mapOf("id" to 2, "hour" to 18, "label" to "Tối"))
    }

    private fun assertV27DataMigrated() {
        // Rows and their values survive.
        assertEquals(listOf(1L, 2L, 3L), longs("SELECT id FROM workout_sessions ORDER BY id"))
        assertEquals(listOf(1L, 2L, 3L), longs("SELECT id FROM set_logs ORDER BY id"))
        assertEquals(listOf(450L, 600L), longs("SELECT kcal FROM meals ORDER BY id"))
        assertEquals(listOf(25L), longs("SELECT proteinG FROM meals WHERE id = 1"))
        assertEquals(listOf(70L), longs("SELECT CAST(weightKg AS INTEGER) FROM measurements"))
        assertEquals(listOf(1L), longs("SELECT COUNT(*) FROM settings WHERE displayName = 'An'"))

        // Every synced table: a non-empty, unique, v4-shaped uuid on every row, and nothing deleted.
        for (table in SyncSchema.SYNCED_TABLES) {
            val rows = longs("SELECT COUNT(*) FROM `$table`").single()
            assertEquals("$table uuids unique", rows, longs("SELECT COUNT(DISTINCT uuid) FROM `$table` WHERE uuid != ''").single())
            assertEquals("$table uuid shape", rows, longs("SELECT COUNT(*) FROM `$table` WHERE uuid GLOB '${UUID_V4_GLOB}'").single())
            assertEquals("$table nothing deleted", 0L, longs("SELECT COUNT(*) FROM `$table` WHERE deletedAt IS NOT NULL").single())
            assertEquals("$table updatedAt set", 0L, longs("SELECT COUNT(*) FROM `$table` WHERE updatedAt <= 0").single())
        }

        // updatedAt comes from the best existing timestamp.
        assertEquals(listOf(1_500L, 2_000L, 3_600L), longs("SELECT updatedAt FROM workout_sessions ORDER BY id"))
        assertEquals(listOf(1_500L, 2_000L, 3_600L), longs("SELECT updatedAt FROM set_logs ORDER BY id"))
        assertEquals(listOf(20_000L * 86_400_000L, 20_001L * 86_400_000L), longs("SELECT updatedAt FROM meals ORDER BY id"))
        assertTrue(longs("SELECT MIN(updatedAt) FROM reminders").single() > 1_600_000_000_000L)

        // New columns start with their defaults; sessions without a plan day become FREE.
        assertEquals(listOf(0L), longs("SELECT COUNT(*) FROM workout_sessions WHERE source != 'FREE'"))
        assertEquals(listOf(0L), longs("SELECT COUNT(*) FROM set_logs WHERE isWarmup != 0"))
        assertEquals(listOf(2L), longs("SELECT COUNT(*) FROM meals WHERE entryType = 'MANUAL' AND foodId IS NULL"))
        assertEquals(listOf(0L), longs("SELECT COUNT(*) FROM exercises WHERE isCustom != 0"))
        assertEquals(listOf(0L), longs("SELECT COUNT(*) FROM foods WHERE isFavorite != 0 OR lastUsedAt IS NOT NULL"))
        assertEquals(listOf(1L), longs("SELECT COUNT(*) FROM measurements WHERE hipsCm IS NULL AND thighCm IS NULL AND bodyFatPercent IS NULL"))

        // A new row still gets a fresh uuid; a duplicate is refused by the unique index.
        val existing = connection.createStatement().use { st -> st.executeQuery("SELECT uuid FROM meals WHERE id = 1").use { it.next(); it.getString(1) } }
        val duplicate = runCatching {
            insertRow("meals", mapOf("epochDay" to 20_002, "nameVi" to "Bún", "uuid" to existing, "updatedAt" to 1))
        }
        assertTrue("duplicate uuid must be rejected", duplicate.isFailure)
        assertNotEquals(existing, SyncIds.newUuid())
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

    /** Inserts a row filling every NOT NULL column the test doesn't care about with a zero value
     * (and `uuid` with a fresh one). */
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
                        name == "uuid" -> SyncIds.newUuid() // unique per row, like the entity default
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

    private fun strings(sql: String): List<String> = connection.createStatement().use { statement ->
        statement.executeQuery(sql).use { rows ->
            buildList { while (rows.next()) add(rows.getString(1)) }
        }
    }

    private fun longs(sql: String, column: Int = 1): List<Long> = connection.createStatement().use { statement ->
        statement.executeQuery(sql).use { rows ->
            buildList { while (rows.next()) add(rows.getLong(column)) }
        }
    }

    private fun execute(sql: String) {
        connection.createStatement().use { it.execute(sql) }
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

    private data class Index(val name: String, val unique: Boolean, val columns: List<String>)

    private fun indexesByTable(db: Connection): Map<String, Set<Index>> = tableNames(db).associateWith { table ->
        val names = db.createStatement().use { statement ->
            statement.executeQuery("PRAGMA index_list(`$table`)").use { rows ->
                buildList { while (rows.next()) if (rows.getString("origin") == "c") add(rows.getString("name") to (rows.getInt("unique") == 1)) }
            }
        }
        names.map { (name, unique) ->
            val columns = db.createStatement().use { statement ->
                statement.executeQuery("PRAGMA index_info(`$name`)").use { rows ->
                    buildList { while (rows.next()) add(rows.getInt("seqno") to rows.getString("name")) }
                }
            }.sortedBy { it.first }.map { it.second }
            Index(name, unique, columns)
        }.toSet()
    }

    private fun foreignKeysByTable(db: Connection): Map<String, Set<List<String>>> = tableNames(db).associateWith { table ->
        db.createStatement().use { statement ->
            statement.executeQuery("PRAGMA foreign_key_list(`$table`)").use { rows ->
                buildSet {
                    while (rows.next()) {
                        add(listOf("table", "from", "to", "on_update", "on_delete").map { rows.getString(it) })
                    }
                }
            }
        }
    }

    private fun tableNames(db: Connection): List<String> = db.createStatement().use { statement ->
        statement.executeQuery("SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%'").use { rows ->
            buildList { while (rows.next()) add(rows.getString(1)) }
        }
    }

    private fun assertSameColumns(expected: Connection, actual: Connection) {
        val expectedColumns = columnsByTable(expected)
        val actualColumns = columnsByTable(actual)
        assertEquals(expectedColumns.keys, actualColumns.keys)
        for ((table, columns) in expectedColumns) {
            assertEquals("columns of $table", columns, actualColumns.getValue(table))
        }
        val expectedIndexes = indexesByTable(expected)
        val actualIndexes = indexesByTable(actual)
        for ((table, indexes) in expectedIndexes) {
            assertEquals("indexes of $table", indexes, actualIndexes.getValue(table))
        }
        val expectedForeignKeys = foreignKeysByTable(expected)
        val actualForeignKeys = foreignKeysByTable(actual)
        for ((table, keys) in expectedForeignKeys) {
            assertEquals("foreign keys of $table", keys, actualForeignKeys.getValue(table))
        }
    }

    private companion object {
        const val H = "[0-9a-f]"
        val UUID_V4_GLOB = "${H.repeat(8)}-${H.repeat(4)}-4${H.repeat(3)}-[89ab]${H.repeat(3)}-${H.repeat(12)}"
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
