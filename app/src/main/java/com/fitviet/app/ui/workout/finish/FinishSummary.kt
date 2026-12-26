package com.fitviet.app.ui.workout.finish

import com.fitviet.app.domain.CaloriesCalculator
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.ui.share.ShareCardInput
import com.fitviet.app.ui.share.SharePr
import com.fitviet.app.ui.workout.LivePr
import com.fitviet.app.ui.workout.WorkoutBlockPlan
import com.fitviet.app.ui.workout.WorkoutUiState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Read-only view of a finished [WorkoutUiState] for the finish screen and its share card, so neither
 * needs anything new from the ViewModel (plan W2-D, owned package).
 */
data class FinishSummary(
    val dayLabel: String,
    val elapsedSeconds: Int,
    val volumeKg: Double,
    val workingSets: Int,
    val totalReps: Int,
    val kcal: Int,
    val prs: List<LivePr>,
    val muscles: List<MuscleGroup>,
    val comparison: FinishComparison?,
    val notes: String,
    val planNumber: Int?,
    val planTotal: Int?,
    val savedTemplateName: String?,
    val backdatedStartMillis: Long?,
    /** Week streak the ViewModel read on finish; the fallback when [FinishExtras.week] is missing. */
    val streakWeeks: Int,
) {
    val isBodyweightOnly: Boolean get() = volumeKg < 1.0 && totalReps > 0

    fun sessionDate(zone: ZoneId = ZoneId.systemDefault(), today: LocalDate = LocalDate.now()): LocalDate =
        backdatedStartMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() } ?: today

    /** Card input with an already-localized [title]. Never includes body weight. */
    fun toShareInput(title: String, weekStreak: Int, date: LocalDate = sessionDate()): ShareCardInput = ShareCardInput(
        sessionTitle = title,
        date = date,
        durationSeconds = elapsedSeconds,
        totalVolumeKg = volumeKg,
        workingSets = workingSets,
        totalReps = totalReps,
        prs = prs.map { SharePr(it.exerciseName, it.weightKg) },
        muscles = muscles,
        weekStreak = weekStreak,
    )
}

fun WorkoutUiState.toFinishSummary(): FinishSummary {
    val exercisesDone = blocks.flatMap { block ->
        when (block) {
            is WorkoutBlockPlan.Straight -> listOf(block.plan.exercise to block.plan.exerciseOrder)
            is WorkoutBlockPlan.Superset -> listOf(block.plan.exerciseA to block.plan.orderA, block.plan.exerciseB to block.plan.orderB)
        }
    }.map { (exercise, order) -> exercise to loggedFor(order) }
        .filter { (_, sets) -> sets.any { !it.isWarmup } }
    val workingSetsLogged = exercisesDone.flatMap { (_, sets) -> sets.filter { !it.isWarmup } }
    return FinishSummary(
        dayLabel = dayLabel,
        elapsedSeconds = sessionElapsedSeconds,
        volumeKg = sessionTotalVolumeKg,
        workingSets = sessionTotalSets,
        totalReps = workingSetsLogged.sumOf { it.reps },
        kcal = CaloriesCalculator.estimateKcal(sessionElapsedSeconds),
        prs = sessionPrs.sortedByDescending { it.weightKg },
        muscles = exercisesDone
            .mapNotNull { (exercise, _) -> MuscleGroup.entries.firstOrNull { it.name == exercise.muscleGroupCode } }
            .distinct(),
        comparison = FinishComparison.compute(
            current = exercisesDone.map { (exercise, sets) -> Triple(exercise.id, exercise.nameVi, sets) },
            previous = previousSets,
        ),
        notes = notes,
        planNumber = sessionNumberInPlan,
        planTotal = sessionTotalInPlan,
        savedTemplateName = savedTemplateName,
        backdatedStartMillis = backdatedStartMillis,
        streakWeeks = sessionStreakDays,
    )
}
