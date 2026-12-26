package com.fitviet.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.local.entity.MonthlyPlanDayEntity
import com.fitviet.app.data.repository.DashboardRepository
import com.fitviet.app.data.repository.MonthlyPlanRepository
import com.fitviet.app.data.repository.RemindersRepository
import com.fitviet.app.data.repository.ResumableWorkout
import com.fitviet.app.domain.CoachInsight
import com.fitviet.app.domain.CoachInsights
import com.fitviet.app.domain.DashboardStats
import com.fitviet.app.domain.DashboardStatsCalculator
import com.fitviet.app.domain.DayVolume
import com.fitviet.app.domain.MuscleGroupWorkload
import com.fitviet.app.domain.NutritionTargets
import com.fitviet.app.domain.PauseReason
import com.fitviet.app.domain.StatsRange
import com.fitviet.app.domain.StreakMilestones
import com.fitviet.app.domain.TodayMonthlyPlanCard
import com.fitviet.app.domain.UpcomingReminder
import com.fitviet.app.domain.nextUpcomingReminder
import com.fitviet.app.domain.WeekDayCell
import com.fitviet.app.domain.WeekStreakState
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardUiState(
    val stats: DashboardStats = DashboardStats(0, 0.0, emptyList()),
    /** False until the repository's first emission, so Home doesn't flash the new-user state. */
    val loaded: Boolean = false,
    val kcalToday: Int = 0,
    /** P0-4 — personalised from the body profile once there is one (see [DashboardData.kcalGoal]). */
    val kcalGoal: Int = NutritionTargets.DEFAULT.kcal,
    /** P0-1 — an interrupted workout to offer resuming in place of the Today card, or null. */
    val resumableWorkout: ResumableWorkout? = null,
    /** W1-C — the shared week streak (null until loaded). */
    val weekStreak: WeekStreakState? = null,
    /** W1-C — the coach hint to show: the most useful one not hidden today, or null. */
    val coachInsight: CoachInsight? = null,
    /** Feature #7 (Gate 43) — the series [selectedRange] currently produces, and which bar within
     * it is highlighted. Defaults to the series' most recent bar whenever the user hasn't
     * explicitly tapped one for the current range (see [DashboardViewModel]'s `explicitDayIndex`). */
    val selectedRange: StatsRange = StatsRange.WEEK,
    val rangeSeries: List<DayVolume> = emptyList(),
    val selectedDayIndex: Int = 6,
    val muscleGroupWorkloadThisWeek: List<MuscleGroupWorkload> = emptyList(),
    val showRecommendationCard: Boolean = true,
    val showMuscleBalanceCard: Boolean = true,
    val showNutritionCard: Boolean = true,
    val displayName: String = "",
    val avatarId: Int = 0,
    // "Hit & Run" redesign (Gate 1c) — non-nullable; TodayMonthlyPlanCard.NoPlan is now the "no
    // active plan" case itself, not represented by a null card.
    val todayMonthlyPlanCard: TodayMonthlyPlanCard = TodayMonthlyPlanCard.NoPlan,
    /** Redesign Gate 2c — the Today card's "NGÀY N/Y" label; both null with no active plan. */
    val dayOfPlan: Int? = null,
    val totalDaysInPlan: Int? = null,
    /** "Tuần này" card's 7 circles, Monday to Sunday (see [com.fitviet.app.domain.WeekDayCellCalculator]). */
    val weekDayCells: List<WeekDayCell> = emptyList(),
    val prCountThisWeek: Int = 0,
    val volumeThisWeekKg: Double = 0.0,
    /** "Hit & Run" (Gate 63+) adaptive scheduling — the oldest still-unresolved missed training
     * day from the active plan, checked once per Dashboard load (not continuously re-scanned; see
     * [DashboardViewModel]'s `init` block), or null if there isn't one / there's no active plan.
     * Only ever one at a time is surfaced. Push/skip resolves it so the next-oldest one (if any)
     * can surface on a later load; viewing the plan leaves it unresolved so it may surface again. */
    val missedDay: MonthlyPlanDayEntity? = null,
    /** W1-C — the week milestone (2/4/8/12/26/52) the current streak run just reached and hasn't
     * celebrated yet, or null. Derived from the repository on every emission; dismissing persists
     * it via [DashboardRepository.celebrateStreak], which is what turns this back to null. */
    val streakMilestone: Int? = null,
    /** W3 — the soonest armed workout reminder, re-evaluated every minute while Home is shown. */
    val upcomingReminder: UpcomingReminder? = null,
)

