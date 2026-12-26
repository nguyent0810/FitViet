package com.fitviet.app.domain.achievements

import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.domain.WeekStreak
import com.fitviet.app.domain.recap.PrEvent
import com.fitviet.app.domain.recap.PrEvents
import com.fitviet.app.domain.recap.TrainingHistory
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** How far one badge is, computed from history. */
data class AchievementProgress(
    val achievement: Achievement,
    /** The metric's value today (best ever for "best" metrics, running total for counts). */
    val current: Double,
    /** The day the target was first reached, or null while locked. */
    val achievedOn: LocalDate?,
    /** True for a ratio badge while no body weight has been logged: it cannot be measured yet. */
    val needsBodyWeight: Boolean = false,
) {
    val isUnlocked: Boolean get() = achievedOn != null
    val fraction: Double get() = if (isUnlocked) 1.0 else (current / achievement.target).coerceIn(0.0, 1.0)

    /** What is still missing, in the metric's unit (0 once unlocked). */
    val remaining: Double get() = if (isUnlocked) 0.0 else (achievement.target - current).coerceAtLeast(0.0)
}

/**
 * A metric's value over time: one point per day it changed, values never decreasing. Lets the engine
 * answer both "how far now" and "on which day was the target first reached" (backfill for history
 * logged before this feature existed).
 */
internal class MetricSeries(private val points: List<Pair<LocalDate, Double>>) {
    val current: Double get() = points.lastOrNull()?.second ?: 0.0

    fun firstReaching(target: Double): LocalDate? = points.firstOrNull { it.second >= target - EPSILON }?.first

    companion object {
        private const val EPSILON = 1e-9
        val EMPTY = MetricSeries(emptyList())

        /** Running total of per-day amounts. */
        fun cumulative(amounts: List<Pair<LocalDate, Double>>): MetricSeries {
            var total = 0.0
            return MetricSeries(
                amounts.groupBy({ it.first }, { it.second }).toSortedMap().map { (date, values) ->
                    total += values.sum()
                    date to total
                },
            )
        }

        /** Running best of per-day values. */
        fun runningMax(values: List<Pair<LocalDate, Double>>): MetricSeries {
            var best = Double.NEGATIVE_INFINITY
            val points = ArrayList<Pair<LocalDate, Double>>()
            for ((date, dayMax) in values.groupBy({ it.first }, { it.second }).toSortedMap().mapValues { it.value.max() }) {
                if (dayMax > best) {
                    best = dayMax
                    points += date to best
                }
            }
            return MetricSeries(points)
        }
    }
}

/**
 * W2-B — turns [TrainingHistory] into badge progress. Pure and deterministic: the same history
 * always gives the same badges and the same unlock days, which is what backfilling relies on.
 *
 * No badge can be earned without real logging: sessions need at least one counted set, time-of-day
 * badges only use live sessions, ratio badges need a logged body weight, Tết needs a session on the
 * day. Rules are covered one by one in AchievementEngineTest.
 */
object AchievementEngine {
    /** The six areas "Toàn diện" asks for in one week; any group of an area counts for it. */
    internal val MUSCLE_AREAS: List<Set<MuscleGroup>> = listOf(
        setOf(MuscleGroup.CHEST),
        setOf(MuscleGroup.BACK),
        setOf(MuscleGroup.LEGS, MuscleGroup.GLUTEUS),
        setOf(MuscleGroup.DELTOIDS),
        setOf(MuscleGroup.BICEPS, MuscleGroup.TRICEPS, MuscleGroup.FOREARM),
        setOf(MuscleGroup.ABS),
    )

    const val EARLY_BEFORE_HOUR = 7
    const val LATE_FROM_HOUR = 21

    fun evaluate(
        history: TrainingHistory,
        today: LocalDate,
        catalog: List<Achievement> = AchievementCatalog.ALL,
        prEvents: List<PrEvent> = PrEvents.from(history.realSessions),
    ): List<AchievementProgress> {
        val cache = HashMap<AchievementMetric, MetricSeries>()
        val hasBodyWeight = history.weights.any { it.weightKg > 0 }
        val streakMemo = HashMap<LocalDate, Int>()
        return catalog.map { achievement ->
            if (achievement.metric == AchievementMetric.WEEK_STREAK) {
                return@map streakProgress(achievement, history, today, streakMemo)
            }
            val series = cache.getOrPut(achievement.metric) { series(achievement.metric, history, today, prEvents) }
            val needsWeight = achievement.metric in AchievementCatalog.RATIO_METRICS && !hasBodyWeight
            AchievementProgress(
                achievement = achievement,
                current = series.current,
                achievedOn = series.firstReaching(achievement.target),
                needsBodyWeight = needsWeight,
            )
        }
    }

