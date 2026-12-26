package com.fitviet.app.reminders

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.fitviet.app.MainActivity
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ReminderEntity
import com.fitviet.app.shortcuts.QuickTarget
import com.fitviet.app.shortcuts.ShortcutLinks

/** Owns the "workout reminders" notification channel and posts the reminder notification. */
object ReminderNotifier {
    const val CHANNEL_ID = "workout_reminders"

    private const val TAG = "ReminderNotifier"

    /** Namespaces reminder notifications so their ids (derived from the reminder id) can never
     * collide with any other notification this app might post later. */
    private const val NOTIFICATION_TAG = "workout_reminder"

    /** `HrColors.Accent` (#B7F542) as an ARGB int — tints the small icon in the shade. */
    private const val ACCENT_ARGB = 0xFFB7F542.toInt()

    /** Request code of the "Bắt đầu" activity intent (the body tap uses 0). */
    private const val REQUEST_START = 1

    /**
     * Makes sure the reminders channel exists. Idempotent — called from `FitVietApp.onCreate`,
     * from the Reminders screen, and again right before posting.
     *
     * [strings] is a context whose resources are in the in-app language (an activity, or the
     * localized context [notify] builds). When given, the channel's user-visible name/description
     * are also refreshed to that language — re-creating a channel with the same id only updates
     * those texts, never what the user changed in system settings. Without it the channel is
     * created only if missing and an existing one is left untouched: the bare application context
     * follows the *system* language on Android 12 and below, and must not overwrite a name that
     * was already set in the app's language.
     */
    fun ensureChannel(context: Context, strings: Context? = null) {
        val manager = NotificationManagerCompat.from(context.applicationContext)
        runCatching {
            if (strings == null && manager.getNotificationChannel(CHANNEL_ID) != null) return
            val texts = strings ?: context
            val channel = NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(texts.getString(R.string.reminders_channel_name))
                .setDescription(texts.getString(R.string.reminders_channel_description))
                .build()
            manager.createNotificationChannel(channel)
        }.onFailure { Log.w(TAG, "Could not create the reminders channel", it) }
    }

    /**
     * True when a reminder notification would actually reach the user: the runtime
     * `POST_NOTIFICATIONS` permission is granted (Android 13+), notifications aren't switched off
     * for the app, and the reminders channel itself isn't blocked. Used both as the guard before
     * posting and by the Reminders screen to decide whether to show its warning card.
     */
    fun canPostNotifications(context: Context): Boolean {
        val appContext = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        val manager = NotificationManagerCompat.from(appContext)
        if (!manager.areNotificationsEnabled()) return false
        val channel = manager.getNotificationChannel(CHANNEL_ID)
        return channel == null || channel.importance != NotificationManager.IMPORTANCE_NONE
    }

    /**
     * Posts the reminder notification for [reminder] saying [message] (W3-H: today's session, an
     * unfinished one, or a week nudge — see [ReminderSmartRules]), or silently does nothing when
     * notifications are unavailable (see [canPostNotifications]). Returns whether it was posted.
     *
     * [languageIsEnglish] is the persisted in-app language. It is applied explicitly because this
     * runs from a broadcast receiver with only the application context, and on Android 12 and
     * below AppCompat's per-app language is applied to activities only — without this the
     * notification would come out in the system language instead of the app's.
     *
     * Actions: "Bắt đầu" (or "Tiếp tục" for an unfinished session) opens the workout through the
     * same deep link as the app shortcuts; "Để mai" just closes it (and, being past the daily cap,
     * nothing else comes today). Tapping the body opens the app as its launcher icon would.
     */
    // The permission is checked through canPostNotifications(), which lint can't see into.
    @SuppressLint("MissingPermission")
    fun notify(context: Context, reminder: ReminderEntity, message: ReminderMessage, languageIsEnglish: Boolean): Boolean {
        val appContext = context.applicationContext
        val strings = localizedStrings(appContext, languageIsEnglish)
        ensureChannel(appContext, strings)
        if (!canPostNotifications(appContext)) return false

        val text = strings.resources.reminderText(message, reminder.label)
        val notificationId = notificationIdFor(reminder.id)
        val (startTarget, startDayId) = when (message) {
            is ReminderMessage.Resume -> QuickTarget.PLAN_DAY to message.session.monthlyPlanDayId
            else -> QuickTarget.TODAY to -1L
        }
        val startLabel = strings.getString(
            if (message is ReminderMessage.Resume) R.string.w3h_notif_action_resume else R.string.w3h_notif_action_start,
        )
        val startIntent = PendingIntent.getActivity(
            appContext,
            REQUEST_START,
            ShortcutLinks.intent(appContext, startTarget, startDayId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val laterIntent = PendingIntent.getBroadcast(
            appContext,
            notificationId,
            Intent(appContext, ReminderActionReceiver::class.java)
                .setAction(ReminderActionReceiver.ACTION_LATER)
                .putExtra(ReminderActionReceiver.EXTRA_NOTIFICATION_TAG, NOTIFICATION_TAG)
                .putExtra(ReminderActionReceiver.EXTRA_NOTIFICATION_ID, notificationId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_workout)
            .setColor(ACCENT_ARGB)
            .setContentTitle(text.title)
            .setContentText(text.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text.body))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(launchAppIntent(appContext))
            .addAction(0, startLabel, startIntent)
            .addAction(0, strings.getString(R.string.w3h_notif_action_later), laterIntent)
            .build()
        return try {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_TAG, notificationId, notification)
            true
        } catch (e: SecurityException) {
            // The permission was revoked between the check above and this call.
            Log.w(TAG, "Not allowed to post the reminder notification", e)
            false
        }
    }

    /** Tapping the notification opens (or brings forward) the app exactly as its launcher icon
     * would. */
    private fun launchAppIntent(context: Context): PendingIntent {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun notificationIdFor(reminderId: Long): Int = (reminderId xor (reminderId ushr 32)).toInt()
}
