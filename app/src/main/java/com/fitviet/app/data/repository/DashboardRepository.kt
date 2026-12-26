package com.fitviet.app.data.repository

import com.fitviet.app.data.local.dao.ExerciseDao
import com.fitviet.app.data.local.dao.MealDao
import com.fitviet.app.data.local.dao.SetLogDao
import com.fitviet.app.data.local.dao.SettingsDao
import com.fitviet.app.data.local.dao.WorkoutSessionDao
import com.fitviet.app.data.local.entity.MonthlyPlanDayEntity
import com.fitviet.app.data.local.entity.MonthlyPlanEntity
import com.fitviet.app.data.local.entity.SettingsEntity
import com.fitviet.app.domain.CoachInputs
import com.fitviet.app.domain.CoachInsight
import com.fitviet.app.domain.CoachInsights
import com.fitviet.app.domain.CompletedSession
import com.fitviet.app.domain.CompletedSet
import com.fitviet.app.domain.DashboardStats
import com.fitviet.app.domain.DashboardStatsCalculator
import com.fitviet.app.domain.CelebratedMilestone
import com.fitviet.app.domain.ExerciseSetRecord
import com.fitviet.app.domain.InsightSet
import com.fitviet.app.domain.MonthlyPlanProgress
import com.fitviet.app.domain.MonthlyPlanTodayResolver
import com.fitviet.app.domain.MuscleGroupWorkload
import com.fitviet.app.domain.NutritionTargets
import com.fitviet.app.domain.PauseReason
import com.fitviet.app.domain.PersonalRecordCalculator
import com.fitviet.app.domain.PlanWeekWindow
import com.fitviet.app.domain.TodayMonthlyPlanCard
import com.fitviet.app.domain.WeekDayCell
import com.fitviet.app.domain.WeekDayCellCalculator
import com.fitviet.app.domain.StreakPause
import com.fitviet.app.domain.WeekStreakState
import com.fitviet.app.domain.WorkoutCompositionCalculator
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

data class DashboardData(
    val today: LocalDate,
    /** Feature #7 (Gate 43) — the raw completed-session list [stats] was computed from, threaded
     * through so [com.fitviet.app.ui.dashboard.DashboardViewModel] can derive range-selectable
     * series client-side via [DashboardStatsCalculator.rangeSeries] without a second DB
     * subscription duplicating [com.fitviet.app.data.local.dao.WorkoutSessionDao.observeCompleted]. */
    val completedSessions: List<CompletedSession>,
    val stats: DashboardStats,
    val kcalToday: Int,
    /** W1-C — the shared week streak ([WeekStreakRepository]), the same number the Progress tab shows. */
    val weekStreak: WeekStreakState,
    /** W1-C — every coach hint that applies today, most useful first ([CoachInsights]). */
    val coachInsights: List<CoachInsight>,
    /** W1-C — keys of the hints the user hid for today. */
    val hiddenInsightKeys: Set<String>,
    /** Feature #5 — this week's (Monday-start) set distribution across muscle groups, always 6
     * entries. A quick "balance" glance, distinct from Diary's #8 chart (that one's a 4-week
     * volume-based window; this one's set-count-based and scoped to just the current week). */
    val muscleGroupWorkloadThisWeek: List<MuscleGroupWorkload>,
    /** Feature #12 — per-widget Dashboard visibility, read straight from [com.fitviet.app.data.local.entity.SettingsEntity]. */
    val showRecommendationCard: Boolean,
    val showMuscleBalanceCard: Boolean,
    val showNutritionCard: Boolean,
    /** Feature #1 (Gate 35) — the user's editable display name/avatar, read straight from
     * [com.fitviet.app.data.local.entity.SettingsEntity]. */
    val displayName: String,
    val avatarId: Int,
    /** "Hit & Run" (Gate 63+); redesign Gate 1c made this a total, always-non-null 5-case type
     * (was nullable). Redesign Gate 2b made [TodayMonthlyPlanCard.NoPlan] the sole "nothing to
     * train today" outcome — the old hand-authored-program hero-card fallback this used to defer
     * to is gone; Dashboard shows its empty-state "Tạo plan" CTA instead (see
     * [TodayMonthlyPlanCard]'s own doc). */
    val todayMonthlyPlanCard: TodayMonthlyPlanCard,
    /** Redesign Gate 2c — the Today card's "NGÀY N/Y" label. Null together with no active plan;
     * [dayOfPlan] can also be null on its own when [TodayMonthlyPlanCard.PlanFinished] (an active
     * plan exists but today is past its last row) while [totalDaysInPlan] stays non-null — see
     * [MonthlyPlanProgress.dayOfPlan]'s own doc for why N is a row count, not date arithmetic. */
    val dayOfPlan: Int?,
    val totalDaysInPlan: Int?,
    /** "Tuần này" card's 7 circles: Monday to Sunday of the current week (W1-C), the week the
     * streak and the ring judge. */
    val weekDayCells: List<WeekDayCell>,
    /** PRs set this calendar week (Monday to today), see [PersonalRecordCalculator]. */
    val prCountThisWeek: Int,
    /** Volume lifted this calendar week (Monday to today). */
    val volumeThisWeekKg: Double,
    /** W1-C — the last milestone celebrated (week streak, per run), from [WeekStreakRepository]. */
    val celebratedMilestone: CelebratedMilestone?,
    /** P0-4 — today's kcal target: personalised from the body profile, or the default. */
    val kcalGoal: Int = NutritionTargets.DEFAULT.kcal,
    /** P0-1 — an interrupted workout Dashboard offers to resume, or null. */
    val resumableWorkout: ResumableWorkout? = null,
)

