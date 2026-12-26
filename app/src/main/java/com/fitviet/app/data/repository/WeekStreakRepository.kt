package com.fitviet.app.data.repository

import com.fitviet.app.data.local.dao.MonthlyPlanDao
import com.fitviet.app.data.local.dao.SettingsDao
import com.fitviet.app.data.local.dao.WorkoutSessionDao
import com.fitviet.app.data.local.entity.WorkoutSessionEntity
import com.fitviet.app.data.preferences.StreakPreferences
import com.fitviet.app.data.preferences.StreakSettings
import com.fitviet.app.domain.CelebratedMilestone
import com.fitviet.app.domain.PauseReason
import com.fitviet.app.domain.WeekStreak
import com.fitviet.app.domain.WeekStreakState
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * The one source of the week streak (plan W1-C): Home, the Progress tab and the finish screen all read
 * it here, so they always agree.
 *
 * The weekly goal is the active monthly plan's days per week, or the onboarding choice when there is
 * no plan. When it changes, the change is recorded from the current week on, so weeks already judged
 * keep the goal they had.
 */
class WeekStreakRepository(
    private val workoutSessionDao: WorkoutSessionDao,
    private val settingsDao: SettingsDao,
    private val monthlyPlanDao: MonthlyPlanDao,
    private val preferences: StreakPreferences,
) {
    val settings: StateFlow<StreakSettings> get() = preferences.settings

    /** The weekly session goal: the active plan's days per week, else the onboarding choice. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeGoal(): Flow<Int> = settingsDao.observe().flatMapLatest { settings ->
        val fallback = settings?.selectedDaysPerWeek ?: DEFAULT_GOAL
        val planId = settings?.activeMonthlyPlanId
        if (planId == null) flowOf(fallback) else monthlyPlanDao.observeById(planId).map { it?.daysPerWeek ?: fallback }
    }.distinctUntilChanged()

    /** The streak for [today], recomputed whenever sessions, the goal or the preferences change. */
    fun observe(today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Flow<WeekStreakState> = combine(
        workoutSessionDao.observeCompleted(),
        observeGoal(),
        preferences.settings,
    ) { sessions, goal, settings -> compute(sessions, goal, settings, today, zone) }

    /** One-shot read, for the finish screen right after a session is saved. */
    suspend fun current(today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): WeekStreakState =
        compute(workoutSessionDao.observeCompleted().first(), observeGoal().first(), preferences.settings.value, today, zone)

    fun startPause(today: LocalDate, weeks: Int, reason: PauseReason) {
        val kept = WeekStreak.endPause(preferences.settings.value.pauses, today)
        preferences.setPauses(kept + WeekStreak.newPause(today, weeks, reason))
    }

    fun endPause(today: LocalDate) {
        preferences.setPauses(WeekStreak.endPause(preferences.settings.value.pauses, today))
    }

    fun celebrate(runStart: LocalDate, weeks: Int) = preferences.celebrate(CelebratedMilestone(runStart, weeks))

    fun hideInsight(key: String, today: LocalDate) = preferences.hideInsight(key, today)

    private fun compute(
        sessions: List<WorkoutSessionEntity>,
        goal: Int,
        settings: StreakSettings,
        today: LocalDate,
        zone: ZoneId,
    ): WeekStreakState {
        // Record a goal change from this week on (a no-op when unchanged). Writing here re-emits the
        // preferences once, and the second pass finds nothing to record.
        val goals = WeekStreak.withGoal(settings.goals, today.with(DayOfWeek.MONDAY), goal)
        if (goals != settings.goals) preferences.recordGoals(goals)
        val dates = sessions.mapNotNull { session -> session.completedAt?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() } }
        return WeekStreak.compute(dates, today, currentGoal = goal, goals = goals, pauses = settings.pauses)
    }

    private companion object {
        const val DEFAULT_GOAL = 3
    }
}
