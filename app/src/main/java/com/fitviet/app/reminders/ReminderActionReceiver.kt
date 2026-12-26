package com.fitviet.app.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import java.time.LocalDate

/**
 * W3-H — "Để mai" on a reminder notification: closes it and makes sure nothing else nudges today
 * (the daily cap is marked even for a preview notification, which normally doesn't count). No
 * judgement, no follow-up: the next reminder comes on its next day as usual.
 *
 * Not exported: only this app's own `PendingIntent` reaches it.
 */
class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_LATER) return
        val tag = intent.getStringExtra(EXTRA_NOTIFICATION_TAG)
        val id = intent.getIntExtra(EXTRA_NOTIFICATION_ID, NO_ID)
        if (id != NO_ID) NotificationManagerCompat.from(context).cancel(tag, id)
        ReminderPreferences.get(context).markNotified(LocalDate.now())
    }

    companion object {
        const val ACTION_LATER = "com.fitviet.app.action.REMINDER_LATER"
        const val EXTRA_NOTIFICATION_TAG = "com.fitviet.app.extra.NOTIFICATION_TAG"
        const val EXTRA_NOTIFICATION_ID = "com.fitviet.app.extra.NOTIFICATION_ID"
        private const val NO_ID = Int.MIN_VALUE
    }
}
