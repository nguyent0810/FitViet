package com.fitviet.app.shortcuts

import android.content.Context
import android.util.Log
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.fitviet.app.R
import com.fitviet.app.data.AppContainer
import com.fitviet.app.reminders.localizedStrings
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/** One app shortcut as published: which target, and whether "today" means resuming a session. */
data class ShortcutSpec(
    val target: QuickTarget,
    @StringRes val shortLabel: Int,
    @StringRes val longLabel: Int,
    @DrawableRes val icon: Int,
)

/**
 * W3-H — the long-press menu on the launcher icon: "Bắt đầu buổi hôm nay" (or "Tiếp tục buổi đang
 * dở" while one is open), "Buổi tập trống", "Ghi bữa ăn", "Cập nhật cân nặng".
 *
 * Published as dynamic shortcuts rather than a static `res/xml/shortcuts.xml`, deliberately:
 * - static labels follow the *system* language, while FitViet has its own in-app language (a
 *   Vietnamese UI on an English phone would show English shortcuts);
 * - static shortcut intents must name the package literally, which breaks for every
 *   `applicationIdSuffix` build (benchmark, test installs);
 * - the first entry changes with the user's state (resume vs start).
 * Dynamic shortcuts exist from the first app start, and are removed while onboarding is pending
 * (they would only lead back to it).
 */
object AppShortcuts {
    private const val TAG = "AppShortcuts"
    private val started = AtomicBoolean(false)

    /** The shortcuts to publish, in rank order. Pure, for tests. */
    fun specs(onboarded: Boolean, hasOpenSession: Boolean): List<ShortcutSpec> {
        if (!onboarded) return emptyList()
        val today = if (hasOpenSession) {
            ShortcutSpec(QuickTarget.TODAY, R.string.w3h_shortcut_resume_short, R.string.w3h_shortcut_resume_long, R.drawable.w3h_shortcut_today)
        } else {
            ShortcutSpec(QuickTarget.TODAY, R.string.w3h_shortcut_today_short, R.string.w3h_shortcut_today_long, R.drawable.w3h_shortcut_today)
        }
        return listOf(
            today,
            ShortcutSpec(QuickTarget.EMPTY_WORKOUT, R.string.w3h_shortcut_empty_short, R.string.w3h_shortcut_empty_long, R.drawable.w3h_shortcut_empty),
            ShortcutSpec(QuickTarget.LOG_MEAL, R.string.w3h_shortcut_meal_short, R.string.w3h_shortcut_meal_long, R.drawable.w3h_shortcut_meal),
            ShortcutSpec(QuickTarget.LOG_WEIGHT, R.string.w3h_shortcut_weight_short, R.string.w3h_shortcut_weight_long, R.drawable.w3h_shortcut_weight),
        )
    }

    /** Keeps the shortcuts in step with onboarding, the in-app language and an open session.
     * Started once per process from [AppContainer]. */
    fun start(context: Context, container: AppContainer, scope: CoroutineScope) {
        if (!started.compareAndSet(false, true)) return
        val app = context.applicationContext
        scope.launch {
            runCatching { container.databaseReady.await() }
            combine(
                container.onboardingRepository.isOnboardingCompleted(),
                container.languageIsEnglish,
                container.workoutRepository.observeResumableSession(System.currentTimeMillis()),
            ) { onboarded, english, open -> Triple(onboarded, english, open != null) }
                .distinctUntilChanged()
                .catch { Log.w(TAG, "Shortcut inputs failed", it) }
                .collect { (onboarded, english, hasOpen) -> publish(app, specs(onboarded, hasOpen), english) }
        }
    }

    private fun publish(context: Context, specs: List<ShortcutSpec>, english: Boolean) {
        runCatching {
            if (specs.isEmpty()) {
                ShortcutManagerCompat.removeAllDynamicShortcuts(context)
                return
            }
            val strings = localizedStrings(context, english)
            val max = ShortcutManagerCompat.getMaxShortcutCountPerActivity(context).coerceAtLeast(1)
            val shortcuts = specs.take(max).mapIndexed { rank, spec ->
                ShortcutInfoCompat.Builder(context, spec.target.shortcutId ?: spec.target.key)
                    .setShortLabel(strings.getString(spec.shortLabel))
                    .setLongLabel(strings.getString(spec.longLabel))
                    .setIcon(IconCompat.createWithResource(context, spec.icon))
                    .setIntent(ShortcutLinks.intent(context, spec.target))
                    .setRank(rank)
                    .build()
            }
            ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts)
        }.onFailure { Log.w(TAG, "Publishing app shortcuts failed", it) }
    }
}