    internal fun series(metric: AchievementMetric, history: TrainingHistory, today: LocalDate, prEvents: List<PrEvent>): MetricSeries {
        val sessions = history.realSessions.filter { !it.date.isAfter(today) }
        return when (metric) {
            AchievementMetric.TOTAL_VOLUME -> MetricSeries.cumulative(sessions.map { it.date to it.volumeKg })
            AchievementMetric.SESSION_VOLUME -> MetricSeries.runningMax(sessions.map { it.date to it.volumeKg })
            AchievementMetric.PR_COUNT -> MetricSeries.cumulative(prEvents.filter { !it.date.isAfter(today) }.map { it.date to 1.0 })
            AchievementMetric.BENCH_RATIO -> ratioSeries(history, sessions, AchievementCatalog.BENCH_LIFTS)
            AchievementMetric.SQUAT_RATIO -> ratioSeries(history, sessions, AchievementCatalog.SQUAT_LIFTS)
            AchievementMetric.DEADLIFT_RATIO -> ratioSeries(history, sessions, AchievementCatalog.DEADLIFT_LIFTS)
            AchievementMetric.EARLY_SESSIONS -> MetricSeries.cumulative(
                sessions.filter { it.timeIsReal && it.startedAt.hour < EARLY_BEFORE_HOUR }.map { it.date to 1.0 },
            )
            AchievementMetric.LATE_SESSIONS -> MetricSeries.cumulative(
                sessions.filter { it.timeIsReal && it.startedAt.hour >= LATE_FROM_HOUR }.map { it.date to 1.0 },
            )
            AchievementMetric.MEAL_STREAK -> mealStreakSeries(history.mealDays.filter { !it.isAfter(today) })
            AchievementMetric.MEAL_DAYS -> MetricSeries.cumulative(history.mealDays.filter { !it.isAfter(today) }.map { it to 1.0 })
            AchievementMetric.WEIGH_INS -> MetricSeries.cumulative(
                history.weights.filter { it.weightKg > 0 && !it.date.isAfter(today) }.map { it.date }.distinct().map { it to 1.0 },
            )
            AchievementMetric.MUSCLE_AREAS_IN_WEEK -> muscleAreaSeries(history, sessions)
            AchievementMetric.SESSIONS -> MetricSeries.cumulative(sessions.map { it.date to 1.0 })
            AchievementMetric.TET_SESSIONS -> MetricSeries.cumulative(sessions.filter { LunarNewYear.isTet(it.date) }.map { it.date to 1.0 })
            AchievementMetric.DAYS_SINCE_FIRST -> {
                val first = sessions.firstOrNull()?.date
                if (first == null) MetricSeries.EMPTY else MetricSeries.runningMax(sessions.map { it.date to ChronoUnit.DAYS.between(first, it.date).toDouble() })
            }
            AchievementMetric.WEEK_STREAK -> error("WEEK_STREAK is evaluated by streakProgress")
        }
    }

    private fun ratioSeries(history: TrainingHistory, sessions: List<com.fitviet.app.domain.recap.TrainedSession>, liftNames: Set<String>): MetricSeries {
        val liftIds = history.exercises.values.filter { it.nameVi in liftNames }.map { it.id }.toSet()
        if (liftIds.isEmpty()) return MetricSeries.EMPTY
        val values = ArrayList<Pair<LocalDate, Double>>()
        for (session in sessions) {
            val best = session.sets.filter { it.exerciseId in liftIds && it.reps >= 1 && it.weightKg > 0 }.maxOfOrNull { it.weightKg } ?: continue
            val bodyWeight = history.bodyWeightOn(session.date) ?: continue
            values += session.date to best / bodyWeight
        }
        return MetricSeries.runningMax(values)
    }

    private fun mealStreakSeries(days: List<LocalDate>): MetricSeries {
        val values = ArrayList<Pair<LocalDate, Double>>()
        var run = 0
        var previous: LocalDate? = null
        for (day in days.distinct().sorted()) {
            run = if (previous != null && day == previous.plusDays(1)) run + 1 else 1
            values += day to run.toDouble()
            previous = day
        }
        return MetricSeries.runningMax(values)
    }

    private fun muscleAreaSeries(history: TrainingHistory, sessions: List<com.fitviet.app.domain.recap.TrainedSession>): MetricSeries {
        val values = ArrayList<Pair<LocalDate, Double>>()
        val coveredByWeek = HashMap<LocalDate, MutableSet<Int>>()
        for (session in sessions) {
            val monday = session.date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val covered = coveredByWeek.getOrPut(monday) { HashSet() }
            for (set in session.sets) {
                val group = history.exercises[set.exerciseId]?.muscleGroup ?: continue
                val area = MUSCLE_AREAS.indexOfFirst { group in it }
                if (area >= 0) covered += area
            }
            values += session.date to covered.size.toDouble()
        }
        return MetricSeries.runningMax(values)
    }

    /**
     * The longest week streak, with the day each threshold was first reached. The streak's best can
     * only grow when a session lands, so the unlock day is the first session date whose as-of-then
     * best reaches the target; best-as-of is monotonic, so a binary search finds it.
     */
    private fun streakProgress(
        achievement: Achievement,
        history: TrainingHistory,
        today: LocalDate,
        memo: MutableMap<LocalDate, Int>,
    ): AchievementProgress {
        val dates = history.allCompletedDates.filter { !it.isAfter(today) }.sorted()
        fun bestAsOf(day: LocalDate): Int = memo.getOrPut(day) { computeBest(dates, day, history) }
        val best = if (dates.isEmpty()) 0 else bestAsOf(today)
        if (best < achievement.target) return AchievementProgress(achievement, best.toDouble(), null)
        val candidates = dates.distinct()
        var lo = 0
        var hi = candidates.lastIndex
        while (lo < hi) {
            val mid = (lo + hi) / 2
            if (bestAsOf(candidates[mid]) >= achievement.target) hi = mid else lo = mid + 1
        }
        return AchievementProgress(achievement, best.toDouble(), candidates[lo])
    }

    private fun computeBest(sortedDates: List<LocalDate>, day: LocalDate, history: TrainingHistory): Int = WeekStreak.compute(
        sessionDates = sortedDates.filter { !it.isAfter(day) },
        today = day,
        currentGoal = history.streak.currentGoal,
        goals = history.streak.goals,
        pauses = history.streak.pauses,
    ).best
}
