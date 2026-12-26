package com.fitviet.app.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.min

/** One completed session as the Progress tab needs it (date already resolved in the local zone). */
data class ProgressSession(val date: LocalDate, val volumeKg: Double, val durationSeconds: Int)

/** One counted set (warm-ups and deleted rows are already excluded by the DAO). */
data class ProgressSet(val exerciseId: Long, val date: LocalDate, val weightKg: Double, val reps: Int)

/** An all-time personal best (heaviest weight) for one exercise. */
data class PersonalBestInput(val exerciseId: Long, val name: String, val maxWeightKg: Double)

data class WeekSummary(
    val sessions: Int,
    /** Planned sessions per week (Settings › selected days per week), at least 1. */
    val goal: Int,
    val volumeKg: Double,
    val minutes: Int,
    /** Consecutive weeks with at least one session, ending this week (or last week while this week
     * has no session yet, so Monday morning doesn't break a streak). The Progress tab overrides it
     * with the shared goal-based week streak (W1-C, `WeekStreakRepository`) so it matches Home. */
    val weekStreak: Int,
) {
    val goalFraction: Float get() = (sessions.toFloat() / goal).coerceIn(0f, 1f)
}

enum class TrendBucketSize { WEEK, MONTH }

data class TrendBucket(val start: LocalDate, val size: TrendBucketSize, val volumeKg: Double, val sessions: Int)

/** One point of an exercise's estimated-1RM trend: the best estimate of that day. */
data class E1rmPoint(val date: LocalDate, val e1rmKg: Double)

data class PersonalRecordTrend(
    val exerciseId: Long,
    val name: String,
    val maxWeightKg: Double,
    /** Best estimated 1RM inside the selected range, null when the exercise wasn't done in it. */
    val bestE1rmKg: Double?,
    val points: List<E1rmPoint>,
) {
    /** Change of the estimate from the first to the last session in the range; null with < 2 points. */
    val e1rmChangeKg: Double? get() = if (points.size < 2) null else points.last().e1rmKg - points.first().e1rmKg
}

/**
 * Pure aggregation behind the Progress tab. No Room/Compose types, so every rule here is unit tested
 * (ProgressStatsCalculatorTest).
 */
object ProgressStatsCalculator {
    /** Above this many weekly buckets the "all time" chart switches to months. */
    const val MAX_WEEKLY_BUCKETS = 26

    fun weekSummary(sessions: List<ProgressSession>, today: LocalDate, goalPerWeek: Int): WeekSummary {
        val monday = today.with(DayOfWeek.MONDAY)
        val thisWeek = sessions.filter { it.date >= monday && it.date <= monday.plusDays(6) }
        return WeekSummary(
            sessions = thisWeek.size,
            goal = goalPerWeek.coerceAtLeast(1),
            volumeKg = thisWeek.sumOf { it.volumeKg },
            minutes = thisWeek.sumOf { it.durationSeconds } / 60,
            weekStreak = weekStreak(sessions.map { it.date }.toSet(), today),
        )
    }

    fun weekStreak(trainedDates: Set<LocalDate>, today: LocalDate): Int {
        val trainedWeeks = trainedDates.map { it.with(DayOfWeek.MONDAY) }.toSet()
        var week = today.with(DayOfWeek.MONDAY)
        if (week !in trainedWeeks) week = week.minusWeeks(1)
        var streak = 0
        while (week in trainedWeeks) {
            streak++
            week = week.minusWeeks(1)
        }
        return streak
    }

    /**
     * Volume per bucket, oldest first. 4/12 weeks give exactly that many weekly buckets. [ProgressRange.ALL]
     * starts at the first session's week (at least 4 buckets); past [MAX_WEEKLY_BUCKETS] weeks it uses
     * calendar months so the chart stays readable.
     */
    fun volumeTrend(sessions: List<ProgressSession>, today: LocalDate, range: ProgressRange): List<TrendBucket> {
        val thisMonday = today.with(DayOfWeek.MONDAY)
        val weeks = range.weeks ?: run {
            val first = sessions.minOfOrNull { it.date } ?: return weeklyBuckets(sessions, thisMonday, 4)
            val span = ChronoUnit.WEEKS.between(first.with(DayOfWeek.MONDAY), thisMonday).toInt() + 1
            if (span > MAX_WEEKLY_BUCKETS) return monthlyBuckets(sessions, first, today)
            span.coerceAtLeast(4)
        }
        return weeklyBuckets(sessions, thisMonday, weeks)
    }

