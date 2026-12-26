package com.fitviet.app.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * One coaching hint for Home's "Gợi ý cho bạn" card (plan W1-C). Each one comes from the user's own
 * data and carries one action; nothing generic, so the card stays hidden when nothing applies.
 * [key] identifies the hint for "hide for today" (same hint, same day = stays hidden).
 */
sealed interface CoachInsight {
    val key: String

    /** (3) N sessions left to meet this week's goal. */
    data class WeekClose(val remaining: Int, val daysLeft: Int, val streakWeeks: Int) : CoachInsight {
        override val key: String get() = "week_close"
    }

    /** (6) A deload week of the active plan starts within a week, or is running now ([startsInDays] 0). */
    data class DeloadAhead(val startsInDays: Int) : CoachInsight {
        override val key: String get() = "deload"
    }

    /** (2) No new best on this exercise in its last [sessions] sessions. */
    data class Stalled(val exerciseId: Long, val exerciseName: String, val sessions: Int, val bestKg: Double) : CoachInsight {
        override val key: String get() = "stalled_$exerciseId"
    }

    /** (1) A major muscle group trained before but not in the last [days] days. */
    data class Neglected(val muscleGroup: MuscleGroup, val days: Int) : CoachInsight {
        override val key: String get() = "neglected_${muscleGroup.name}"
    }

    /** (4) The next lifetime-volume milestone is about one session away. */
    data class TonnageNear(val milestoneKg: Double, val remainingKg: Double) : CoachInsight {
        override val key: String get() = "tonnage_${milestoneKg.toLong()}"
    }

    /** (5) Average daily protein over the logged days of the past week is below target. */
    data class LowProtein(val averageG: Int, val targetG: Int, val loggedDays: Int) : CoachInsight {
        override val key: String get() = "protein"
    }
}

/** One counted set as the insight rules need it (warm-ups and deleted rows already excluded). */
data class InsightSet(val exerciseId: Long, val muscleGroupCode: String, val date: LocalDate, val weightKg: Double, val reps: Int)

/** A plan week: its first planned day and its phase name ([PlanPhase.name]). */
data class PlanWeekWindow(val start: LocalDate, val phase: String)

data class CoachInputs(
    val today: LocalDate,
    val streak: WeekStreakState,
    /** Sets of roughly the last [CoachInsights.SET_WINDOW_DAYS] days. */
    val sets: List<InsightSet> = emptyList(),
    val exerciseNames: Map<Long, String> = emptyMap(),
    /** Volume of every completed session, oldest first. */
    val sessionVolumesKg: List<Double> = emptyList(),
    /** Protein logged per day for the days before today (only days with meals). */
    val proteinByDay: Map<LocalDate, Int> = emptyMap(),
    val proteinTargetG: Int = 0,
    val planWeeks: List<PlanWeekWindow> = emptyList(),
)

/**
 * Rule-based, transparent coaching hints. [compute] returns every hint that applies, most useful
 * first; Home shows the first one not hidden today ([pick]).
 *
 * Priority: an urgent week close (≤ 3 days left or 1 session left) > deload ahead > stalled lift >
 * neglected muscle group > tonnage milestone near > low protein > a non-urgent week close.
 */
object CoachInsights {
    const val SET_WINDOW_DAYS = 56L
    const val NEGLECT_DAYS = 14
    const val STALL_SESSIONS = 3
    const val STALL_RECENT_DAYS = 14L
    const val MIN_SESSIONS_FOR_NEGLECT = 2
    const val MIN_PROTEIN_DAYS = 3
    const val LOW_PROTEIN_RATIO = 0.8
    const val DELOAD_LOOKAHEAD_DAYS = 7
    const val URGENT_DAYS_LEFT = 3

    /** Lifetime-volume milestones in kg (1 t … 1 000 t). */
    val TONNAGE_MILESTONES_KG = listOf(1_000.0, 5_000.0, 10_000.0, 25_000.0, 50_000.0, 100_000.0, 250_000.0, 500_000.0, 1_000_000.0)

    fun compute(inputs: CoachInputs): List<CoachInsight> {
        val weekClose = weekClose(inputs.streak)
        val urgent = weekClose != null &&
            (weekClose.daysLeft <= URGENT_DAYS_LEFT || weekClose.remaining == 1)
        return listOfNotNull(
            weekClose.takeIf { urgent },
            deload(inputs.today, inputs.planWeeks),
            stalled(inputs.today, inputs.sets, inputs.exerciseNames),
            neglected(inputs.today, inputs.sets),
            tonnage(inputs.sessionVolumesKg),
            lowProtein(inputs.proteinByDay, inputs.proteinTargetG),
            weekClose.takeIf { !urgent },
        )
    }

    /** The first insight whose key isn't hidden today. */
    fun pick(insights: List<CoachInsight>, hiddenKeys: Set<String>): CoachInsight? = insights.firstOrNull { it.key !in hiddenKeys }

