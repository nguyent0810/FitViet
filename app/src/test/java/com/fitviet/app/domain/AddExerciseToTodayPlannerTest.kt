package com.fitviet.app.domain

import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.data.local.entity.MonthlyPlanExerciseEntity
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Covers the pure half of Exercise Detail's "Thêm vào buổi hôm nay":
 * [AddExerciseToTodayPlanner.decide] (which day qualifies, duplicates, the lock rule, where the
 * new row goes) and the two prescription paths
 * [com.fitviet.app.data.repository.RoomMonthlyPlanRepository.addExerciseToToday] relies on — the
 * generator's own progression forced onto a one-exercise catalog, and the fallback used when that
 * can't be computed.
 */
class AddExerciseToTodayPlannerTest {

    private val today = TodayPlanDayState.HasSession(dayId = 42L, sessionType = "Push")

    private fun row(exerciseId: Long, orderIndex: Int) = MonthlyPlanExerciseEntity(
        id = exerciseId * 10,
        monthlyPlanDayId = 42L,
        exerciseId = exerciseId,
        orderIndex = orderIndex,
        tier = ExerciseTier.MAIN_COMPOUND.name,
        selectionReasonCode = "test",
        targetSets = 3,
        targetRepsMin = 8,
        targetRepsMax = 10,
    )

    private fun exercise(
        id: Long = 7L,
        muscleGroupCode: String = MuscleGroup.CHEST.name,
        movementType: String = MovementType.COMPOUND.name,
        equipment: String = "Tạ đòn + ghế",
        setsMin: Int = 3,
        setsMax: Int = 4,
        repsMin: Int = 8,
        repsMax: Int = 12,
    ) = ExerciseEntity(
        id = id,
        nameVi = "Bài $id",
        nameEn = "Exercise $id",
        gifAsset = "x.gif",
        primaryMuscle = "x",
        secondaryMuscles = emptyList(),
        equipment = equipment,
        instructions = emptyList(),
        suggestedSetsMin = setsMin,
        suggestedSetsMax = setsMax,
        suggestedRepsMin = repsMin,
        suggestedRepsMax = repsMax,
        suggestedRestSeconds = 90,
        muscleGroupCode = muscleGroupCode,
        movementType = movementType,
        difficultyCode = ExerciseDifficulty.BEGINNER.name,
    )

    // ---- decide ----

    @Test
    fun `no plan, a finished plan and a rest day all have nothing to add to`() {
        val rows = listOf(row(exerciseId = 1L, orderIndex = 0))
        listOf(TodayPlanDayState.NoPlan, TodayPlanDayState.PlanFinished, TodayPlanDayState.RestDay).forEach { state ->
            assertEquals(
                "state=$state",
                AddExerciseToTodayPlanner.Decision.NoTrainableDay,
                AddExerciseToTodayPlanner.decide(state, rows, hasLinkedSession = false, exerciseId = 9L),
            )
        }
    }

    @Test
    fun `a training day with zero exercises is not a trainable day`() {
        assertEquals(
            AddExerciseToTodayPlanner.Decision.NoTrainableDay,
            AddExerciseToTodayPlanner.decide(today, emptyList(), hasLinkedSession = false, exerciseId = 9L),
        )
    }

    @Test
    fun `a day with any linked workout session is locked`() {
        val rows = listOf(row(exerciseId = 1L, orderIndex = 0))
        assertEquals(
            AddExerciseToTodayPlanner.Decision.DayLocked,
            AddExerciseToTodayPlanner.decide(today, rows, hasLinkedSession = true, exerciseId = 9L),
        )
        // The lock wins even when the exercise is already there: nothing about a locked day's
        // list is reported as changeable.
        assertEquals(
            AddExerciseToTodayPlanner.Decision.DayLocked,
            AddExerciseToTodayPlanner.decide(today, rows, hasLinkedSession = true, exerciseId = 1L),
        )
    }

    @Test
    fun `an exercise already in today's session is not added twice`() {
        val rows = listOf(row(exerciseId = 1L, orderIndex = 0), row(exerciseId = 9L, orderIndex = 1))
        assertEquals(
            AddExerciseToTodayPlanner.Decision.AlreadyInSession,
            AddExerciseToTodayPlanner.decide(today, rows, hasLinkedSession = false, exerciseId = 9L),
        )
    }

