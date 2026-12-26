package com.fitviet.app.reminders

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.fitviet.app.domain.RestAlarmCommand
import com.fitviet.app.domain.RestAlarmPlanner

/**
 * P1-2 — the "rest is over" alarm that still fires when the app is in the background or the
 * screen is locked. [com.fitviet.app.ui.workout.WorkoutViewModel] arms it whenever a rest starts or
 * its deadline moves, and cancels it when the rest is skipped, the next set starts, or the session
 * ends. Behind an interface so ViewModel tests can record calls instead of touching AlarmManager.
 */
interface RestTimerAlarm {
    /** Arms (replacing any previous) the alarm for [deadlineElapsedMillis] on the
     * `SystemClock.elapsedRealtime` clock. [nextLabel] is shown in the notification (the upcoming
     * exercise), null for a generic message. */
    fun schedule(deadlineElapsedMillis: Long, nextLabel: String?)

    /** Drops the pending alarm and any rest notification already shown. */
    fun cancel()
}

/** No alarm at all — tests and previews. */
object NoOpRestTimerAlarm : RestTimerAlarm {
    override fun schedule(deadlineElapsedMillis: Long, nextLabel: String?) = Unit
    override fun cancel() = Unit
}

/**
 * [RestTimerAlarm] backed by `AlarmManager` (`ELAPSED_REALTIME_WAKEUP`). Exact when the user allowed
 * "Alarms & reminders" (Android 12+) — same check as [AlarmReminderScheduler]; otherwise an inexact
 * idle-allowed alarm, which the system may deliver late. The workout screen explains that case and
 * links to the setting.
 */
class AlarmRestTimerAlarm(context: Context) : RestTimerAlarm {
    private val appContext = context.applicationContext
    private val alarmManager: AlarmManager? = appContext.getSystemService(AlarmManager::class.java)

    @SuppressLint("ScheduleExactAlarm", "MissingPermission")
    override fun schedule(deadlineElapsedMillis: Long, nextLabel: String?) {
        val command = RestAlarmPlanner.plan(
            deadlineElapsedMillis = deadlineElapsedMillis,
            nowElapsedMillis = SystemClock.elapsedRealtime(),
            canScheduleExact = AlarmReminderScheduler.canScheduleExact(appContext),
        )
        when (command) {
            RestAlarmCommand.Cancel -> cancel()
            is RestAlarmCommand.Schedule -> runCatching {
                RestTimerNotifier.cancelShown(appContext)
                val operation = alarmIntent(nextLabel)
                val armedExact = command.exact && runCatching {
                    alarmManager?.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, command.triggerAtElapsedMillis, operation)
                }.isSuccess
                if (!armedExact) {
                    alarmManager?.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, command.triggerAtElapsedMillis, operation)
                }
            }.onFailure { Log.w(TAG, "Could not arm the rest alarm", it) }
        }
    }

    override fun cancel() {
        runCatching { alarmManager?.cancel(alarmIntent(null)) }
        RestTimerNotifier.cancelShown(appContext)
    }

    /** One fixed request code: only one rest can run at a time, so re-arming replaces it. */
    private fun alarmIntent(nextLabel: String?): PendingIntent {
        val intent = Intent(appContext, RestTimerReceiver::class.java)
            .setAction(RestTimerReceiver.ACTION_REST_OVER)
            .putExtra(RestTimerReceiver.EXTRA_NEXT_LABEL, nextLabel)
        return PendingIntent.getBroadcast(
            appContext,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private companion object {
        const val TAG = "RestTimerAlarm"
        const val REQUEST_CODE = 0x5E57
    }
}

/** True when rest notifications can reach the user: the runtime permission (Android 13+), the
 * app-level switch and the rest channel itself all allow it. */
fun canPostRestNotifications(context: Context): Boolean {
    val appContext = context.applicationContext
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) {
        return false
    }
    val manager = NotificationManagerCompat.from(appContext)
    if (!manager.areNotificationsEnabled()) return false
    val channel = manager.getNotificationChannel(RestTimerNotifier.CHANNEL_ID)
    return channel == null || channel.importance != NotificationManagerCompat.IMPORTANCE_NONE
}
