package com.fitviet.app.workoutlive

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.fitviet.app.FitVietApp
import com.fitviet.app.MainActivity
import com.fitviet.app.R
import com.fitviet.app.util.sessionLabelText
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * W1-B — the ongoing "buổi tập đang diễn ra" notification. One per process ([get]).
 *
 * - No foreground service: the notification is posted on events (set logged, rest started or
 *   moved, rest over, session ended) and the system chronometer does the counting, so it keeps
 *   counting after the process is killed.
 * - Its own channel at default importance but with no sound and no vibration, and every post is
 *   silent and only alerts once. Default rather than low importance on purpose: a low channel
 *   lands in the collapsed "Silent" section where the set and the actions are hidden (checked on
 *   Android 12, `docs/ui/r2-live/`). The loud "hết giờ nghỉ" alert stays the job of
 *   [com.fitviet.app.reminders.RestTimerNotifier] on its own channel.
 * - Android 16 (API 36)+: platform ProgressStyle and a request to be promoted to a Live Update
 *   (status-bar chip, top of the shade, lock screen) when the user still allows promoted
 *   notifications for the app. Older versions get the standard template with a progress bar.
 * - Every published state is also saved in [WorkoutLiveStore] for [WorkoutLiveActionReceiver] and
 *   the rest alarm, which may run with no ViewModel left.
 */
class WorkoutLiveNotifier private constructor(context: Context) : WorkoutLiveSink {
    private val appContext = context.applicationContext
    private val store = WorkoutLiveStore(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val renderLock = Mutex()

    private sealed interface Request {
        data object None : Request
        data class Show(val state: WorkoutLiveState, val serial: Long) : Request
        data class Clear(val serial: Long) : Request
    }

    private val requests = MutableStateFlow<Request>(Request.None)
    private var serial = 0L

    @Volatile private var controls: WorkoutRestControls? = null
    @Volatile private var controlsOwner: Any? = null

    init {
        // Conflated and lightly debounced: stepping the weight five times posts once, and the
        // system's per-app notification rate limit is never hit.
        scope.launch {
            requests.collectLatest { request ->
                when (request) {
                    Request.None -> Unit
                    is Request.Show -> {
                        delay(UPDATE_DEBOUNCE_MILLIS)
                        render(request.state)
                    }
                    is Request.Clear -> renderLock.withLock { cancelShown() }
                }
            }
        }
    }

    override fun publish(state: WorkoutLiveState) {
        store.save(state)
        requests.value = Request.Show(state, ++serial)
    }

    override fun clear() {
        store.clear()
        requests.value = Request.Clear(++serial)
    }

    override fun attachControls(owner: Any, controls: WorkoutRestControls?) {
        if (controls != null) {
            controlsOwner = owner
            this.controls = controls
        } else if (controlsOwner === owner) {
            controlsOwner = null
            this.controls = null
        }
    }

    /** The live session's controls, or null when no workout screen is alive in this process. */
    fun currentControls(): WorkoutRestControls? = controls

    /** The rest alarm fired. With nobody alive to publish the next state, re-render what was saved:
     * a rest that ran out renders as the set that follows it. */
    suspend fun onRestAlarm() {
        if (controls != null) return
        val state = store.load() ?: return
        render(state)
    }

    /** A notification action arrived while no workout screen is alive (the process was killed or
     * is starting just for this broadcast): applies it to the saved state, re-arms or cancels the
     * rest alarm and re-posts. */
    suspend fun applyActionWithoutSession(action: String) {
        val resting = store.load() as? WorkoutLiveState.Resting ?: return
        val now = SystemClock.elapsedRealtime()
        val alarm = com.fitviet.app.reminders.AlarmRestTimerAlarm(appContext)
        val next: WorkoutLiveState = when (action) {
            WorkoutLiveActionReceiver.ACTION_ADD_REST -> resting.extendedBy(REST_EXTENSION_MILLIS, now).also {
                alarm.schedule(it.restEndsAtElapsedMillis, it.next?.exerciseNameVi)
            }
            WorkoutLiveActionReceiver.ACTION_SKIP_REST -> resting.afterRest().also { alarm.cancel() }
            else -> return
        }
        store.save(next)
        render(next)
    }

    @SuppressLint("MissingPermission") // checked by canPostLiveNotification
    private suspend fun render(state: WorkoutLiveState) = renderLock.withLock {
        val english = languageIsEnglish()
        val strings = localizedContext(appContext, english)
        ensureChannel(appContext, strings)
        if (!canPostLiveNotification(appContext)) return@withLock
        val manager = NotificationManagerCompat.from(appContext)
        val content = LiveNotificationMapper.map(
            state = state,
            texts = LiveTexts.from(strings, english),
            english = english,
            nowElapsedMillis = SystemClock.elapsedRealtime(),
            nowWallMillis = System.currentTimeMillis(),
            sessionTitle = { strings.resources.sessionLabelText(it) },
        )
        val presentation = LivePresentation.of(Build.VERSION.SDK_INT, runCatching { manager.canPostPromotedNotifications() }.getOrDefault(false))
        val notification = build(strings, content, presentation)
        try {
            manager.notify(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "Not allowed to post the live workout notification", e)
        } catch (e: RuntimeException) {
            Log.w(TAG, "Could not post the live workout notification", e)
        }
    }

    private fun build(strings: Context, content: LiveNotificationContent, presentation: LivePresentation) =
        NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_workout)
            .setColor(ACCENT_ARGB)
            .setContentTitle(content.title)
            .setContentText(content.text)
            .setSubText(content.subText)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(true)
            .setWhen(content.chronometerBaseWallMillis)
            .setUsesChronometer(true)
            .setChronometerCountDown(content.chronometerCountDown)
            .setTimeoutAfter(STALE_TIMEOUT_MILLIS)
            .setContentIntent(openWorkoutIntent(appContext))
            .apply {
                content.shortCriticalText?.let(::setShortCriticalText)
                if (content.showRestActions) {
                    addAction(R.drawable.ic_live_add_time, strings.getString(R.string.w1b_live_action_add), actionIntent(WorkoutLiveActionReceiver.ACTION_ADD_REST))
                    addAction(R.drawable.ic_live_skip, strings.getString(R.string.w1b_live_action_skip), actionIntent(WorkoutLiveActionReceiver.ACTION_SKIP_REST))
                }
                if (content.progressMax > 0) {
                    if (presentation.useProgressStyle && content.segments.isNotEmpty()) {
                        setStyle(
                            NotificationCompat.ProgressStyle()
                                .setProgressSegments(content.segments.map { NotificationCompat.ProgressStyle.Segment(it).setColor(ACCENT_ARGB) })
                                .setStyledByProgress(true)
                                .setProgress(content.progress),
                        )
                    } else {
                        setProgress(content.progressMax, content.progress, false)
                    }
                }
                if (presentation.requestPromoted) setRequestPromotedOngoing(true)
            }
            .build()

