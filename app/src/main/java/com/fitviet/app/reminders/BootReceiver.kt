package com.fitviet.app.reminders

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.fitviet.app.FitVietApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Re-arms every reminder alarm when the system has dropped or invalidated them:
 * - `BOOT_COMPLETED` — `AlarmManager` alarms don't survive a reboot;
 * - `MY_PACKAGE_REPLACED` — nor an app update;
 * - `TIME_SET` / `TIMEZONE_CHANGED` — alarms are armed for an absolute instant, so "07:00 local"
 *   has to be recomputed once the wall clock or the time zone moves;
 * - "Alarms & reminders" access granted (Android 12+) — alarms armed before that are inexact.
 *
 * (A force-stop also clears alarms, but nothing is broadcast for it — that case is covered by
 * `AppContainer` re-arming everything on each app start.)
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // The receiver is exported (see the manifest), so only react to the system broadcasts it
        // is meant for. All of them are protected actions that ordinary apps cannot send.
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
            -> Unit
            else -> return
        }
        val app = context.applicationContext as? FitVietApp ?: return
        // A database from a newer app version is not opened (see FitVietApp): nothing to do.
        if (!app.isDatabaseUsable) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                app.container.remindersRepository.rescheduleAll()
            } catch (e: Exception) {
                Log.w(TAG, "Failed to reschedule reminders after ${intent.action}", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        const val TAG = "BootReceiver"
    }
}
