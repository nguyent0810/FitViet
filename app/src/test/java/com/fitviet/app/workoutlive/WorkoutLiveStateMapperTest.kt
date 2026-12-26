package com.fitviet.app.workoutlive

import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.domain.ExerciseDifficulty
import com.fitviet.app.domain.MovementType
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.domain.WorkoutSessionSource
import com.fitviet.app.ui.workout.LoggedSet
import com.fitviet.app.ui.workout.NoSessionReason
import com.fitviet.app.ui.workout.PlannedSet
import com.fitviet.app.ui.workout.StraightBlockPlan
import com.fitviet.app.ui.workout.SupersetBlockPlan
import com.fitviet.app.ui.workout.WorkoutBlockPlan
import com.fitviet.app.ui.workout.WorkoutPhase
import com.fitviet.app.ui.workout.WorkoutUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutLiveStateMapperTest {

    private fun exercise(id: Long, vi: String, en: String) = ExerciseEntity(
        id = id,
        nameVi = vi,
        nameEn = en,
        gifAsset = "test.gif",
        primaryMuscle = "Test",
        secondaryMuscles = emptyList(),
        equipment = "Test",
        instructions = emptyList(),
        suggestedSetsMin = 3,
        suggestedSetsMax = 3,
        suggestedRepsMin = 8,
        suggestedRepsMax = 8,
        suggestedRestSeconds = 60,
        muscleGroupCode = MuscleGroup.CHEST.name,
        movementType = MovementType.COMPOUND.name,
        difficultyCode = ExerciseDifficulty.BEGINNER.name,
    )

    private val bench = exercise(1, "Đẩy ngực tạ đòn", "Bench press")
    private val row = exercise(2, "Chèo tạ đòn", "Barbell row")
    private val fly = exercise(3, "Ép ngực cáp", "Cable fly")
    private val raise = exercise(4, "Nâng vai ngang", "Lateral raise")

    private val benchBlock = WorkoutBlockPlan.Straight(
        StraightBlockPlan(
            exercise = bench,
            plannedSets = listOf(PlannedSet(20.0, 10, isWarmup = true), PlannedSet(60.0, 8), PlannedSet(60.0, 8), PlannedSet(60.0, 8)),
            exerciseOrder = 0,
        ),
    )
    private val rowBlock = WorkoutBlockPlan.Straight(StraightBlockPlan(row, List(3) { PlannedSet(50.0, 10) }, exerciseOrder = 1))
    private val supersetBlock = WorkoutBlockPlan.Superset(
        SupersetBlockPlan(fly, PlannedSet(15.0, 12), raise, PlannedSet(0.0, 15), totalRounds = 3, orderA = 2, orderB = 3),
    )

    private fun base(phase: WorkoutPhase) = WorkoutUiState(
        isLoading = false,
        dayLabel = "Thân trên A",
        blocks = listOf(benchBlock, rowBlock, supersetBlock),
        phase = phase,
    )

    private fun map(state: WorkoutUiState) = WorkoutLiveStateMapper.map(state, restDeadlineElapsedMillis = 90_000L, sessionStartElapsedMillis = 5_000L)

    @Test
    fun `no notification outside a running session`() {
        assertNull(map(WorkoutUiState()))
        assertNull(map(base(WorkoutPhase.StraightLog).copy(isLoading = true)))
        assertNull(map(base(WorkoutPhase.SessionFinished)))
        assertNull(map(base(WorkoutPhase.NoSessionToday(NoSessionReason.CHOOSE))))
        assertNull(map(base(WorkoutPhase.AwaitingPlanGeneration)))
    }

    @Test
    fun `no notification for a backdated session`() {
        assertNull(map(base(WorkoutPhase.StraightLog).copy(sessionSource = WorkoutSessionSource.BACKDATED)))
    }

    @Test
    fun `logging a working set numbers working sets apart from warm-ups and uses the edited values`() {
        val state = base(WorkoutPhase.StraightLog).copy(
            currentSetIndex = 2,
            editableWeightKg = 62.5,
            editableReps = 7,
            loggedSetsByOrder = mapOf(0 to listOf(LoggedSet(1, 0, 0, 20.0, 10, true), LoggedSet(1, 0, 1, 60.0, 8))),
        )
        val live = map(state) as WorkoutLiveState.Working
        assertEquals(LiveSetInfo("Đẩy ngực tạ đòn", "Bench press", setNumber = 2, setCount = 3, weightKg = 62.5, reps = 7), live.current)
        assertEquals(2, live.doneSets)
        assertEquals(4 + 3 + 6, live.totalSets)
        assertEquals(listOf(4, 3, 6), live.blockSetCounts)
        assertEquals(5_000L, live.sessionStartElapsedMillis)
        assertEquals("Thân trên A", live.sessionTitle)
    }

    @Test
    fun `a warm-up is labelled as one`() {
        val live = map(base(WorkoutPhase.StraightLog).copy(currentSetIndex = 0, editableWeightKg = 20.0, editableReps = 10)) as WorkoutLiveState.Working
        val current = live.current!!
        assertTrue(current.isWarmup)
        assertEquals(1, current.setNumber)
        assertEquals(1, current.setCount)
    }

    @Test
    fun `a drop set names the working set it continues and does not count as a set of its own`() {
        val withDrop = benchBlock.plan.copy(
            plannedSets = listOf(PlannedSet(60.0, 8), PlannedSet(60.0, 8), PlannedSet(47.5, 8, com.fitviet.app.domain.SetType.DROP), PlannedSet(60.0, 8)),
        )
        val state = base(WorkoutPhase.StraightLog).copy(
            blocks = listOf(WorkoutBlockPlan.Straight(withDrop), rowBlock, supersetBlock),
            currentSetIndex = 2,
            editableWeightKg = 47.5,
            editableReps = 8,
        )
        val current = (map(state) as WorkoutLiveState.Working).current!!
        assertTrue(current.isDrop)
        assertEquals(2, current.setNumber) // "Drop set sau set 2"
        assertEquals(3, current.setCount) // three working sets, the drop isn't one
        assertEquals(3, (map(state.copy(currentSetIndex = 3)) as WorkoutLiveState.Working).current!!.setNumber) // the set after it is set 3
    }

    @Test
    fun `rest between sets carries the deadline and the next set of the same exercise`() {
        val state = base(WorkoutPhase.StraightRest).copy(currentSetIndex = 3, editableWeightKg = 60.0, editableReps = 8, restTotalSeconds = 75)
        val live = map(state) as WorkoutLiveState.Resting
        assertEquals(90_000L, live.restEndsAtElapsedMillis)
        assertEquals(75, live.restTotalSeconds)
        val next = live.next!!
        assertEquals(3, next.setNumber)
        assertEquals("Đẩy ngực tạ đòn", next.exerciseNameVi)
    }

    @Test
    fun `rest between exercises names the next block's first open set`() {
        val state = base(WorkoutPhase.StraightRest).copy(
            currentSetIndex = 4,
            pendingNextBlockIndex = 1,
            loggedSetsByOrder = mapOf(1 to listOf(LoggedSet(2, 1, 0, 50.0, 10))),
        )
        val next = (map(state) as WorkoutLiveState.Resting).next!!
        assertEquals("Chèo tạ đòn", next.exerciseNameVi)
        assertEquals(2, next.setNumber)
        assertEquals(50.0, next.weightKg, 0.0)
    }

    @Test
    fun `rest before a superset names exercise A's next round`() {
        val state = base(WorkoutPhase.StraightRest).copy(currentSetIndex = 3, pendingNextBlockIndex = 2)
        val next = (map(state) as WorkoutLiveState.Resting).next!!
        assertEquals("Ép ngực cáp", next.exerciseNameVi)
        assertTrue(next.isSupersetRound)
        assertEquals(1, next.setNumber)
    }

    @Test
    fun `a free session with everything done rests with nothing next`() {
        val state = base(WorkoutPhase.StraightRest).copy(blocks = listOf(rowBlock), currentSetIndex = 3)
        assertNull((map(state) as WorkoutLiveState.Resting).next)
    }

    @Test
    fun `superset work shows the round and the current exercise`() {
        val state = base(WorkoutPhase.SupersetWork).copy(currentBlockIndex = 2, supersetRound = 2, supersetSub = 1, editableWeightKg = 0.0, editableReps = 15)
        val current = (map(state) as WorkoutLiveState.Working).current!!
        assertEquals("Nâng vai ngang", current.exerciseNameVi)
        assertEquals(2, current.setNumber)
        assertEquals(3, current.setCount)
        assertTrue(current.isSupersetRound)
    }

    @Test
    fun `superset rest is flagged and names the next round`() {
        val state = base(WorkoutPhase.SupersetRest).copy(currentBlockIndex = 2, supersetRound = 1)
        val live = map(state) as WorkoutLiveState.Resting
        assertTrue(live.isSupersetRest)
        val next = live.next!!
        assertEquals(2, next.setNumber)
        assertEquals("Ép ngực cáp", next.exerciseNameVi)
    }

    @Test
    fun `a finished superset block waits with nothing current`() {
        val live = map(base(WorkoutPhase.SupersetBlockDone).copy(currentBlockIndex = 2)) as WorkoutLiveState.Working
        assertNull(live.current)
    }

    @Test
    fun `an empty free session is live with nothing to log`() {
        val live = map(base(WorkoutPhase.StraightLog).copy(blocks = emptyList())) as WorkoutLiveState.Working
        assertNull(live.current)
        assertEquals(0, live.totalSets)
    }

    @Test
    fun `ticking fields do not change the mapped state`() {
        val a = base(WorkoutPhase.StraightRest).copy(currentSetIndex = 2, restSecondsRemaining = 50, sessionElapsedSeconds = 100)
        val b = a.copy(restSecondsRemaining = 49, sessionElapsedSeconds = 101)
        assertEquals(map(a), map(b))
    }
}