    private fun weeklyBuckets(sessions: List<ProgressSession>, thisMonday: LocalDate, weeks: Int): List<TrendBucket> =
        (weeks - 1 downTo 0).map { offset ->
            val start = thisMonday.minusWeeks(offset.toLong())
            val inWeek = sessions.filter { it.date >= start && it.date <= start.plusDays(6) }
            TrendBucket(start, TrendBucketSize.WEEK, inWeek.sumOf { it.volumeKg }, inWeek.size)
        }

    private fun monthlyBuckets(sessions: List<ProgressSession>, first: LocalDate, today: LocalDate): List<TrendBucket> {
        val byMonth = sessions.groupBy { it.date.withDayOfMonth(1) }
        val result = mutableListOf<TrendBucket>()
        var month = first.withDayOfMonth(1)
        val last = today.withDayOfMonth(1)
        while (month <= last) {
            val inMonth = byMonth[month].orEmpty()
            result += TrendBucket(month, TrendBucketSize.MONTH, inMonth.sumOf { it.volumeKg }, inMonth.size)
            month = month.plusMonths(1)
        }
        return result
    }

    /** Epley estimate, reps capped like [LoadCalculator] so a 20-rep set doesn't inflate it. 0 for an
     * empty or bodyweight set. */
    fun estimatedOneRepMax(weightKg: Double, reps: Int): Double {
        if (weightKg <= 0.0 || reps <= 0) return 0.0
        return weightKg * (1 + min(reps, LoadCalculator.MAX_ESTIMATE_REPS) / LoadCalculator.EPLEY_DIVISOR)
    }

    /**
     * Joins the all-time bests with each exercise's estimated-1RM trend from [setsInRange] (one point
     * per training day: that day's best estimate). Keeps [bests]' order (heaviest first).
     */
    fun personalRecordTrends(bests: List<PersonalBestInput>, setsInRange: List<ProgressSet>): List<PersonalRecordTrend> {
        val byExercise = setsInRange.groupBy { it.exerciseId }
        return bests.map { best ->
            val points = byExercise[best.exerciseId].orEmpty()
                .groupBy { it.date }
                .mapNotNull { (date, sets) ->
                    val e1rm = sets.maxOf { estimatedOneRepMax(it.weightKg, it.reps) }
                    if (e1rm > 0.0) E1rmPoint(date, e1rm) else null
                }
                .sortedBy { it.date }
            PersonalRecordTrend(
                exerciseId = best.exerciseId,
                name = best.name,
                maxWeightKg = best.maxWeightKg,
                bestE1rmKg = points.maxOfOrNull { it.e1rmKg },
                points = points,
            )
        }
    }

    /**
     * Heat 0..1 per muscle group, relative to the most-trained group (by set count, so a heavy leg day
     * doesn't drown out arms). All zeros when nothing was trained.
     */
    fun muscleHeat(workload: List<MuscleGroupWorkload>): Map<MuscleGroup, Float> {
        val max = workload.maxOfOrNull { it.setCount } ?: 0
        return workload.associate { it.muscleGroup to if (max == 0) 0f else it.setCount.toFloat() / max }
    }

    /** Strength muscle groups the balance view always shows (and may call out as neglected); the
     * remaining groups (forearm, functional, cardio, stretching) appear only once trained. */
    val MAJOR_GROUPS: List<MuscleGroup> = listOf(
        MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.DELTOIDS, MuscleGroup.BICEPS,
        MuscleGroup.TRICEPS, MuscleGroup.ABS, MuscleGroup.LEGS, MuscleGroup.GLUTEUS,
    )

    /** Groups to draw in the balance grid: every major group, plus any other group with sets. */
    fun visibleGroups(workload: List<MuscleGroupWorkload>): List<MuscleGroupWorkload> =
        workload.filter { it.muscleGroup in MAJOR_GROUPS || it.setCount > 0 }

    /** The least-trained major group worth calling out: only when something was trained at all and
     * that group got under a third of the top group's sets. */
    fun leastTrained(workload: List<MuscleGroupWorkload>): MuscleGroup? {
        val max = workload.maxOfOrNull { it.setCount } ?: return null
        if (max == 0) return null
        val min = workload.filter { it.muscleGroup in MAJOR_GROUPS }.minByOrNull { it.setCount } ?: return null
        return if (min.setCount * 3 < max) min.muscleGroup else null
    }
}
