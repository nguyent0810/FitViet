package com.fitviet.app.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.UUID

/** Generates [uuid] values for the sync-ready tables (P1-12). */
object SyncIds {
    fun newUuid(): String = UUID.randomUUID().toString()
}

/**
 * Schema v28 sync readiness (P1-12). Every table listed in [SYNCED_TABLES] has
 *  - `uuid TEXT NOT NULL` (unique index): the row's identity across devices;
 *  - `updatedAt INTEGER NOT NULL`: last local write in epoch millis;
 *  - `deletedAt INTEGER` (nullable): soft delete. User-facing deletes set it instead of removing the
 *    row, and every read query filters `deletedAt IS NULL`. Only "reset app data" and the cleanup of
 *    empty open sessions (which never hold user data) still delete rows.
 *
 * `updatedAt` is kept current by one AFTER UPDATE trigger per table ([createTriggers]), so every
 * write path is covered, including `@Query` UPDATEs: when a statement leaves `updatedAt` unchanged
 * the trigger stamps the current time; a statement that sets `updatedAt` itself (a future sync pull
 * applying a remote value) is left alone. Inserts get the value from the entity's default.
 */
object SyncSchema {
    val SYNCED_TABLES: List<String> = listOf(
        "workout_sessions",
        "set_logs",
        "meals",
        "measurements",
        "monthly_plans",
        "monthly_plan_weeks",
        "monthly_plan_days",
        "monthly_plan_exercises",
        "favorite_recipes",
        "programs",
        "program_days",
        "program_exercises",
        "split_templates",
        "user_meal_plans",
        "meal_plan_days",
        "meal_plan_meals",
        "reminders",
        "exercises",
        "foods",
        "workout_templates",
        "workout_template_exercises",
        "progress_photos",
    )

    /** Current time in epoch millis, in SQL. */
    const val NOW_MILLIS_SQL = "CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER)"

    /** A random RFC 4122 version-4 UUID string, in SQL; evaluated per row in an UPDATE. */
    const val RANDOM_UUID_SQL =
        "lower(hex(randomblob(4))) || '-' || lower(hex(randomblob(2))) || '-4' || " +
            "substr(lower(hex(randomblob(2))), 2) || '-' || " +
            "substr('89ab', 1 + (abs(random()) % 4), 1) || substr(lower(hex(randomblob(2))), 2) || '-' || " +
            "lower(hex(randomblob(6)))"

    fun triggerName(table: String): String = "trg_${table}_touch_updatedAt"

    fun createTriggerSql(table: String): String =
        "CREATE TRIGGER IF NOT EXISTS `${triggerName(table)}` AFTER UPDATE ON `$table` " +
            "FOR EACH ROW WHEN NEW.updatedAt = OLD.updatedAt BEGIN " +
            "UPDATE `$table` SET updatedAt = MAX($NOW_MILLIS_SQL, OLD.updatedAt + 1) WHERE id = NEW.id; END"

    /** Idempotent; run on every open (see `FitVietDatabase.build`), which covers fresh installs,
     * migrated databases and restored backups alike. */
    fun createTriggers(db: SupportSQLiteDatabase) {
        SYNCED_TABLES.forEach { db.execSQL(createTriggerSql(it)) }
    }
}
