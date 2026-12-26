package com.fitviet.app.domain

import java.time.LocalDate

/** One point of the per-exercise progress chart: that day's best set and its Epley estimate. */
data class ExerciseProgressPoint(val date: LocalDate, val weightKg: Double, val reps: Int, val estimatedOneRepMaxKg: Double)

/**
 * The "Tiến bộ" tab of an exercise: chart points oldest -> newest, the best estimated 1RM (the PR
 * marker), the heaviest weight lifted, and the most recent sessions (newest first). Built from
 * [ExerciseHistoryEntry] (one best set per date, see [ExerciseHistoryCalculator]). Bodyweight
 * entries (0 kg) have no meaningful 1RM: they still count as sessions, but [hasLoad] is false when
 * every entry is unloaded, and the screen then charts reps instead.
 */
data class ExerciseProgressSummary(
    val points: List<ExerciseProgressPoint>,
    val best: ExerciseProgressPoint?,
    val heaviestKg: Double,
    val bestReps: Int,
    val recent: List<ExerciseHistoryEntry>,
    val hasLoad: Boolean,
) {
    /** Change of the charted value from the first to the last point (kg of 1RM, or reps). */
    val change: Double
        get() {
            if (points.size < 2) return 0.0
            return if (hasLoad) {
                points.last().estimatedOneRepMaxKg - points.first().estimatedOneRepMaxKg
            } else {
                (points.last().reps - points.first().reps).toDouble()
            }
        }

    companion object {
        const val RECENT_COUNT = 5

        fun estimatedOneRepMax(weightKg: Double, reps: Int): Double =
            if (weightKg <= 0.0 || reps <= 0) 0.0 else weightKg * (1 + reps.coerceAtMost(LoadCalculator.MAX_ESTIMATE_REPS) / LoadCalculator.EPLEY_DIVISOR)

        fun from(history: List<ExerciseHistoryEntry>): ExerciseProgressSummary {
            val points = history.sortedBy { it.date }.map { entry ->
                ExerciseProgressPoint(entry.date, entry.weightKg, entry.reps, estimatedOneRepMax(entry.weightKg, entry.reps))
            }
            val hasLoad = points.any { it.weightKg > 0.0 }
            val best = if (hasLoad) {
                points.maxWithOrNull(compareBy<ExerciseProgressPoint>({ it.estimatedOneRepMaxKg }, { it.date }))
            } else {
                points.maxWithOrNull(compareBy<ExerciseProgressPoint>({ it.reps }, { it.date }))
            }
            return ExerciseProgressSummary(
                points = points,
                best = best,
                heaviestKg = points.maxOfOrNull { it.weightKg } ?: 0.0,
                bestReps = points.maxOfOrNull { it.reps } ?: 0,
                recent = history.sortedByDescending { it.date }.take(RECENT_COUNT),
                hasLoad = hasLoad,
            )
        }
    }
}