/** Output of the first `combine{}` in [DashboardRepository.observe] — chained through two
 * more 2-flow `.combine()` stages (the active plan's own day list, then the completed-set
 * breakdown) since kotlinx.coroutines has no typed `combine{}` overload past 5 flows. Named fields
 * instead of a positional tuple so each chained `.combine()` can destructure it clearly. */
private data class Stage1Data(
    val today: LocalDate,
    val completedSessions: List<CompletedSession>,
    val stats: DashboardStats,
    val kcalToday: Int,
    val monthlyPlanCard: TodayMonthlyPlanCard,
    val settings: SettingsEntity,
)

/** [plan] is null with no active plan, in which case [days] is always the empty list (never null
 * itself — there's simply nothing to list). */
private data class PlanData(
    val plan: MonthlyPlanEntity?,
    val days: List<MonthlyPlanDayEntity>,
    val weeks: List<PlanWeekWindow> = emptyList(),
)

/** W1-C — what the coach hints need beyond sets: the streak, past week's protein and exercise names. */
private data class CoachData(
    val streak: WeekStreakState,
    val proteinByDay: Map<LocalDate, Int>,
    val exerciseNames: Map<Long, String>,
    val celebrated: CelebratedMilestone?,
    val hiddenInsightKeys: Set<String>,
    val pauses: List<StreakPause>,
)

