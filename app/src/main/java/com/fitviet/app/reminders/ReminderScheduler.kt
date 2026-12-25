package com.fitviet.app.reminders

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.fitviet.app.data.local.dao.ReminderDao
import com.fitviet.app.data.local.entity.ReminderEntity
import com.fitviet.app.domain.nextTriggerAt
import java.time.ZonedDateTime

/**
 * Turns reminder rows into real system alarms. Kept behind an interface so
 * [com.fitviet.app.data.repository.RemindersRepository] can be unit-tested on the plain JVM with a
 * recording fake instead of `AlarmManager`.
 */
interface ReminderScheduler {
    /** (Re)arms the single alarm for [reminder]'s next occurrence, replacing any alarm already set
     * for it. Leaves nothing armed when the reminder has no upcoming occurrence (disabled, or no
     * day selected). */
    fun schedule(reminder: ReminderEntity)

    /** Cancels the alarm for [reminderId], if one is set. Safe to call for unknown ids. */
    fun cancel(reminderId: Long)

    /** Re-reads every reminder and re-arms each one, and cancels alarms that belong to reminders
     * which no longer exist. Used on app start, after boot/app-update/clock changes (the system
     * drops or invalidates alarms then), and after bulk changes such as an app reset or restore. */
    suspend fun rescheduleAll()
}

/** Does nothing — for unit tests and previews that need a [ReminderScheduler] but no alarms. */
object NoOpReminderScheduler : ReminderScheduler {
    override fun schedule(reminder: ReminderEntity) = Unit
    override fun cancel(reminderId: Long) = Unit
    override suspend fun rescheduleAll() = Unit
}

/**
 * [ReminderScheduler] backed by `AlarmManager`: one one-shot alarm per reminder, pointed at
 * [ReminderReceiver], which posts the notification and then asks for the next occurrence to be
 * scheduled (a chain of one-shots rather than a repeating alarm, because the gap between
 * occurrences depends on the selected weekdays and repeating alarms can't be idle-exempt).
 *
 * Which alarm call is used:
 * - **Android 12+ (API 31+): exact if the user has granted "Alarms & reminders"
 *   (`SCHEDULE_EXACT_ALARM`), otherwise `setAndAllowWhileIdle`.** The inexact window is 75% of the
 *   time left, capped at one hour, and the system tends to deliver at the END of it: a reminder set
 *   the day before arrives up to an hour late. The access is off by default from Android 14, so the
 *   Reminders screen says so and links to the setting; [BootReceiver] re-arms once it is granted.
 * - **Android 8–11 (API 26–30): `setExactAndAllowWhileIdle`.** No permission or special access is
 *   involved below API 31, while the inexact window on those releases is 75% of the time left
 *   until the trigger with no cap — a reminder armed the evening before could legitimately be
 *   delivered hours late. Exact is the only way to keep the "a few minutes" promise there.
 *
 * The ids that currently have an alarm are mirrored in a small `SharedPreferences` file so
 * [rescheduleAll] can cancel alarms whose reminder row has since been deleted behind the
 * scheduler's back (app reset, restore from backup).
 */
class AlarmReminderScheduler(
    context: Context,
    private val reminderDao: ReminderDao,
    private val now: () -> ZonedDateTime = { ZonedDateTime.now() },
) : ReminderScheduler {
    private val appContext: Context = context.applicationContext
    private val alarmManager: AlarmManager? = appContext.getSystemService(AlarmManager::class.java)
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val lock = Any()

    // Lint doesn't follow canScheduleExact(). If the access is revoked between that check and the
    // call, the SecurityException lands in runCatching and the inexact fallback below takes over.
    @SuppressLint("ScheduleExactAlarm", "MissingPermission")
    override fun schedule(reminder: ReminderEntity) {
        synchronized(lock) {
            cancel(reminder.id)
            val triggerAt = nextTriggerAt(reminder, now()) ?: return
            val triggerMillis = triggerAt.toInstant().toEpochMilli()
            val armed = runCatching {
                val operation = alarmIntent(reminder.id)
                val exact = canScheduleExact(appContext) && runCatching {
                    alarmManager?.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, operation)
                }.isSuccess
                if (!exact) alarmManager?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, operation)
            }.onFailure { Log.w(TAG, "Could not schedule reminder ${reminder.id}", it) }.isSuccess
            if (armed && alarmManager != null) rememberScheduled(reminder.id)
        }
    }

    override fun cancel(reminderId: Long) {
        synchronized(lock) {
            runCatching { alarmManager?.cancel(alarmIntent(reminderId)) }
                .onFailure { Log.w(TAG, "Could not cancel reminder $reminderId", it) }
            forgetScheduled(reminderId)
        }
    }

    override suspend fun rescheduleAll() {
        val reminders = reminderDao.getAllOnce()
        synchronized(lock) {
            val liveIds = reminders.map { it.id }.toSet()
            (scheduledIds() - liveIds).forEach { cancel(it) }
            reminders.forEach { schedule(it) }
        }
    }

    /** Explicit broadcast to [ReminderReceiver]. `PendingIntent`s are matched by request code +
     * intent (extras excluded), so deriving the request code from the reminder id is what gives
     * each reminder its own alarm slot, and re-creating the same intent later addresses that same
     * slot for replace/cancel. */
    private fun alarmIntent(reminderId: Long): PendingIntent {
        val intent = Intent(appContext, ReminderReceiver::class.java)
            .setAction(ReminderReceiver.ACTION_FIRE)
            .putExtra(ReminderReceiver.EXTRA_REMINDER_ID, reminderId)
        return PendingIntent.getBroadcast(
            appContext,
            requestCodeFor(reminderId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun scheduledIds(): Set<Long> =
        prefs.getStringSet(KEY_SCHEDULED_IDS, null).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()

    private fun rememberScheduled(reminderId: Long) = writeScheduledIds(scheduledIds() + reminderId)

    private fun forgetScheduled(reminderId: Long) {
        val ids = scheduledIds()
        if (reminderId in ids) writeScheduledIds(ids - reminderId)
    }

    private fun writeScheduledIds(ids: Set<Long>) {
        prefs.edit().putStringSet(KEY_SCHEDULED_IDS, ids.map { it.toString() }.toSet()).apply()
    }

    companion object {
        private const val TAG = "ReminderScheduler"
        private const val PREFS_NAME = "reminder_alarms"
        private const val KEY_SCHEDULED_IDS = "scheduled_ids"

        /** Whether reminders are delivered on time rather than inside the system's batching window. */
        fun canScheduleExact(context: Context): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true

        /** Room's autogenerated ids are small positive longs, so this is the id itself in practice;
         * folding the high bits in just keeps it well-defined for any `Long`. */
        internal fun requestCodeFor(reminderId: Long): Int = (reminderId xor (reminderId ushr 32)).toInt()
    }
}