    @Test
    fun `a new exercise is appended after the last row`() {
        val rows = listOf(row(exerciseId = 1L, orderIndex = 0), row(exerciseId = 2L, orderIndex = 1))
        assertEquals(
            AddExerciseToTodayPlanner.Decision.Append(dayId = 42L, orderIndex = 2),
            AddExerciseToTodayPlanner.decide(today, rows, hasLinkedSession = false, exerciseId = 9L),
        )
    }

    @Test
    fun `the appended index is one past the highest existing index, not the row count`() {
        // Gapped and unsorted on purpose: size + 1 would collide with the row already at index 3.
        val rows = listOf(row(exerciseId = 3L, orderIndex = 5), row(exerciseId = 1L, orderIndex = 0), row(exerciseId = 2L, orderIndex = 3))
        assertEquals(
            AddExerciseToTodayPlanner.Decision.Append(dayId = 42L, orderIndex = 6),
            AddExerciseToTodayPlanner.decide(today, rows, hasLinkedSession = false, exerciseId = 9L),
        )
    }

    // ---- tier / reason code ----

    @Test
    fun `compound movements are filed as secondary compounds, everything else as isolation`() {
        assertEquals(ExerciseTier.SECONDARY_COMPOUND, AddExerciseToTodayPlanner.tierFor(MovementType.COMPOUND.name))
        assertEquals(ExerciseTier.ISOLATION, AddExerciseToTodayPlanner.tierFor(MovementType.ISOLATION.name))
        assertEquals(ExerciseTier.ISOLATION, AddExerciseToTodayPlanner.tierFor("SOMETHING_UNKNOWN"))
    }

    @Test
    fun `the reason code marks the row as user-added and keeps the muscle group`() {
        assertEquals("USER_ADDED|CHEST", AddExerciseToTodayPlanner.reasonCode("CHEST"))
    }

    // ---- fallback prescription ----

    @Test
    fun `fallback prescription is the midpoint of suggested sets and the suggested rep range`() {
        val prescription = AddExerciseToTodayPlanner.fallbackPrescription(exercise(setsMin = 3, setsMax = 5, repsMin = 8, repsMax = 12))
        assertEquals(AddExerciseToTodayPlanner.Prescription(targetSets = 4, targetRepsMin = 8, targetRepsMax = 12), prescription)
    }

    @Test
    fun `fallback prescription never yields zero sets, zero reps or an inverted range`() {
        val prescription = AddExerciseToTodayPlanner.fallbackPrescription(exercise(setsMin = 0, setsMax = 0, repsMin = 0, repsMax = 0))
        assertEquals(AddExerciseToTodayPlanner.Prescription(targetSets = 1, targetRepsMin = 1, targetRepsMax = 1), prescription)

        val inverted = AddExerciseToTodayPlanner.fallbackPrescription(exercise(repsMin = 12, repsMax = 8))
        assertEquals(12, inverted.targetRepsMin)
        assertEquals(12, inverted.targetRepsMax)
    }

    // ---- the generator path the repository uses for the real prescription ----

    /** Mirrors `RoomMonthlyPlanRepository.generatorPrescriptionFor`: a catalog holding only the
     * chosen exercise, no equipment profile, a slot narrowed to the exercise's own muscle group. */
    private fun generatorPrescription(
        exercise: ExerciseEntity,
        goal: TrainingGoal,
        phase: PlanPhase,
        weekIndex: Int,
        personalBest: LiftedSet? = null,
        repStyleOverride: TrainingGoal? = null,
    ): MonthlyPlanExerciseDraft? {
        val input = MonthlyPlanGenerationInput(
            goal = goal,
            level = ExerciseDifficulty.BEGINNER,
            splitTemplate = SplitTemplate.PPL,
            daysPerWeek = 3,
            totalWeeks = 4,
            equipmentProfile = null,
            sessionDurationTargetMinutes = 60,
            catalog = listOf(exercise),
            personalBests = if (personalBest != null) mapOf(exercise.id to personalBest) else emptyMap(),
            today = LocalDate.of(2024, 1, 3),
        )
        return MonthlyPlanGenerator.generateDayExercises(
            input,
            SessionTypeSlot(label = "Push", muscleGroups = setOf(MuscleGroup.valueOf(exercise.muscleGroupCode)), repStyleOverride = repStyleOverride),
            phase,
            weekIndex,
            onlyTier = AddExerciseToTodayPlanner.tierFor(exercise.movementType),
        ).singleOrNull()
    }

