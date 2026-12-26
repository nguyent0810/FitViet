package com.fitviet.app.widget

import android.content.Context
import android.content.SharedPreferences
import com.fitviet.app.domain.ThisWeek
import com.fitviet.app.domain.TodayMonthlyPlanCard
import com.fitviet.app.domain.WeekDayCellState
import com.fitviet.app.domain.WeekOutcome
import com.fitviet.app.domain.WeekStreakState
import java.time.DayOfWeek
import java.time.LocalDate

/** Fixed content for the widget-picker previews and for the rare case the database can't be opened. */
internal object WidgetSamples {
    private fun english(context: Context): Boolean = context.resources.configuration.locales[0].language == "en"

    /** A typical mid-week day: "Thân trên A", 2 of 4 sessions, a 5-week streak. */
    fun preview(context: Context): WidgetSnapshot {
        val today = LocalDate.now()
        val monday = today.with(DayOfWeek.MONDAY)
        val streak = WeekStreakState(
            weeks = 5,
            best = 7,
            buffers = 1,
            weeksToNextBuffer = 3,
            thisWeek = ThisWeek(monday, sessions = 2, required = 4, goal = 4, outcome = WeekOutcome.PENDING, daysLeft = 4),
            runStart = monday.minusWeeks(5),
            activePause = null,
            recentWeeks = emptyList(),
            hasHistory = true,
        )
        val inputs = WidgetInputs(
            onboardingCompleted = true,
            today = TodayMonthlyPlanCard.Training(dayId = 0, sessionType = "Upper A", exerciseCount = 6, estimatedDurationMinutes = 50),
            tomorrow = TodayMonthlyPlanCard.RestDay,
            resumable = null,
            streak = streak,
            weekDays = listOf(
                WeekDayCellState.DONE, WeekDayCellState.EMPTY, WeekDayCellState.DONE, WeekDayCellState.TODAY_PENDING,
                WeekDayCellState.UPCOMING, WeekDayCellState.UPCOMING, WeekDayCellState.UPCOMING,
            ),
            kcalEaten = 1240,
            kcalGoal = 2300,
        )
        return WidgetSnapshot(inputs, english(context))
    }

    /** The database can't be used (a newer app version wrote it): just offer to open the app. */
    fun unavailable(context: Context): WidgetSnapshot {
        val today = LocalDate.now()
        val inputs = WidgetInputs(
            onboardingCompleted = false,
            today = TodayMonthlyPlanCard.NoPlan,
            tomorrow = TodayMonthlyPlanCard.NoPlan,
            resumable = null,
            streak = WeekStreakState.empty(today, goal = 3),
            weekDays = emptyList(),
            kcalEaten = 0,
            kcalGoal = 1,
        )
        return WidgetSnapshot(inputs, english(context))
    }
}

/** Small widget bookkeeping (SharedPreferences `widgets.xml`, not part of the backup). */
internal class WidgetPreferences(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences("widgets", Context.MODE_PRIVATE)

    /** The finish-screen invite to pin a widget is shown once, ever. */
    var pinInviteShown: Boolean
        get() = prefs.getBoolean(KEY_PIN_INVITE_SHOWN, false)
        set(value) = prefs.edit().putBoolean(KEY_PIN_INVITE_SHOWN, value).apply()

    /** App update time + locale the generated previews were last published for. */
    var previewStamp: String?
        get() = prefs.getString(KEY_PREVIEW_STAMP, null)
        set(value) = prefs.edit().putString(KEY_PREVIEW_STAMP, value).apply()

    private companion object {
        const val KEY_PIN_INVITE_SHOWN = "pin_invite_shown"
        const val KEY_PREVIEW_STAMP = "preview_stamp"
    }
}