class DashboardViewModel(
    private val repository: DashboardRepository,
    private val monthlyPlanRepository: MonthlyPlanRepository,
    remindersRepository: RemindersRepository,
) : ViewModel() {
    private val selectedRange = MutableStateFlow(StatsRange.WEEK)

    // Null = "no explicit tap yet for the current range" -> falls back to the series' last (most
    // recent) bar, same default WEEK always had. selectRange() clears this back to null so
    // switching ranges resets the highlighted bar instead of carrying over a now-meaningless index
    // from a series of a different length.
    private val explicitDayIndex = MutableStateFlow<Int?>(null)

    // "On Dashboard load" per the "Hit & Run" plan's adaptive-scheduling section — a one-shot
    // check per ViewModel instance (i.e. per time the user navigates to Dashboard), not a
    // continuous Flow subscription; resolving the prompt updates this directly rather than
    // re-running the whole scan, so it can't re-surface a day the user just acted on this session.
    private val missedDay = MutableStateFlow<MonthlyPlanDayEntity?>(null)

    init {
        viewModelScope.launch {
            val planId = monthlyPlanRepository.observeActivePlanId().first() ?: return@launch
            missedDay.value = monthlyPlanRepository.findMissedDays(planId, LocalDate.now()).firstOrNull()
        }
    }

    /** W3 — next reminder: the reminder rows combined with a once-a-minute clock, so "Hôm nay
     * 18:00" rolls over to the following occurrence without reopening Home. */
    private val upcomingReminder: Flow<UpcomingReminder?> = combine(
        remindersRepository.observeAll(),
        flow {
            while (true) {
                emit(ZonedDateTime.now())
                delay(60_000)
            }
        },
    ) { reminders, now -> nextUpcomingReminder(reminders, now) }
        .catch { emit(null) }

    private data class Selection(val range: StatsRange, val explicitIndex: Int?)

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.observe(),
        combine(selectedRange, explicitDayIndex) { range, index -> Selection(range, index) },
        missedDay,
        upcomingReminder,
    ) { data, selection, missed, reminder ->
        val range = selection.range
        val explicitIndex = selection.explicitIndex
        val series = DashboardStatsCalculator.rangeSeries(data.completedSessions, data.today, range)
        DashboardUiState(
            stats = data.stats,
            kcalToday = data.kcalToday,
            kcalGoal = data.kcalGoal,
            resumableWorkout = data.resumableWorkout,
            loaded = true,
            weekStreak = data.weekStreak,
            coachInsight = CoachInsights.pick(data.coachInsights, data.hiddenInsightKeys),
            selectedRange = range,
            rangeSeries = series,
            selectedDayIndex = explicitIndex ?: series.lastIndex.coerceAtLeast(0),
            muscleGroupWorkloadThisWeek = data.muscleGroupWorkloadThisWeek,
            showRecommendationCard = data.showRecommendationCard,
            showMuscleBalanceCard = data.showMuscleBalanceCard,
            showNutritionCard = data.showNutritionCard,
            displayName = data.displayName,
            avatarId = data.avatarId,
            todayMonthlyPlanCard = data.todayMonthlyPlanCard,
            dayOfPlan = data.dayOfPlan,
            totalDaysInPlan = data.totalDaysInPlan,
            weekDayCells = data.weekDayCells,
            prCountThisWeek = data.prCountThisWeek,
            volumeThisWeekKg = data.volumeThisWeekKg,
            missedDay = missed,
            streakMilestone = StreakMilestones.crossedMilestone(data.weekStreak.weeks, data.weekStreak.runStart, data.celebratedMilestone),
            upcomingReminder = reminder,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())

    fun selectDay(index: Int) {
        explicitDayIndex.value = index
    }

    fun selectRange(range: StatsRange) {
        selectedRange.value = range
        explicitDayIndex.value = null
    }

    /** Adaptive scheduling's "dời sang hôm nay" choice — see
     * [MonthlyPlanRepository.pushMissedDayToToday]'s "no cascade" doc. */
    fun pushMissedDayToToday() {
        val day = missedDay.value ?: return
        missedDay.value = null
        viewModelScope.launch { monthlyPlanRepository.pushMissedDayToToday(day.id, LocalDate.now()) }
    }

    /** Adaptive scheduling's "bỏ qua, tiếp tục lịch" choice. */
    fun skipMissedDay() {
        val day = missedDay.value ?: return
        missedDay.value = null
        viewModelScope.launch { monthlyPlanRepository.skipMissedDay(day.id) }
    }

    /** Adaptive scheduling's "xem lịch tháng" choice — nothing about the missed day is resolved
     * yet, so unlike [pushMissedDayToToday]/[skipMissedDay] this deliberately does NOT call
     * [MonthlyPlanRepository.markMissed] or mutate the day at all; the caller navigates to
     * [com.fitviet.app.ui.monthlyplan.MonthlyPlanDetailScreen] so the user can look at the whole
     * plan before deciding. A dedicated "pick two days, swap them" picker UI is deferred —
     * [MonthlyPlanRepository.swapTwoDays] exists and is ready for a future gate to build a real
     * picker on top of; until then this option's only job is honestly not claiming to rearrange
     * anything itself. Since nothing was resolved, the same day is expected to surface again on
     * the next Dashboard load — that's correct, not a bug (see [findMissedDays]'s scan). */
    fun dismissMissedDayToViewPlan() {
        missedDay.value = null
    }

    /** P0-1 — the resume card's "Kết thúc buổi này". */
    fun endResumableWorkout() {
        val workout = uiState.value.resumableWorkout ?: return
        viewModelScope.launch { repository.endInterruptedSession(workout.sessionId) }
    }

    /** W1-C — marks every milestone up to the current streak as celebrated for this run, which
     * closes the overlay. */
    fun dismissStreakMilestone() {
        val streak = uiState.value.weekStreak ?: return
        val runStart = streak.runStart ?: return
        repository.celebrateStreak(runStart, streak.weeks)
    }

    /** W1-C — "Tạm nghỉ" from today for [weeks] weeks. */
    fun startPause(weeks: Int, reason: PauseReason) = repository.startPause(LocalDate.now(), weeks, reason)

    /** W1-C — "Tập lại": ends the current pause. */
    fun endPause() = repository.endPause(LocalDate.now())

    /** W1-C — hides one coach hint until tomorrow. */
    fun hideInsight(insight: CoachInsight) = repository.hideInsight(insight.key, LocalDate.now())

    class Factory(
        private val repository: DashboardRepository,
        private val monthlyPlanRepository: MonthlyPlanRepository,
        private val remindersRepository: RemindersRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            DashboardViewModel(repository, monthlyPlanRepository, remindersRepository) as T
    }
}
