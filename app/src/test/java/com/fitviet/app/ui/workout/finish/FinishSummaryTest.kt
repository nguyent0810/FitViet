package com.fitviet.app.ui.workout.finish

import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.ui.workout.LivePr
import com.fitviet.app.ui.workout.LoggedSet
import com.fitviet.app.ui.workout.PlannedSet
import com.fitviet.app.ui.workout.StraightBlockPlan
import com.fitviet.app.ui.workout.WorkoutBlockPlan
import com.fitviet.app.ui.workout.WorkoutPhase
import com.fitviet.app.ui.workout.WorkoutUiState
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FinishSummaryTest {
    private fun exercise(id: Long, muscle: MuscleGroup) = ExerciseEntity(
        id = id, nameVi = "Bài $id", nameEn = "Ex $id", gifAsset = "", primaryMuscle = "", secondaryMuscles = emptyList(), equipment = "",
        instructions = emptyList(), suggestedSetsMin = 3, suggestedSetsMax = 4, suggestedRepsMin = 8, suggestedRepsMax = 12,
        suggestedRestSeconds = 90, muscleGroupCode = muscle.name, movementType = "COMPOUND", difficultyCode = "BEGINNER",
    )

    private val state = WorkoutUiState(
        isLoading = false,
        dayLabel = "Thân trên A",
        phase = WorkoutPhase.SessionFinished,
        blocks = listOf(
            WorkoutBlockPlan.Straight(StraightBlockPlan(exercise(1, MuscleGroup.CHEST), listOf(PlannedSet(60.0, 8)), exerciseOrder = 0)),
            WorkoutBlockPlan.Straight(StraightBlockPlan(exercise(2, MuscleGroup.BACK), listOf(PlannedSet(50.0, 10)), exerciseOrder = 1)),
            WorkoutBlockPlan.Straight(StraightBlockPlan(exercise(3, MuscleGroup.LEGS), listOf(PlannedSet(80.0, 5)), exerciseOrder = 2)),
        ),
        loggedSetsByOrder = mapOf(
            0 to listOf(LoggedSet(1, 0, 0, 20.0, 10, isWarmup = true), LoggedSet(1, 0, 1, 62.5, 8)),
            1 to listOf(LoggedSet(2, 1, 0, 50.0, 10)),
            2 to listOf(LoggedSet(3, 2, 0, 40.0, 10, isWarmup = true)),
        ),
        previousSets = mapOf(1L to listOf(PlannedSet(60.0, 8))),
        sessionPrs = listOf(LivePr(1, 2, "Bài 2", 50.0), LivePr(2, 1, "Bài 1", 62.5)),
        sessionElapsedSeconds = 1_800,
        sessionTotalVolumeKg = 1_000.0,
        sessionTotalSets = 2,
        sessionStreakDays = 4,
    )

    @Test
    fun `summary keeps only exercises with a working set`() {
        val s = state.toFinishSummary()
        assertEquals(listOf(MuscleGroup.CHEST, MuscleGroup.BACK), s.muscles)
        assertEquals(18, s.totalReps)
        assertEquals(listOf("Bài 1", "Bài 2"), s.prs.map { it.exerciseName })
        assertEquals(1, s.comparison!!.exercisesCompared)
        assertFalse(s.isBodyweightOnly)
    }

    @Test
    fun `share input carries the session facts and never a body weight`() {
        val input = state.toFinishSummary().toShareInput("Thân trên A", weekStreak = 5, date = LocalDate.of(2026, 12, 26))
        assertEquals(1_800, input.durationSeconds)
        assertEquals(1_000.0, input.totalVolumeKg, 0.0)
        assertEquals(2, input.prs.size)
        assertEquals(5, input.weekStreak)
    }

    @Test
    fun `a session with only bodyweight sets is flagged`() {
        val s = state.copy(sessionTotalVolumeKg = 0.0, loggedSetsByOrder = mapOf(0 to listOf(LoggedSet(1, 0, 0, 0.0, 12)))).toFinishSummary()
        assertTrue(s.isBodyweightOnly)
    }

    @Test
    fun `a backdated session is dated by its start`() {
        val millis = LocalDate.of(2026, 12, 20).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli() + 3_600_000
        val s = state.copy(backdatedStartMillis = millis).toFinishSummary()
        assertEquals(LocalDate.of(2026, 12, 20), s.sessionDate(java.time.ZoneOffset.UTC, today = LocalDate.of(2026, 12, 26)))
    }
}
