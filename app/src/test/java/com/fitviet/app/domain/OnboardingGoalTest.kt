package com.fitviet.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingGoalTest {

    @Test
    fun `each card maps to a stored nutrition goal, a training goal and a surplus`() {
        assertEquals(NutritionGoal.BULK, OnboardingGoal.BUILD_MUSCLE.nutritionGoal)
        assertEquals(TrainingGoal.HYPERTROPHY, OnboardingGoal.BUILD_MUSCLE.trainingGoal)
        assertFalse(OnboardingGoal.BUILD_MUSCLE.weightGain)

        assertEquals(NutritionGoal.BULK, OnboardingGoal.GAIN_WEIGHT.nutritionGoal)
        assertEquals(TrainingGoal.HYPERTROPHY, OnboardingGoal.GAIN_WEIGHT.trainingGoal)
        assertTrue(OnboardingGoal.GAIN_WEIGHT.weightGain)

        assertEquals(NutritionGoal.CUT, OnboardingGoal.LOSE_FAT.nutritionGoal)
        assertEquals(TrainingGoal.GENERAL_FITNESS, OnboardingGoal.LOSE_FAT.trainingGoal)
        assertFalse(OnboardingGoal.LOSE_FAT.weightGain)

        assertEquals(NutritionGoal.MAINTAIN, OnboardingGoal.STAY_HEALTHY.nutritionGoal)
        assertEquals(TrainingGoal.GENERAL_FITNESS, OnboardingGoal.STAY_HEALTHY.trainingGoal)
        assertFalse(OnboardingGoal.STAY_HEALTHY.weightGain)
    }

    @Test
    fun `calorie adjustment is +15 to gain weight, +10 to build muscle, -20 to lose fat, 0 to stay healthy`() {
        assertEquals(15, OnboardingGoal.GAIN_WEIGHT.calorieAdjustmentPercent)
        assertEquals(10, OnboardingGoal.BUILD_MUSCLE.calorieAdjustmentPercent)
        assertEquals(-20, OnboardingGoal.LOSE_FAT.calorieAdjustmentPercent)
        assertEquals(0, OnboardingGoal.STAY_HEALTHY.calorieAdjustmentPercent)
    }

    @Test
    fun `gain weight eats more than build muscle for the same body`() {
        val body = BodyProfile(BiologicalSex.FEMALE, 2003, 155.0, 42.0, ActivityLevel.LIGHT, NutritionGoal.BULK)
        val build = NutritionTargetsCalculator.targetsFor(body, 2026, OnboardingGoal.BUILD_MUSCLE.weightGain)
        val gain = NutritionTargetsCalculator.targetsFor(body, 2026, OnboardingGoal.GAIN_WEIGHT.weightGain)
        assertTrue("${gain.kcal} > ${build.kcal}", gain.kcal > build.kcal)
    }

    @Test
    fun `training goal agrees with the shared first-plan mapping Quick Generate uses`() {
        OnboardingGoal.entries.forEach { goal ->
            assertEquals(goal.name, goal.nutritionGoal.toInitialTrainingGoal(), goal.trainingGoal)
        }
    }

    @Test
    fun `stored goal and weight-gain flag read back to the same card`() {
        OnboardingGoal.entries.forEach { goal ->
            assertEquals(goal, OnboardingGoal.from(goal.nutritionGoal, goal.weightGain))
        }
        // The flag only counts with BULK: a stale flag after switching to cut is ignored.
        assertEquals(OnboardingGoal.LOSE_FAT, OnboardingGoal.from(NutritionGoal.CUT, weightGain = true))
        assertEquals(OnboardingGoal.STAY_HEALTHY, OnboardingGoal.from(NutritionGoal.MAINTAIN, weightGain = true))
    }

    @Test
    fun `rationale counts how often each muscle is trained under the auto-picked split`() {
        fun freq(days: Int) = PlanRationale.of(OnboardingGoal.BUILD_MUSCLE, null, days).let { Triple(it.split, it.timesPerMuscleMin, it.timesPerMuscleMax) }
        assertEquals(Triple(SplitTemplate.FULL_BODY, 2, 2), freq(2))
        assertEquals(Triple(SplitTemplate.FULL_BODY, 3, 3), freq(3))
        assertEquals(Triple(SplitTemplate.UPPER_LOWER, 2, 2), freq(4))
        assertEquals(Triple(SplitTemplate.PPL, 1, 2), freq(5))
        assertEquals(Triple(SplitTemplate.PPL, 2, 2), freq(6))
    }

    @Test
    fun `rationale carries the goal and equipment it explains`() {
        val r = PlanRationale.of(OnboardingGoal.GAIN_WEIGHT, EquipmentProfiles.BAR_PARK, 3)
        assertEquals(OnboardingGoal.GAIN_WEIGHT, r.goal)
        assertEquals(EquipmentProfiles.BAR_PARK, r.equipmentProfile)
        assertEquals(3, r.daysPerWeek)
    }
}
