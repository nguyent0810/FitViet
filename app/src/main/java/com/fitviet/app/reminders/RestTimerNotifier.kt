package com.fitviet.app.reminders

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.util.Log
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.fitviet.app.FitVietApp
import com.fitviet.app.MainActivity
import com.fitviet.app.R
import com.fitviet.app.workoutlive.WorkoutLiveNotifier
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Owns the "Nghỉ giữa set" channel (high importance, vibrates) and the rest-over notification. */
object RestTimerNotifier {
    const val CHANNEL_ID = "rest_timer"
    private const val NOTIFICATION_ID = 0x5E57
    private const val TAG = "RestTimerNotifier"
    private const val ACCENT_ARGB = 0xFFB7F542.toInt()
    private val VIBRATION_PATTERN = longArrayOf(0L, 350L, 150L, 350L)

    /** Same contract as [ReminderNotifier.ensureChannel]: [strings] refreshes the user-visible texts
     * in the app language; without it the channel is only created if missing. */
    fun ensureChannel(context: Context, strings: Context? = null) {
        val manager = NotificationManagerCompat.from(context.applicationContext)
        runCatching {
            if (strings == null && manager.getNotificationChannel(CHANNEL_ID) != null) return
            val texts = strings ?: context
            val channel = NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName(texts.getString(R.string.rest_channel_name))
                .setDescription(texts.getString(R.string.rest_channel_description))
                .setVibrationEnabled(true)
                .setVibrationPattern(VIBRATION_PATTERN)
                .build()
            manager.createNotificationChannel(channel)
        }.onFailure { Log.w(TAG, "Could not create the rest channel", it) }
    }

    @SuppressLint("MissingPermission")
    fun notifyRestOver(context: Context, nextLabel: String?, languageIsEnglish: Boolean) {
        val appContext = context.applicationContext
        val strings = localizedContext(appContext, languageIsEnglish)
        ensureChannel(appContext, strings)
        if (!canPostRestNotifications(appContext)) return
        val text = nextLabel?.takeIf { it.isNotBlank() }?.let { strings.getString(R.string.rest_notification_text_next, it) }
            ?: strings.getString(R.string.rest_notification_text)
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_workout)
            .setColor(ACCENT_ARGB)
            .setContentTitle(strings.getString(R.string.rest_notification_title))
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVibrate(VIBRATION_PATTERN)
            .setDefaults(NotificationCompat.DEFAULT_SOUND)
            .setAutoCancel(true)
            .setTimeoutAfter(TIMEOUT_MILLIS)
            .setContentIntent(launchAppIntent(appContext))
            .build()
        try {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "Not allowed to post the rest notification", e)
        }
    }

    fun cancelShown(context: Context) {
        runCatching { NotificationManagerCompat.from(context.applicationContext).cancel(NOTIFICATION_ID) }
    }

    /** The app's own UI is on screen: it vibrates itself, so a heads-up notification would only
     * cover the set table. */
    fun isAppInForeground(): Boolean {
        val info = ActivityManager.RunningAppProcessInfo()
        ActivityManager.getMyMemoryState(info)
        return info.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
    }

    private fun launchAppIntent(context: Context): PendingIntent {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(context, NOTIFICATION_ID, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun localizedContext(context: Context, languageIsEnglish: Boolean): Context {
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(Locale.forLanguageTag(if (languageIsEnglish) "en" else "vi"))
        return context.createConfigurationContext(configuration)
    }

    /** A rest notification nobody saw within 10 minutes is stale. */
    private const val TIMEOUT_MILLIS = 10L * 60 * 1000
}

/** Target of [AlarmRestTimerAlarm]'s PendingIntent. Not exported. */
class RestTimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REST_OVER) return
        val inForeground = RestTimerNotifier.isAppInForeground()
        val nextLabel = intent.getStringExtra(EXTRA_NEXT_LABEL)
        val app = context.applicationContext as? FitVietApp
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                // W1-B: with no workout screen left to do it (process killed mid-rest), move the
                // live notification from the countdown to the next set.
                runCatching { WorkoutLiveNotifier.get(context).onRestAlarm() }
                    .onFailure { Log.w("RestTimerReceiver", "Could not refresh the live notification", it) }
                if (inForeground) return@launch
                val languageIsEnglish = if (app != null && app.isDatabaseUsable) {
                    runCatching { app.container.languageIsEnglish.first() }.getOrDefault(false)
                } else {
                    false
                }
                RestTimerNotifier.notifyRestOver(context, nextLabel, languageIsEnglish)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_REST_OVER = "com.fitviet.app.action.REST_OVER"
        const val EXTRA_NEXT_LABEL = "com.fitviet.app.extra.REST_NEXT_LABEL"
    }
}
