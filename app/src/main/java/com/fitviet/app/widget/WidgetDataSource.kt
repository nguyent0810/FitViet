package com.fitviet.app.widget

import com.fitviet.app.data.AppContainer
import com.fitviet.app.domain.WeekDayCellCalculator
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import com.fitviet.app.data.repository.dayTicker
import kotlinx.coroutines.flow.map

/** [WidgetInputs] plus the UI language the widgets must render in (the in-app choice, which
 * Android 12 and lower do not apply to widgets on their own). */
data class WidgetSnapshot(val inputs: WidgetInputs, val english: Boolean)

/**
 * W2-A — reads what the widgets show from the same repositories Home uses, so the widget and the app
 * always agree: today's session ([com.fitviet.app.data.repository.MonthlyPlanRepository.observeTodaySession]),
 * an open session, the week streak ([com.fitviet.app.data.repository.WeekStreakRepository]) and kcal
 * eaten against the target ([com.fitviet.app.data.repository.NutritionRepository]).
 */
class WidgetDataSource(private val container: AppContainer) {

    /** Every input for [today]; emits again whenever any of them changes (Room invalidation, no polling). */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Flow<WidgetSnapshot> {
        val plan = combine(
            container.onboardingRepository.isOnboardingCompleted(),
            container.monthlyPlanRepository.observeTodaySession(today),
            container.monthlyPlanRepository.observeTodaySession(today.plusDays(1)),
            container.workoutRepository.observeResumableSession(System.currentTimeMillis()),
        ) { onboarded, todayCard, tomorrowCard, resumable -> PlanPart(onboarded, todayCard, tomorrowCard, resumable) }
        val week = combine(
            container.weekStreakRepository.observe(today, zone),
            container.weekStreakRepository.settings,
            container.database.workoutSessionDao().observeCompleted(),
        ) { streak, streakSettings, sessions ->
            val trained = sessions.mapNotNull { s -> s.completedAt?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() } }.toSet()
            WeekPart(streak, WeekDayCellCalculator.compute(today, trained, streakSettings.pauses).map { it.state })
        }
        val nutrition = container.nutritionRepository.observeDay(today.toEpochDay()).map { it.totals.kcal to it.targets.kcal }
        return combine(plan, week, nutrition, container.languageIsEnglish) { p, w, (eaten, goal), english ->
            WidgetSnapshot(
                inputs = WidgetInputs(
                    onboardingCompleted = p.onboarded,
                    today = p.today,
                    tomorrow = p.tomorrow,
                    resumable = p.resumable,
                    streak = w.streak,
                    weekDays = w.days,
                    kcalEaten = eaten,
                    kcalGoal = goal,
                ),
                english = english,
            )
        }
    }

    /** [observe] for the current day, moving to the next one at midnight. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeToday(zone: ZoneId = ZoneId.systemDefault()): Flow<WidgetSnapshot> =
        dayTicker(zone).flatMapLatest { today -> observe(today, zone) }

    /** One read, for a widget render. */
    suspend fun load(today: LocalDate = LocalDate.now()): WidgetSnapshot {
        container.databaseReady.await()
        return observe(today).first()
    }

    private data class PlanPart(
        val onboarded: Boolean,
        val today: com.fitviet.app.domain.TodayMonthlyPlanCard,
        val tomorrow: com.fitviet.app.domain.TodayMonthlyPlanCard,
        val resumable: com.fitviet.app.data.repository.ResumableWorkout?,
    )

    private data class WeekPart(
        val streak: com.fitviet.app.domain.WeekStreakState,
        val days: List<com.fitviet.app.domain.WeekDayCellState>,
    )
}
