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
import com.fitviet.app.domain.REMINDER_DELIVERED
import com.fitviet.app.domain.shouldNotifyAt
import com.fitviet.app.domain.triggerToArm
import java.time.ZonedDateTime

/**
 * Turns reminder rows into real system alarms. Kept behind an interface so
 * [com.fitviet.app.data.repository.RemindersRepository] can be unit-tested on the plain JVM with a
 * recording fake instead of `AlarmManager`.
 */
interface ReminderScheduler {
    /** (Re)arms the single alarm for [reminder]'s next occurrence, replacing any alarm already set
     * for it; one that is due but not delivered yet is kept (see [triggerToArm]). Leaves nothing armed when the reminder has no upcoming occurrence (disabled, or no
     * day selected). */
    fun schedule(reminder: ReminderEntity)

    /** Cancels the alarm for [reminderId], if one is set. Safe to call for unknown ids. */
    fun cancel(reminderId: Long)

    /** Called when [reminder]'s alarm is delivered: whether to notify now. True only once per
     * occurrence. */
    fun claimDelivery(reminder: ReminderEntity): Boolean

    /** Re-reads every reminder and re-arms each one, and cancels alarms that belong to reminders
     * which no longer exist. Used on app start, after boot/app-update/clock changes (the system
     * drops or invalidates alarms then), and after bulk changes such as an app reset or restore. */
    suspend fun rescheduleAll()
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
 * The ids that currently have an alarm, and its trigger time, are mirrored in a small
 * `SharedPreferences` file so [rescheduleAll] can cancel alarms whose reminder row has since been
 * deleted behind the scheduler's back (app reset, restore from backup), and can tell an alarm that
 * is still waiting to be delivered from one that has been.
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
            val triggerAt = triggerToArm(reminder, now(), armedTimes()[reminder.id])
            cancel(reminder.id)
            if (triggerAt == null) return
            val triggerMillis = triggerAt.toInstant().toEpochMilli()
            val armed = runCatching {
                val operation = alarmIntent(reminder.id)
                val exact = canScheduleExact(appContext) && runCatching {
                    alarmManager?.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, operation)
                }.isSuccess
                if (!exact) alarmManager?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, operation)
            }.onFailure { Log.w(TAG, "Could not schedule reminder ${reminder.id}", it) }.isSuccess
            if (armed && alarmManager != null) rememberArmed(reminder.id, triggerMillis)
        }
    }

    override fun claimDelivery(reminder: ReminderEntity): Boolean = synchronized(lock) {
        val notify = shouldNotifyAt(reminder, now(), armedTimes()[reminder.id])
        if (notify) rememberArmed(reminder.id, REMINDER_DELIVERED)
        notify
    }

    override fun cancel(reminderId: Long) {
        synchronized(lock) {
            runCatching { alarmManager?.cancel(alarmIntent(reminderId)) }
                .onFailure { Log.w(TAG, "Could not cancel reminder $reminderId", it) }
            writeArmedTimes(armedTimes() - reminderId)
        }
    }

    override suspend fun rescheduleAll() {
        val reminders = reminderDao.getAllOnce()
        synchronized(lock) {
            val liveIds = reminders.map { it.id }.toSet()
            (armedTimes().keys - liveIds).forEach { cancel(it) }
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

    /** Reminder id to trigger time, stored as `id:millis`. Older app versions stored only the id:
     * those read as a null time. */
    private fun armedTimes(): Map<Long, Long?> =
        prefs.getStringSet(KEY_SCHEDULED_IDS, null).orEmpty().mapNotNull { entry ->
            entry.substringBefore(':').toLongOrNull()?.let { it to entry.substringAfter(':', "").toLongOrNull() }
        }.toMap()

    private fun rememberArmed(reminderId: Long, triggerMillis: Long) =
        writeArmedTimes(armedTimes() + (reminderId to triggerMillis))

    private fun writeArmedTimes(times: Map<Long, Long?>) {
        val entries = times.map { (id, millis) -> if (millis == null) "$id" else "$id:$millis" }.toSet()
        prefs.edit().putStringSet(KEY_SCHEDULED_IDS, entries).apply()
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
