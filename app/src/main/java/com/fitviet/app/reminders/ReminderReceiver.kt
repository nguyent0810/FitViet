package com.fitviet.app.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.fitviet.app.FitVietApp
import com.fitviet.app.domain.shouldNotifyAt
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Receives the alarm armed by [AlarmReminderScheduler] for one reminder. The alarm only carries
 * the reminder's id, so the row is re-read here: the notification is posted only if the reminder
 * still exists and is genuinely due right now (enabled, today selected, not snoozed for today —
 * see [shouldNotifyAt]), and either way the reminder's next occurrence is armed afterwards, which
 * is what keeps the weekly chain going. W3-H: a due reminder then asks [ReminderSmartRules] what to
 * say, and stays quiet when today needs no nudge (already trained, "Tạm nghỉ", daily cap…).
 *
 * Not exported: only this app's own `PendingIntent` (sent by the system on its behalf) reaches it.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, NO_ID)
        if (reminderId == NO_ID) return
        val app = context.applicationContext as? FitVietApp ?: return
        // A database from a newer app version is not opened (see FitVietApp): nothing to do.
        if (!app.isDatabaseUsable) return

        // Room access must not run on the main thread a receiver is called on; goAsync() keeps the
        // broadcast (and the alarm's wake lock) alive until the work below has finished.
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val container = app.container
                val repository = container.remindersRepository
                val reminder = repository.getById(reminderId)
                val now = ZonedDateTime.now()
                if (reminder != null && shouldNotifyAt(reminder, now)) {
                    // W3-H: what to say (or whether to stay quiet) depends on today — see
                    // ReminderSmartRules. Anything failing here falls back to the plain reminder.
                    val prefs = ReminderPreferences.get(app)
                    val today = now.toLocalDate()
                    val decision = runCatching {
                        val context = ReminderContextLoader.load(
                            container = container,
                            reminderTime = LocalTime.of(reminder.hour, reminder.minute),
                            now = now,
                            alreadyNotifiedToday = prefs.notifiedOn(today),
                        )
                        ReminderSmartRules.decide(context)
                    }.onFailure { Log.w(TAG, "Reading today's context failed", it) }
                        .getOrElse { ReminderDecision.Post(ReminderMessage.General(weekNudge = null)) }
                    if (decision is ReminderDecision.Post) {
                        val languageIsEnglish = runCatching { container.languageIsEnglish.first() }.getOrDefault(false)
                        if (ReminderNotifier.notify(app, reminder, decision.message, languageIsEnglish)) prefs.markNotified(today)
                    } else {
                        Log.i(TAG, "Reminder $reminderId stays quiet: $decision")
                    }
                }
                // Re-reads the row once more: arms the next occurrence, or clears the alarm
                // bookkeeping if the reminder was deleted in the meantime.
                repository.reschedule(reminderId)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to handle reminder $reminderId", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_FIRE = "com.fitviet.app.action.REMINDER_FIRE"
        const val EXTRA_REMINDER_ID = "com.fitviet.app.extra.REMINDER_ID"

        private const val TAG = "ReminderReceiver"
        private const val NO_ID = -1L
    }
}