class DashboardRepository(
    private val workoutSessionDao: WorkoutSessionDao,
    private val mealDao: MealDao,
    private val settingsDao: SettingsDao,
    private val setLogDao: SetLogDao,
    // "Hit & Run" redesign (Gate 1c) — Today-card resolution moved to this repository's own
    // observeTodaySession, shared with WorkoutViewModel's single session entry point; replaces
    // this class's direct monthlyPlanDayDao/monthlyPlanExerciseDao dependencies. Redesign Gate 2b
    // removed the parallel program-schedule resolution this repository used to also run
    // (featuredProgram/nextTraining/programProgress) — this is now the only plan source Dashboard
    // reads at all. Redesign Gate 2c added the active plan's own entity/day-list subscription
    // (below) for the Today card's "NGÀY N/Y" label and the "Tuần này" card.
    private val monthlyPlanRepository: MonthlyPlanRepository,
    // W1-C — the week streak (shared with Progress and the finish screen) and exercise names for the
    // "stalled lift" coach hint.
    private val weekStreakRepository: WeekStreakRepository,
    private val exerciseDao: ExerciseDao,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(): Flow<DashboardData> {
        val zone = ZoneId.systemDefault()

        // Re-subscribes to the day's meals and re-derives "today" whenever the calendar day
        // rolls over, so a long-lived screen doesn't silently compute stats for yesterday.
        return dayTicker(zone).flatMapLatest { today ->
            val stage1Flow = combine(
                workoutSessionDao.observeCompleted(),
                mealDao.observeForDay(today.toEpochDay()),
                monthlyPlanRepository.observeTodaySession(today),
                settingsDao.observe(),
            ) { sessions, meals, monthlyPlanCard, settings ->
                val completedSessions = sessions.mapNotNull { session ->
                    val completedAt = session.completedAt ?: return@mapNotNull null
                    CompletedSession(
                        date = Instant.ofEpochMilli(completedAt).atZone(zone).toLocalDate(),
                        volumeKg = session.totalVolumeKg,
                    )
                }
                val stats = DashboardStatsCalculator.compute(completedSessions, today)
                Stage1Data(
                    today = today,
                    completedSessions = completedSessions,
                    stats = stats,
                    kcalToday = meals.sumOf { it.kcal },
                    monthlyPlanCard = monthlyPlanCard,
                    settings = settings ?: SettingsEntity(),
                )
            }

            // Active plan's own entity + day list, for the Today card's "NGÀY N/Y" label and the
            // "Tuần này" card. Built as its own flow (not `flatMapLatest`-nested inside stage1Flow)
            // so it only re-subscribes to `observeActivePlanId()` when `today` changes, not on
            // every session/meal/measurement/settings emission stage1Flow produces — nesting it
            // would silently re-run a full plan+day-list requery on every one of those, and
            // `observeActivePlanId()` is itself `settingsDao.observe().map{}`, so a settings write
            // would otherwise trigger it twice over (once directly via stage1Flow, once via this).
            val planFlow = monthlyPlanRepository.observeActivePlanId().flatMapLatest { planId ->
                if (planId == null) {
                    flowOf(PlanData(plan = null, days = emptyList()))
                } else {
                    combine(
                        monthlyPlanRepository.observePlan(planId),
                        monthlyPlanRepository.observeDaysForPlan(planId),
                        monthlyPlanRepository.observeWeeksForPlan(planId),
                    ) { plan, days, weeks ->
                        // A plan week starts on its first planned day (the deload coach hint).
                        val startByWeek = days.groupBy { it.monthlyPlanWeekId }.mapValues { (_, d) -> d.minOf { it.plannedEpochDay } }
                        val windows = weeks.mapNotNull { week ->
                            startByWeek[week.id]?.let { PlanWeekWindow(LocalDate.ofEpochDay(it), week.phase) }
                        }
                        PlanData(plan, days, windows)
                    }
                }
            }

            // Completed-set breakdown (feature #5's muscle-group workload + Gate 2c's weekly PR
            // count) joins as a third flow rather than folding into the combine above, same "past
            // 5 flows, no typed overload" reason as Stage1Data's doc.
            val resumableFlow = workoutSessionDao
                .observeResumableSession(System.currentTimeMillis() - WorkoutRepository.STALE_SESSION_MILLIS)
                .map { row -> row?.let { ResumableWorkout(it.sessionId, it.monthlyPlanDayId, it.dayLabel, it.startedAt, it.setCount) } }

            // W1-C — 8 weeks of sets: the coach hints (stalled lift, neglected group) look that far
            // back, and the weekly PR count gets a real baseline from them.
            val setsSince = today.minusDays(CoachInsights.SET_WINDOW_DAYS - 1)
            val coachFlow = combine(
                weekStreakRepository.observe(today, zone),
                mealDao.observeForRange(today.minusDays(7).toEpochDay(), today.minusDays(1).toEpochDay()),
                exerciseDao.observeAll(),
                weekStreakRepository.settings,
            ) { streak, meals, exercises, streakSettings ->
                CoachData(
                    streak = streak,
                    proteinByDay = meals.groupBy { LocalDate.ofEpochDay(it.epochDay) }.mapValues { (_, m) -> m.sumOf { it.proteinG } },
                    exerciseNames = exercises.associate { it.id to it.nameVi },
                    celebrated = streakSettings.celebrated,
                    hiddenInsightKeys = streakSettings.hiddenInsightKeysOn(today),
                    pauses = streakSettings.pauses,
                )
            }
            val setBreakdownFlow = setLogDao.observeCompletedSetBreakdown(setsSince.atStartOfDay(zone).toInstant().toEpochMilli())

            combine(stage1Flow, planFlow, setBreakdownFlow, resumableFlow, coachFlow) { stage1, planData, setBreakdown, resumable, coach ->
                val completedSets = setBreakdown.map { row ->
                    CompletedSet(
                        date = Instant.ofEpochMilli(row.completedAt).atZone(zone).toLocalDate(),
                        muscleGroupCode = row.muscleGroupCode,
                        movementType = row.movementType,
                        volumeKg = row.weightKg * row.reps,
                    )
                }
                val windowStart = stage1.today.with(DayOfWeek.MONDAY)
                val trainedDates = stage1.completedSessions.map { it.date }.toSet()
                // Same collision-aware resolution the Today card itself is built from (see
                // MonthlyPlanTodayResolver's own "push-to-today leaves the original row in place"
                // doc) — a bare date-match `firstOrNull` could pick a different row than the card
                // on a collision day, describing a rest row's position while the card shows the
                // pushed session.
                val todayDayId = MonthlyPlanTodayResolver.resolve(planData.days, stage1.today)?.id
                val prSets = setBreakdown.map { row ->
                    ExerciseSetRecord(
                        exerciseId = row.exerciseId,
                        date = Instant.ofEpochMilli(row.completedAt).atZone(zone).toLocalDate(),
                        weightKg = row.weightKg,
                    )
                }
                val nutritionTargets = stage1.settings.nutritionTargets()
                val insights = CoachInsights.compute(
                    CoachInputs(
                        today = stage1.today,
                        streak = coach.streak,
                        sets = setBreakdown.map { row ->
                            InsightSet(
                                exerciseId = row.exerciseId,
                                muscleGroupCode = row.muscleGroupCode,
                                date = Instant.ofEpochMilli(row.completedAt).atZone(zone).toLocalDate(),
                                weightKg = row.weightKg,
                                reps = row.reps,
                            )
                        },
                        exerciseNames = coach.exerciseNames,
                        sessionVolumesKg = stage1.completedSessions.sortedBy { it.date }.map { it.volumeKg },
                        proteinByDay = coach.proteinByDay,
                        proteinTargetG = nutritionTargets.proteinG,
                        planWeeks = planData.weeks,
                    ),
                )
                DashboardData(
                    today = stage1.today,
                    completedSessions = stage1.completedSessions,
                    stats = stage1.stats,
                    kcalToday = stage1.kcalToday,
                    weekStreak = coach.streak,
                    coachInsights = insights,
                    hiddenInsightKeys = coach.hiddenInsightKeys,
                    muscleGroupWorkloadThisWeek = WorkoutCompositionCalculator.muscleGroupWorkload(
                        completedSets,
                        since = stage1.today.with(DayOfWeek.MONDAY),
                    ),
                    showRecommendationCard = stage1.settings.showRecommendationCard,
                    showMuscleBalanceCard = stage1.settings.showMuscleBalanceCard,
                    showNutritionCard = stage1.settings.showNutritionCard,
                    displayName = stage1.settings.displayName,
                    avatarId = stage1.settings.avatarId,
                    todayMonthlyPlanCard = stage1.monthlyPlanCard,
                    dayOfPlan = todayDayId?.let { MonthlyPlanProgress.dayOfPlan(planData.days, it) },
                    totalDaysInPlan = planData.plan?.let { it.totalWeeks * 7 },
                    weekDayCells = WeekDayCellCalculator.compute(stage1.today, trainedDates, coach.pauses),
                    prCountThisWeek = PersonalRecordCalculator.countInWindow(prSets, windowStart, stage1.today),
                    volumeThisWeekKg = stage1.stats.volumeThisWeekKg,
                    celebratedMilestone = coach.celebrated,
                    kcalGoal = nutritionTargets.kcal,
                    resumableWorkout = resumable,
                )
            }
        }.flowOn(Dispatchers.Default)
    }

    /** P0-1 — "Kết thúc buổi này" on the resume card: closes the interrupted session as ended
     * early, keeping its sets. */
    suspend fun endInterruptedSession(sessionId: Long) = workoutSessionDao.endSessionEarly(sessionId)

    fun celebrateStreak(runStart: LocalDate, weeks: Int) = weekStreakRepository.celebrate(runStart, weeks)

    fun startPause(today: LocalDate, weeks: Int, reason: PauseReason) = weekStreakRepository.startPause(today, weeks, reason)

    fun endPause(today: LocalDate) = weekStreakRepository.endPause(today)

    fun hideInsight(key: String, today: LocalDate) = weekStreakRepository.hideInsight(key, today)
}
