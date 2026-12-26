package com.fitviet.app.ui.workout.finish

import com.fitviet.app.data.local.entity.WorkoutSessionEntity
import com.fitviet.app.domain.WeekOutcome
import com.fitviet.app.domain.WeekStreakState
import com.fitviet.app.ui.workout.LoggedSet
import com.fitviet.app.ui.workout.PlannedSet
import java.time.LocalDate

/**
 * Plan W2-D — the facts the finish screen tells, computed from what the session already knows plus
 * one read of the week streak. Pure and Android-free (FinishInsightsTest).
 */

/** How this week's ring moves because of the session that just ended. */
data class FinishWeek(
    /** Sessions this week before this one (equal to [after] when the session landed in another week). */
    val before: Int,
    val after: Int,
    /** What the ring counts towards (see [com.fitviet.app.domain.ThisWeek.target]). */
    val target: Int,
    /** This session is the one that reached the week's goal. */
    val justMet: Boolean,
    /** The week was already met before this session (an extra session). */
    val alreadyMet: Boolean,
    val streakWeeks: Int,
    val paused: Boolean,
    val remaining: Int,
    val daysLeft: Int,
) {
    companion object {
        /**
         * @param countedThisWeek false for a backdated session that belongs to an earlier week: it
         * does not move this week's ring.
         */
        fun from(state: WeekStreakState, countedThisWeek: Boolean): FinishWeek {
            val week = state.thisWeek
            val after = week.sessions
            val before = if (countedThisWeek) (after - 1).coerceAtLeast(0) else after
            val target = week.target.coerceAtLeast(1)
            val met = week.outcome == WeekOutcome.MET
            return FinishWeek(
                before = before,
                after = after,
                target = target,
                justMet = countedThisWeek && met && before < target && after >= target,
                alreadyMet = met && before >= target,
                streakWeeks = state.weeks,
                paused = state.isPaused,
                remaining = week.remaining,
                daysLeft = week.daysLeft,
            )
        }
    }
}

/** One exercise compared with the last time it was trained: best working set then and now. */
data class ExerciseComparison(
    val exerciseName: String,
    val previousBest: PlannedSet,
    val currentBest: PlannedSet,
    val volumeDeltaKg: Double,
)

/** "So với lần trước": the same exercises, this session against the last time each was done. */
data class FinishComparison(
    val volumeDeltaKg: Double,
    val repsDelta: Int,
    val exercisesCompared: Int,
    /** Up to [MAX_ROWS] exercises, biggest improvement first. */
    val rows: List<ExerciseComparison>,
) {
    val improved: Boolean get() = volumeDeltaKg > 0.0 || (volumeDeltaKg == 0.0 && repsDelta > 0)

    companion object {
        const val MAX_ROWS = 3

        /**
         * @param current one entry per exercise done today: id, display name, logged sets.
         * @param previous the previous session's sets per exercise id ("Lần trước").
         * @return null when no exercise has both a working set today and a previous working set.
         */
        fun compute(current: List<Triple<Long, String, List<LoggedSet>>>, previous: Map<Long, List<PlannedSet>>): FinishComparison? {
            val compared = current.mapNotNull { (id, name, sets) ->
                val now = sets.filter { !it.isWarmup }
                val before = previous[id].orEmpty().filter { !it.isWarmup }
                if (now.isEmpty() || before.isEmpty()) return@mapNotNull null
                val nowVolume = now.sumOf { it.weightKg * it.reps }
                val beforeVolume = before.sumOf { it.weightKg * it.reps }
                Triple(
                    ExerciseComparison(
                        exerciseName = name,
                        previousBest = before.bestSet(),
                        currentBest = now.map { PlannedSet(it.weightKg, it.reps) }.bestSet(),
                        volumeDeltaKg = nowVolume - beforeVolume,
                    ),
                    now.sumOf { it.reps } - before.sumOf { it.reps },
                    nowVolume - beforeVolume,
                )
            }
            if (compared.isEmpty()) return null
            return FinishComparison(
                volumeDeltaKg = compared.sumOf { it.third },
                repsDelta = compared.sumOf { it.second },
                exercisesCompared = compared.size,
                rows = compared.map { it.first }
                    .sortedWith(compareByDescending<ExerciseComparison> { it.bestSetGain() }.thenByDescending { it.volumeDeltaKg })
                    .take(MAX_ROWS),
            )
        }

        /** Heaviest set, then most reps at that weight. */
        private fun List<PlannedSet>.bestSet(): PlannedSet = maxWith(compareBy<PlannedSet> { it.weightKg }.thenBy { it.reps })

        private fun ExerciseComparison.bestSetGain(): Double =
            (currentBest.weightKg - previousBest.weightKg) * 100 + (currentBest.reps - previousBest.reps)
    }
}

/** Which of the four finish moments this is (plan W2-D test variants). Earlier wins. */
enum class FinishVariant { FIRST_SESSION, WEEK_MET, PR, PLAIN }

fun finishVariant(isFirstSession: Boolean, week: FinishWeek?, prCount: Int): FinishVariant = when {
    isFirstSession -> FinishVariant.FIRST_SESSION
    week?.justMet == true -> FinishVariant.WEEK_MET
    prCount > 0 -> FinishVariant.PR
    else -> FinishVariant.PLAIN
}

/** Confetti is kept for moments that earned it: a record or the week goal (plan W2-D). */
fun finishCelebrates(week: FinishWeek?, prCount: Int): Boolean = prCount > 0 || week?.justMet == true

/**
 * Finds the row of the session that just finished without the ViewModel exposing its id: the
 * completed session with this label and duration that was written last. [sessions] is any order.
 */
fun findFinishedSession(sessions: List<WorkoutSessionEntity>, dayLabel: String, durationSeconds: Int): WorkoutSessionEntity? =
    sessions
        .filter { it.completedAt != null && it.dayLabel == dayLabel && it.durationSeconds == durationSeconds }
        .maxWithOrNull(compareBy<WorkoutSessionEntity> { it.updatedAt }.thenBy { it.id })

/** Whether a backdated session's [sessionDate] falls in the week of [today] (Monday start). */
fun isInCurrentWeek(sessionDate: LocalDate, today: LocalDate): Boolean {
    val monday = today.with(java.time.DayOfWeek.MONDAY)
    return !sessionDate.isBefore(monday) && !sessionDate.isAfter(today)
}