    @Test
    fun `a one-exercise catalog forces the generator to prescribe exactly the chosen exercise`() {
        // A compound that is also on the generator's curated "main compound" allowlist by name
        // would be filtered OUT of the SECONDARY_COMPOUND tier — the pick must still land on it
        // (tier filters fall back to "any candidate" rather than returning nothing).
        val compound = exercise(id = 7L, movementType = MovementType.COMPOUND.name)
        val isolation = exercise(id = 8L, movementType = MovementType.ISOLATION.name, muscleGroupCode = MuscleGroup.BICEPS.name)

        assertEquals(7L, generatorPrescription(compound, TrainingGoal.HYPERTROPHY, PlanPhase.BASE, weekIndex = 0)?.exerciseId)
        assertEquals(8L, generatorPrescription(isolation, TrainingGoal.HYPERTROPHY, PlanPhase.BASE, weekIndex = 0)?.exerciseId)
    }

    @Test
    fun `the prescription follows the plan week's progression and seeds weight from the personal best`() {
        val chosen = exercise(setsMin = 3, setsMax = 4, repsMin = 8, repsMax = 12)

        // HYPERTROPHY: base sets = midpoint(3, 4) = 4, reps step up one per week from the minimum.
        val weekTwo = generatorPrescription(chosen, TrainingGoal.HYPERTROPHY, PlanPhase.PEAK, weekIndex = 2, personalBest = LiftedSet(60.0, 8))!!
        assertEquals(4, weekTwo.targetSets)
        assertEquals(10, weekTwo.targetRepsMin)
        assertEquals(10, weekTwo.targetRepsMax)
        assertEquals(60.0, weekTwo.targetWeightKg!!, 0.0001)
        assertNull("the generator never auto-pairs supersets", weekTwo.supersetGroup)

        // No logged history yet -> no target weight (the live session falls back to its default).
        val noHistory = generatorPrescription(chosen, TrainingGoal.HYPERTROPHY, PlanPhase.BASE, weekIndex = 0)!!
        assertEquals(8, noHistory.targetRepsMin)
        assertNull(noHistory.targetWeightKg)
    }

    @Test
    fun `a slot's rep-style override beats the plan goal, as it does for generated rows`() {
        val chosen = exercise(setsMin = 3, setsMax = 4, repsMin = 5, repsMax = 8)
        // STRENGTH holds reps at the minimum and adds 2,5kg per week for a chest movement.
        val strength = generatorPrescription(
            chosen,
            goal = TrainingGoal.HYPERTROPHY,
            phase = PlanPhase.BUILD,
            weekIndex = 1,
            personalBest = LiftedSet(50.0, 5),
            repStyleOverride = TrainingGoal.STRENGTH,
        )!!
        assertEquals(5, strength.targetRepsMin)
        assertEquals(5, strength.targetRepsMax)
        assertEquals(52.5, strength.targetWeightKg!!, 0.0001)
    }

    @Test
    fun `an exercise the plan's equipment profile would exclude can still be prescribed when added by hand`() {
        // "Tạ đòn + ghế" is not in the HOME_DUMBBELLS profile; the repository passes no profile at
        // all for a hand-picked exercise, so it is still prescribed.
        val barbell = exercise(equipment = "Tạ đòn + ghế")
        assertEquals(false, EquipmentProfiles.allows(EquipmentProfiles.HOME_DUMBBELLS, barbell.equipment))
        assertEquals(barbell.id, generatorPrescription(barbell, TrainingGoal.GENERAL_FITNESS, PlanPhase.BASE, weekIndex = 0)?.exerciseId)
    }
}
