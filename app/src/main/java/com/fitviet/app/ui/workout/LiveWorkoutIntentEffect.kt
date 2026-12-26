package com.fitviet.app.ui.workout

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.util.Consumer

/**
 * W3-A — tapping the live "buổi tập đang diễn ra" notification opens the workout screen, also after
 * Android killed the app's process (before: the task came back on Home, one more tap on "Tiếp tục
 * buổi tập" away). The notification's content intent carries [EXTRA_OPEN_LIVE_WORKOUT].
 */
object LiveWorkoutIntent {
    const val EXTRA_OPEN_LIVE_WORKOUT = "com.fitviet.app.extra.OPEN_LIVE_WORKOUT"

    fun isOpenRequest(intent: Intent?): Boolean = intent?.getBooleanExtra(EXTRA_OPEN_LIVE_WORKOUT, false) == true

    /** The routes that already are the workout screen (nothing to do when one is on top). */
    fun isWorkoutRoute(route: String?): Boolean =
        route != null && (route == "workout" || route.startsWith("workout?") || route.startsWith("workout/"))

    /**
     * Pure decision, unit-tested: which plan day's session to reopen, or null to stay where the
     * user is — already on the workout screen (process alive, or the back stack was restored),
     * still onboarding, or no interrupted session with logged sets to resume.
     */
    fun planDayToOpen(currentRoute: String?, isOnboarding: Boolean, resumablePlanDayId: Long?): Long? = when {
        isOnboarding -> null
        isWorkoutRoute(currentRoute) -> null
        else -> resumablePlanDayId
    }
}

/**
 * Hands an "open the live workout" request — the launch intent (once; the flag survives
 * recreation and the extra is removed so a config change can't replay it) or a new intent while
 * FitViet is open — to [onOpenRequest].
 */
@Composable
fun LiveWorkoutIntentEffect(onOpenRequest: () -> Unit) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    val currentOnOpenRequest by rememberUpdatedState(onOpenRequest)
    var launchIntentHandled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(activity) {
        if (launchIntentHandled) return@LaunchedEffect
        launchIntentHandled = true
        if (!LiveWorkoutIntent.isOpenRequest(activity.intent)) return@LaunchedEffect
        activity.intent = Intent(activity.intent).apply { removeExtra(LiveWorkoutIntent.EXTRA_OPEN_LIVE_WORKOUT) }
        currentOnOpenRequest()
    }
    DisposableEffect(activity) {
        val listener = Consumer<Intent> { intent -> if (LiveWorkoutIntent.isOpenRequest(intent)) currentOnOpenRequest() }
        activity.addOnNewIntentListener(listener)
        onDispose { activity.removeOnNewIntentListener(listener) }
    }
}
