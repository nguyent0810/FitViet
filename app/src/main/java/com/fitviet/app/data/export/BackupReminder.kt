package com.fitviet.app.data.export

import android.content.Context
import com.fitviet.app.data.local.FitVietDatabase

/** A nudge to make a fresh backup; [daysSinceBackup] is null when the user never made one. */
data class BackupReminder(val daysSinceBackup: Int?, val newSessions: Int)

/**
 * W1-D — when to show "time to back up" in Settings › Dữ liệu. Only when it matters: there are
 * finished workouts the last backup does not contain, AND the last backup (or, if there never was
 * one, the oldest such workout) is at least [THRESHOLD_DAYS] old. "Để sau" snoozes it for
 * [SNOOZE_DAYS]. Pure, so the rules are unit-tested.
 */
object BackupReminderPolicy {
    const val THRESHOLD_DAYS = 30
    const val SNOOZE_DAYS = 7
    const val DAY_MILLIS = 24L * 60 * 60 * 1000

    fun evaluate(
        nowMillis: Long,
        lastBackupAt: Long?,
        snoozedUntil: Long?,
        sessionsSinceBackup: Int,
        oldestSessionSinceBackupAt: Long?,
    ): BackupReminder? {
        if (sessionsSinceBackup <= 0) return null
        if (snoozedUntil != null && nowMillis < snoozedUntil) return null
        val reference = lastBackupAt ?: oldestSessionSinceBackupAt ?: return null
        val ageDays = (nowMillis - reference) / DAY_MILLIS
        if (ageDays < THRESHOLD_DAYS) return null
        return BackupReminder(daysSinceBackup = lastBackupAt?.let { ageDays.toInt() }, newSessions = sessionsSinceBackup)
    }
}

/** Key-value storage behind [DataPreferences] (SharedPreferences in the app, a map in tests). */
interface DataPreferencesStore {
    fun getLong(key: String): Long?
    fun putLong(key: String, value: Long)
}

/** W1-D — when the last backup was made and when the reminder was snoozed (no Room change). */
class DataPreferences(private val store: DataPreferencesStore) {
    var lastBackupAt: Long?
        get() = store.getLong(KEY_LAST_BACKUP)
        set(value) = store.putLong(KEY_LAST_BACKUP, value ?: 0L)

    var reminderSnoozedUntil: Long?
        get() = store.getLong(KEY_SNOOZED_UNTIL)
        set(value) = store.putLong(KEY_SNOOZED_UNTIL, value ?: 0L)

    fun recordBackup(nowMillis: Long) {
        lastBackupAt = nowMillis
        reminderSnoozedUntil = null
    }

    fun snoozeReminder(nowMillis: Long) {
        reminderSnoozedUntil = nowMillis + BackupReminderPolicy.SNOOZE_DAYS * BackupReminderPolicy.DAY_MILLIS
    }

    companion object {
        private const val PREFS_NAME = "data_section"
        private const val KEY_LAST_BACKUP = "last_backup_at"
        private const val KEY_SNOOZED_UNTIL = "backup_reminder_snoozed_until"

        fun create(context: Context): DataPreferences {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return DataPreferences(
                object : DataPreferencesStore {
                    // 0 means "unset": a real timestamp is never the epoch.
                    override fun getLong(key: String): Long? = prefs.getLong(key, 0L).takeIf { it > 0L }
                    override fun putLong(key: String, value: Long) {
                        prefs.edit().putLong(key, value).apply()
                    }
                },
            )
        }
    }
}

/** Reads the two numbers [BackupReminderPolicy] needs. Off the main thread. */
class BackupStatusSource(private val database: FitVietDatabase) {
    /** (finished sessions created or edited after [sinceMillis], the earliest completion time among
     * them). Counted by `updatedAt`: a workout logged or imported today for a past date is still data
     * the last backup does not have. The earliest `completedAt` dates the never-backed-up case: how
     * long this history has existed without a copy. */
    fun sessionsSince(sinceMillis: Long): Pair<Int, Long?> =
        database.query(
            "SELECT COUNT(*), MIN(completedAt) FROM workout_sessions WHERE completedAt IS NOT NULL AND deletedAt IS NULL AND updatedAt > ?",
            arrayOf<Any?>(sinceMillis),
        ).use { c ->
            if (!c.moveToFirst()) 0 to null else c.getInt(0) to (if (c.isNull(1)) null else c.getLong(1))
        }
}
