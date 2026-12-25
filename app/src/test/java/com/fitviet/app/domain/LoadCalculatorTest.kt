package com.fitviet.app.domain

import com.fitviet.app.data.local.entity.ExerciseEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LoadCalculatorTest {
    private fun sets(vararg pairs: Pair<Double, Int>) = pairs.map { LiftedSet(it.first, it.second) }

    // ---- suggested weight ----

    @Test
    fun `a heavy set of few reps is not suggested for more reps`() {
        assertEquals(45.0, LoadCalculator.weightFor(LiftedSet(50.0, 6), reps = 9), 0.0)
    }

    @Test
    fun `repeating the same reps keeps exactly the weight lifted, whatever plates it was made of`() {
        for (weight in listOf(16.0, 20.0, 37.3, 60.0)) {
            for (reps in 1..20) assertEquals(weight, LoadCalculator.weightFor(LiftedSet(weight, reps), reps), 0.0)
        }
    }

    @Test
    fun `more reps than planned earn more weight, but endurance reps only a little`() {
        assertEquals(42.5, LoadCalculator.weightFor(LiftedSet(40.0, 10), reps = 8), 0.0)
        assertEquals(LoadCalculator.weightFor(LiftedSet(20.0, 12), 8), LoadCalculator.weightFor(LiftedSet(20.0, 40), 8), 0.0)
        assertEquals(20.0, LoadCalculator.weightFor(LiftedSet(20.0, 20), reps = 15), 0.0)
    }

    @Test
    fun `an exercise done without weights stays at zero`() {
        assertEquals(0.0, LoadCalculator.weightFor(LiftedSet(0.0, 15), reps = 10), 0.0)
    }

    // ---- ascending sets ----

    @Test
    fun `ascending sets step by 5 kg where the reps allow it`() {
        assertEquals(sets(50.0 to 15, 55.0 to 11, 60.0 to 8, 65.0 to 5), LoadCalculator.ascendingSets(LiftedSet(60.0, 8), 4))
        assertEquals(sets(45.0 to 12, 50.0 to 8, 55.0 to 4), LoadCalculator.ascendingSets(LiftedSet(50.0, 8), 3))
    }

    @Test
    fun `lighter weights step by 2,5 kg, and repeat a set rather than jump too far`() {
        assertEquals(sets(35.0 to 13, 37.5 to 10, 40.0 to 8, 42.5 to 5), LoadCalculator.ascendingSets(LiftedSet(40.0, 8), 4))
        assertEquals(sets(17.5 to 13, 17.5 to 13, 20.0 to 8, 20.0 to 8), LoadCalculator.ascendingSets(LiftedSet(20.0, 8), 4))
        assertEquals(sets(10.0 to 12, 10.0 to 12, 10.0 to 12), LoadCalculator.ascendingSets(LiftedSet(10.0, 12), 3))
    }

    @Test
    fun `any ascending set list rises in weight, falls in reps and never asks for more than planned`() {
        for (weight in listOf(2.0, 5.0, 7.5, 12.0, 20.0, 32.0, 47.5, 80.0, 142.5, 300.0)) for (reps in 1..20) for (count in 1..8) {
            val target = LiftedSet(weight, reps)
            val result = LoadCalculator.ascendingSets(target, count)
            val label = "$target x $count -> $result"
            assertEquals(label, count, result.size)
            assertTrue(label, target in result)
            assertTrue(label, result.all { it.weightKg > 0 && it.reps in 1..maxOf(15, reps) })
            result.zipWithNext { a, b -> assertTrue(label, b.weightKg >= a.weightKg && b.reps <= a.reps) }
            // Logging the list exactly as suggested must not count as having got stronger.
            result.forEach { assertTrue(label, it.weightKg * (1 + it.reps / 30.0) <= weight * (1 + reps / 30.0) + 1e-6) }
        }
    }

    @Test
    fun `body-weight and single sets are left alone`() {
        assertEquals(sets(0.0 to 10, 0.0 to 10), LoadCalculator.ascendingSets(LiftedSet(0.0, 10), 2))
        assertEquals(sets(60.0 to 8), LoadCalculator.ascendingSets(LiftedSet(60.0, 8), 1))
    }

    // ---- going on from another set than suggested ----

    @Test
    fun `sets after a changed one climb from what was lifted`() {
        assertEquals(sets(52.5 to 8, 55.0 to 6, 57.5 to 4), LoadCalculator.ascendingSetsAfter(LiftedSet(50.0, 10), 3))
        assertEquals(sets(65.0 to 11, 70.0 to 8, 75.0 to 6), LoadCalculator.ascendingSetsAfter(LiftedSet(60.0, 15), 3))
        // Too light or already too few reps to go up again.
        assertEquals(sets(22.5 to 5, 22.5 to 5), LoadCalculator.ascendingSetsAfter(LiftedSet(20.0, 10), 2))
        assertEquals(sets(60.0 to 3), LoadCalculator.ascendingSetsAfter(LiftedSet(60.0, 3), 1))
        assertEquals(sets(0.0 to 12, 0.0 to 12), LoadCalculator.ascendingSetsAfter(LiftedSet(0.0, 12), 2))
        assertEquals(sets(), LoadCalculator.ascendingSetsAfter(LiftedSet(50.0, 10), 0))
    }

    // ---- raising the coming weeks ----

    private fun bench() = ExerciseEntity(
        id = 1L, nameVi = "Đẩy ngực", nameEn = "Bench", gifAsset = "", primaryMuscle = "Ngực", secondaryMuscles = emptyList(),
        equipment = "Tạ đòn", instructions = emptyList(), suggestedSetsMin = 3, suggestedSetsMax = 4, suggestedRepsMin = 8,
        suggestedRepsMax = 12, suggestedRestSeconds = 60, muscleGroupCode = MuscleGroup.CHEST.name,
        movementType = MovementType.COMPOUND.name, difficultyCode = ExerciseDifficulty.BEGINNER.name,
    )

    private fun reseed(best: LiftedSet, style: TrainingGoal, phase: PlanPhase, week: Int, doneWeek: Int = 0) =
        MonthlyPlanGenerator.reseededWeight(best, bench(), style, doneWeek, phase, week)

    @Test
    fun `strength weeks go on rising from the new weight and the deload week stays lighter`() {
        val best = LiftedSet(60.0, 8)
        assertEquals(62.5, reseed(best, TrainingGoal.STRENGTH, PlanPhase.BUILD, week = 1), 0.0)
        assertEquals(65.0, reseed(best, TrainingGoal.STRENGTH, PlanPhase.PEAK, week = 2), 0.0)
        assertEquals(48.0, reseed(best, TrainingGoal.STRENGTH, PlanPhase.DELOAD, week = 3), 1e-9)
        // Shown in week 2, the same set is already that week's weight, not the block's start.
        assertEquals(62.5, reseed(best, TrainingGoal.STRENGTH, PlanPhase.PEAK, week = 2, doneWeek = 1), 0.0)
    }

    @Test
    fun `muscle-gain weeks keep the weight shown at that week's reps`() {
        assertEquals(60.0, reseed(LiftedSet(60.0, 9), TrainingGoal.HYPERTROPHY, PlanPhase.PEAK, week = 2, doneWeek = 1), 0.0)
        assertEquals(47.5, reseed(LiftedSet(50.0, 6), TrainingGoal.HYPERTROPHY, PlanPhase.BUILD, week = 1), 0.0)
    }
}
