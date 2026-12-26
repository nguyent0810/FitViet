package com.fitviet.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fitviet.app.data.local.SyncIds

/**
 * A workout-reminder row (feature #5, Gate 38). Each enabled row with at least one day selected is
 * backed by a real system alarm that posts a notification at `hour:minute` on its selected days:
 * [com.fitviet.app.data.repository.RemindersRepository] re-arms the alarm after every change
 * through [com.fitviet.app.reminders.ReminderScheduler], and
 * [com.fitviet.app.domain.nextTriggerAt] is the single definition of when a row fires next.
 */
@Entity(
    tableName = "reminders",
    indices = [Index(value = ["uuid"], unique = true)],
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int = DEFAULT_HOUR,
    val minute: Int = DEFAULT_MINUTE,
    /** Optional free-text tying this reminder to a specific workout day (e.g. "Đẩy 1 · Ngực ưu
     * tiên + vai + tay sau"), shown under the time/days row per the mockup and used as the body of
     * the reminder's notification. Blank (not null) means "no label set" (the notification then
     * falls back to a default line) — this feature has no real link to a program day yet (Gate
     * 38's scope), so the user just types whatever they want here; it's purely descriptive, never
     * resolved against program data. */
    val label: String = "",
    /** ISO weekday values (1=Monday..7=Sunday), always stored sorted ascending. Empty is a
     * genuinely inert reminder (no day selected yet, so no alarm is armed) rather than an implied
     * "every day" — matches this app's existing "explicit over inferred" convention. */
    val daysOfWeek: List<Int> = emptyList(),
    val enabled: Boolean = true,
    /** The one calendar day (as `LocalDate.toEpochDay()`) this reminder is snoozed for: "Hoãn hôm
     * nay" sets it to today, and that day's occurrence is skipped. The snooze applies to exactly
     * that day and nothing else, so once the day has passed the value is stale and ignored
     * everywhere (scheduling and UI alike) — it never needs to be cleared for the reminder to
     * resume, though "Bỏ hoãn" and re-enabling the reminder both reset it to null. */
    val snoozedUntilEpochDay: Long? = null,
    /** P1-12 sync identity: stable across devices, unlike [id]. */
    val uuid: String = SyncIds.newUuid(),
    /** Last local write (epoch millis). A trigger bumps it on every UPDATE, see [com.fitviet.app.data.local.SyncSchema]. */
    val updatedAt: Long = System.currentTimeMillis(),
    /** Soft-delete time. A row with a value is hidden from every read query. */
    val deletedAt: Long? = null,
) {
    companion object {
        const val DEFAULT_HOUR = 7
        const val DEFAULT_MINUTE = 0
    }
}