    private fun actionIntent(action: String): PendingIntent {
        val intent = Intent(appContext, WorkoutLiveActionReceiver::class.java).setAction(action)
        val requestCode = if (action == WorkoutLiveActionReceiver.ACTION_ADD_REST) REQUEST_ADD else REQUEST_SKIP
        return PendingIntent.getBroadcast(appContext, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun cancelShown() {
        try {
            NotificationManagerCompat.from(appContext).cancel(NOTIFICATION_ID)
        } catch (e: RuntimeException) {
            Log.w(TAG, "Could not cancel the live workout notification", e)
        }
    }

    private suspend fun languageIsEnglish(): Boolean {
        val app = appContext as? FitVietApp ?: return false
        if (!app.isDatabaseUsable) return false
        return runCatching { app.container.languageIsEnglish.first() }.getOrDefault(false)
    }

    companion object {
        const val CHANNEL_ID = "workout_live"
        private const val NOTIFICATION_ID = 0x11FE
        private const val REQUEST_ADD = 0x11F1
        private const val REQUEST_SKIP = 0x11F2
        private const val TAG = "WorkoutLiveNotifier"
        private const val ACCENT_ARGB = 0xFFB7F542.toInt()
        private const val UPDATE_DEBOUNCE_MILLIS = 150L

        /** Same step as the workout screen's "+15 giây". */
        const val REST_EXTENSION_MILLIS = 15_000L

        /** A live notification not updated for 3 hours belongs to a session nobody came back to. */
        private const val STALE_TIMEOUT_MILLIS = 3L * 60 * 60 * 1000

        @Volatile private var instance: WorkoutLiveNotifier? = null

        fun get(context: Context): WorkoutLiveNotifier =
            instance ?: synchronized(this) { instance ?: WorkoutLiveNotifier(context).also { instance = it } }

        /** Creates the channel if missing; with [strings], also refreshes its texts in the app language. */
        fun ensureChannel(context: Context, strings: Context? = null) {
            val manager = NotificationManagerCompat.from(context.applicationContext)
            runCatching {
                if (strings == null && manager.getNotificationChannel(CHANNEL_ID) != null) return
                val texts = strings ?: context
                val channel = NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                    .setName(texts.getString(R.string.w1b_live_channel_name))
                    .setDescription(texts.getString(R.string.w1b_live_channel_description))
                    .setVibrationEnabled(false)
                    .setSound(null, null)
                    .setShowBadge(false)
                    .build()
                manager.createNotificationChannel(channel)
            }.onFailure { Log.w(TAG, "Could not create the live workout channel", it) }
        }

        /** The runtime permission (Android 13+), the app switch and this channel all allow it. */
        fun canPostLiveNotification(context: Context): Boolean {
            val appContext = context.applicationContext
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                return false
            }
            val manager = NotificationManagerCompat.from(appContext)
            if (!manager.areNotificationsEnabled()) return false
            val channel = manager.getNotificationChannel(CHANNEL_ID)
            return channel == null || channel.importance != NotificationManagerCompat.IMPORTANCE_NONE
        }

        /**
         * Brings the app back. The launcher intent resumes the existing task as it was (the workout
         * screen on top); after the process was killed the system restores that back stack and
         * the session resumes from Room (P0-1), and with no task left Home offers "Tiếp tục buổi tập".
         */
        private fun openWorkoutIntent(context: Context): PendingIntent {
            val intent = (
                context.packageManager.getLaunchIntentForPackage(context.packageName)
                    ?: Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                // W3-A — after process death the app reopens the workout screen, not Home
                // (ui/workout/LiveWorkoutIntentEffect). With the process alive the task simply
                // comes forward as before.
                .putExtra(com.fitviet.app.ui.workout.LiveWorkoutIntent.EXTRA_OPEN_LIVE_WORKOUT, true)
            return PendingIntent.getActivity(context, NOTIFICATION_ID, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        private fun localizedContext(context: Context, english: Boolean): Context {
            val configuration = Configuration(context.resources.configuration)
            configuration.setLocale(Locale.forLanguageTag(if (english) "en" else "vi"))
            return context.createConfigurationContext(configuration)
        }
    }
}
