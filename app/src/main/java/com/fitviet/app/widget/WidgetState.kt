package com.fitviet.app.widget

import com.fitviet.app.data.repository.ResumableWorkout
import com.fitviet.app.domain.KcalSummary
import com.fitviet.app.domain.TodayMonthlyPlanCard
import com.fitviet.app.domain.WeekDayCellState
import com.fitviet.app.domain.WeekStreakState

/**
 * W2-A — everything the two home-screen widgets show, read from the app's repositories at one moment
 * (see [WidgetDataSource]). Kept free of Android types so [WidgetStateBuilder] is a plain JVM unit.
 */
data class WidgetInputs(
    val onboardingCompleted: Boolean,
    val today: TodayMonthlyPlanCard,
    /** Tomorrow's row of the active plan, for "Hôm nay nghỉ, mai: …". */
    val tomorrow: TodayMonthlyPlanCard,
    /** An open (not stale) session, which wins over today's plan: the widget offers to continue it. */
    val resumable: ResumableWorkout?,
    val streak: WeekStreakState,
    /** Monday to Sunday of the current week, see [com.fitviet.app.domain.WeekDayCellCalculator]. */
    val weekDays: List<WeekDayCellState>,
    val kcalEaten: Int,
    val kcalGoal: Int,
)

/** What tomorrow holds, phrased on rest and finished days. */
sealed interface TomorrowPlan {
    data class Training(val sessionType: String) : TomorrowPlan
    data object Rest : TomorrowPlan

    /** No plan row for tomorrow (the block ends today, or there is no plan). Nothing is shown. */
    data object Unknown : TomorrowPlan
}

/** The "Hôm nay" widget's main content. Each case has exactly one tap target. */
sealed interface TodayContent {
    /** Fresh install: onboarding not finished. Tap opens the app (onboarding). */
    data object Welcome : TodayContent

    /** A session is open: "Đang tập dở" and a "Tiếp tục" button that resumes it. */
    data class InProgress(val dayLabel: String, val setCount: Int, val monthlyPlanDayId: Long) : TodayContent

    /** Today's planned session: name, exercises, minutes and a "Tập" button. */
    data class Training(
        val dayId: Long,
        val sessionType: String,
        val exerciseCount: Int,
        val minutes: Int,
    ) : TodayContent

    /** Today's session is finished. */
    data class Done(val sessionType: String, val tomorrow: TomorrowPlan) : TodayContent

    /** A rest day in the plan: "Hôm nay nghỉ, mai: …". */
    data class Rest(val tomorrow: TomorrowPlan) : TodayContent

    /** A training day with no exercises left after exclusions; tap opens the day in the app. */
    data class Unavailable(val dayId: Long, val sessionType: String) : TodayContent

    /** Onboarded but no active plan. Tap opens Home, whose empty state creates one. */
    data object NoPlan : TodayContent

    /** The active plan's last day is behind us. Tap opens Home. */
    data object PlanFinished : TodayContent
}

data class TodayWidgetModel(
    val content: TodayContent,
    /** Kcal eaten against today's target; null before onboarding (no target worth showing). */
    val kcal: KcalSummary?,
)

data class WeekWidgetModel(
    val onboarded: Boolean,
    /** Sessions done this calendar week. */
    val sessions: Int,
    /** What the ring counts towards ([com.fitviet.app.domain.ThisWeek.target]). */
    val target: Int,
    /** Consecutive met weeks (the shared week streak, same number as Home and Progress). */
    val streakWeeks: Int,
    val bestWeeks: Int,
    val buffers: Int,
    /** "Tạm nghỉ" covers today. */
    val paused: Boolean,
    /** This week's requirement is already met. */
    val weekMet: Boolean,
    /** No completed session yet, ever: the copy invites the first one instead of showing zeros. */
    val firstWeek: Boolean,
    val days: List<WeekDayCellState>,
) {
    /** 0..1 for drawing; never overfull. */
    val fraction: Float get() = if (target <= 0) 0f else (sessions.toFloat() / target).coerceIn(0f, 1f)
    val remaining: Int get() = (target - sessions).coerceAtLeast(0)
}

/**
 * Turns [WidgetInputs] into what each widget draws. Pure, so every state (planned day, rest day,
 * session in progress, before onboarding, …) is covered by `WidgetStateBuilderTest`.
 */
object WidgetStateBuilder {
    fun today(inputs: WidgetInputs): TodayWidgetModel {
        if (!inputs.onboardingCompleted) return TodayWidgetModel(TodayContent.Welcome, kcal = null)
        val resumable = inputs.resumable
        val content = if (resumable != null) {
            TodayContent.InProgress(resumable.dayLabel, resumable.setCount, resumable.monthlyPlanDayId)
        } else {
            when (val card = inputs.today) {
                is TodayMonthlyPlanCard.Training ->
                    TodayContent.Training(card.dayId, card.sessionType, card.exerciseCount, card.estimatedDurationMinutes)
                is TodayMonthlyPlanCard.Completed -> TodayContent.Done(card.sessionType, tomorrowOf(inputs.tomorrow))
                TodayMonthlyPlanCard.RestDay -> TodayContent.Rest(tomorrowOf(inputs.tomorrow))
                is TodayMonthlyPlanCard.Unavailable -> TodayContent.Unavailable(card.dayId, card.sessionType)
                TodayMonthlyPlanCard.NoPlan -> TodayContent.NoPlan
                TodayMonthlyPlanCard.PlanFinished -> TodayContent.PlanFinished
            }
        }
        return TodayWidgetModel(content, KcalSummary.of(inputs.kcalEaten, inputs.kcalGoal))
    }

    fun week(inputs: WidgetInputs): WeekWidgetModel {
        val streak = inputs.streak
        val thisWeek = streak.thisWeek
        return WeekWidgetModel(
            onboarded = inputs.onboardingCompleted,
            sessions = thisWeek.sessions,
            target = thisWeek.target,
            streakWeeks = streak.weeks,
            bestWeeks = streak.best,
            buffers = streak.buffers,
            paused = streak.isPaused,
            weekMet = thisWeek.required > 0 && thisWeek.sessions >= thisWeek.required,
            firstWeek = !streak.hasHistory,
            days = inputs.weekDays,
        )
    }

    private fun tomorrowOf(card: TodayMonthlyPlanCard): TomorrowPlan = when (card) {
        is TodayMonthlyPlanCard.Training -> TomorrowPlan.Training(card.sessionType)
        // Tomorrow can't be "completed" yet in practice; a pushed day still names its session.
        is TodayMonthlyPlanCard.Completed -> TomorrowPlan.Training(card.sessionType)
        is TodayMonthlyPlanCard.Unavailable -> TomorrowPlan.Training(card.sessionType)
        TodayMonthlyPlanCard.RestDay -> TomorrowPlan.Rest
        TodayMonthlyPlanCard.NoPlan, TodayMonthlyPlanCard.PlanFinished -> TomorrowPlan.Unknown
    }
}
