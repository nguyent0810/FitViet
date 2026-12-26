package com.fitviet.app.workoutlive

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * W1-B — "+15 giây" and "Bỏ qua" on the live notification. Not exported; only the notification's
 * own explicit PendingIntents reach it.
 *
 * With the workout screen alive in this process the action goes to its rest timer (the same code
 * path as the on-screen buttons, so the screen, the alarm and the notification all follow). With
 * no screen alive (the process was killed mid-rest and started again just for this broadcast) the
 * saved state is updated directly and the rest alarm re-armed or cancelled, so the alarm still
 * rings at the right time.
 */
class WorkoutLiveActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != ACTION_ADD_REST && action != ACTION_SKIP_REST) return
        val notifier = WorkoutLiveNotifier.get(context)
        val controls = notifier.currentControls()
        if (controls != null) {
            // onReceive runs on the main thread, where the ViewModel expects to be called.
            if (action == ACTION_ADD_REST) controls.addRestTime() else controls.skipRest()
            return
        }
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                notifier.applyActionWithoutSession(action)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_ADD_REST = "com.fitviet.app.action.LIVE_ADD_REST"
        const val ACTION_SKIP_REST = "com.fitviet.app.action.LIVE_SKIP_REST"
    }
}