    internal fun weekClose(streak: WeekStreakState): CoachInsight.WeekClose? {
        val week = streak.thisWeek
        if (!streak.hasHistory || streak.isPaused || week.outcome != WeekOutcome.PENDING) return null
        if (week.remaining <= 0 || !week.reachable) return null
        return CoachInsight.WeekClose(week.remaining, week.daysLeft, streak.weeks)
    }

    internal fun deload(today: LocalDate, weeks: List<PlanWeekWindow>): CoachInsight.DeloadAhead? {
        val deloads = weeks.filter { it.phase == PlanPhase.DELOAD.name }
        for (week in deloads.sortedBy { it.start }) {
            val days = ChronoUnit.DAYS.between(today, week.start)
            if (days in -6L..0L) return CoachInsight.DeloadAhead(0)
            if (days in 1L..DELOAD_LOOKAHEAD_DAYS.toLong()) return CoachInsight.DeloadAhead(days.toInt())
        }
        return null
    }

    /**
     * An exercise is stalled when its last [STALL_SESSIONS] training days (each day's best estimated
     * 1RM) all failed to beat the best of the days before them, with at least one earlier day to
     * compare against and the latest day inside [STALL_RECENT_DAYS]. Bodyweight-only work is skipped.
     * When several stall, the one trained most often wins.
     */
    internal fun stalled(today: LocalDate, sets: List<InsightSet>, names: Map<Long, String>): CoachInsight.Stalled? {
        val candidates = sets.filter { it.weightKg > 0.0 && it.reps > 0 }.groupBy { it.exerciseId }.mapNotNull { (id, exerciseSets) ->
            val bestByDay = exerciseSets.groupBy { it.date }
                .mapValues { (_, day) -> day.maxOf { ProgressStatsCalculator.estimatedOneRepMax(it.weightKg, it.reps) } }
                .toSortedMap()
            if (bestByDay.size < STALL_SESSIONS + 1) return@mapNotNull null
            val days = bestByDay.keys.toList()
            if (ChronoUnit.DAYS.between(days.last(), today) > STALL_RECENT_DAYS) return@mapNotNull null
            val values = bestByDay.values.toList()
            val earlierBest = values.dropLast(STALL_SESSIONS).max()
            val recent = values.takeLast(STALL_SESSIONS)
            if (recent.any { it > earlierBest + 0.01 }) return@mapNotNull null
            val name = names[id] ?: return@mapNotNull null
            val bestKg = exerciseSets.maxOf { it.weightKg }
            Triple(CoachInsight.Stalled(id, name, STALL_SESSIONS, bestKg), bestByDay.size, days.last())
        }
        return candidates.maxWithOrNull(compareBy({ it.second }, { it.third }))?.first
    }

    /**
     * A major group with sets in the older part of the window but none in the last [NEGLECT_DAYS]
     * days, while the user did train in those days (on ≥ [MIN_SESSIONS_FOR_NEGLECT] days), so an
     * absence from the gym isn't reported as neglect. The group with the most earlier sets wins.
     */
    internal fun neglected(today: LocalDate, sets: List<InsightSet>): CoachInsight.Neglected? {
        val recentStart = today.minusDays(NEGLECT_DAYS - 1L)
        val (recent, earlier) = sets.filter { !it.date.isAfter(today) }.partition { !it.date.isBefore(recentStart) }
        if (recent.map { it.date }.distinct().size < MIN_SESSIONS_FOR_NEGLECT) return null
        val recentGroups = recent.map { it.muscleGroupCode }.toSet()
        val earlierCounts = earlier.groupingBy { it.muscleGroupCode }.eachCount()
        val group = ProgressStatsCalculator.MAJOR_GROUPS
            .filter { it.name !in recentGroups && (earlierCounts[it.name] ?: 0) > 0 }
            .maxByOrNull { earlierCounts[it.name] ?: 0 }
            ?: return null
        return CoachInsight.Neglected(group, NEGLECT_DAYS)
    }

    /**
     * The next lifetime-volume milestone, when what's left is within one typical session (the average
     * of the last 5) and at least half of it is already lifted.
     */
    internal fun tonnage(sessionVolumesKg: List<Double>): CoachInsight.TonnageNear? {
        val lifted = sessionVolumesKg.sum()
        val recent = sessionVolumesKg.takeLast(5).filter { it > 0.0 }
        if (recent.isEmpty()) return null
        val typical = recent.average()
        val next = TONNAGE_MILESTONES_KG.firstOrNull { it > lifted } ?: return null
        val remaining = next - lifted
        if (lifted < next / 2 || remaining > typical) return null
        return CoachInsight.TonnageNear(next, remaining)
    }

    /** Average over logged days only (an unlogged day says nothing about what was eaten). */
    internal fun lowProtein(proteinByDay: Map<LocalDate, Int>, targetG: Int): CoachInsight.LowProtein? {
        if (targetG <= 0) return null
        val logged = proteinByDay.values.filter { it > 0 }
        if (logged.size < MIN_PROTEIN_DAYS) return null
        val average = logged.average()
        if (average >= targetG * LOW_PROTEIN_RATIO) return null
        return CoachInsight.LowProtein(average.toInt(), targetG, logged.size)
    }
}
