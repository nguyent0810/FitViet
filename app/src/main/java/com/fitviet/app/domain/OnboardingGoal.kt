package com.fitviet.app.domain

import kotlin.math.roundToInt

/**
 * W1-F — the four goal cards on onboarding's first step, mapped down to what the rest of the app
 * stores: a [NutritionGoal] (settings.selectedGoal), a [TrainingGoal] for the first plan, and the
 * size of the calorie surplus. Kept as a UI-level choice so the stored enums don't change: "Tăng
 * cân" is [NutritionGoal.BULK] with the larger [NutritionTargetsCalculator.WEIGHT_GAIN_FACTOR]
 * surplus, remembered outside Room as a weight-gain flag (see
 * [com.fitviet.app.data.preferences.GoalPreferences]).
 */
enum class OnboardingGoal(
    val nutritionGoal: NutritionGoal,
    val trainingGoal: TrainingGoal,
    /** True only for [GAIN_WEIGHT]: eat the larger surplus. */
    val weightGain: Boolean = false,
) {
    BUILD_MUSCLE(NutritionGoal.BULK, TrainingGoal.HYPERTROPHY),
    GAIN_WEIGHT(NutritionGoal.BULK, TrainingGoal.HYPERTROPHY, weightGain = true),
    LOSE_FAT(NutritionGoal.CUT, TrainingGoal.GENERAL_FITNESS),
    STAY_HEALTHY(NutritionGoal.MAINTAIN, TrainingGoal.GENERAL_FITNESS),
    ;

    /** Daily calories relative to maintenance, in percent: +15 to gain weight, +10 to build muscle,
     * −20 to lose fat, 0 to stay healthy. */
    val calorieAdjustmentPercent: Int
        get() = ((NutritionTargetsCalculator.goalFactor(nutritionGoal, weightGain) - 1.0) * 100).roundToInt()

    companion object {
        /** Reads a stored goal back. The weight-gain flag only counts together with BULK. */
        fun from(nutritionGoal: NutritionGoal, weightGain: Boolean): OnboardingGoal = when (nutritionGoal) {
            NutritionGoal.BULK -> if (weightGain) GAIN_WEIGHT else BUILD_MUSCLE
            NutritionGoal.CUT -> LOSE_FAT
            NutritionGoal.MAINTAIN -> STAY_HEALTHY
        }
    }
}

/**
 * W1-F — the facts behind the summary step's "why this plan fits you" sentence: how many times a
 * week each muscle group gets trained under the split the app picks for [daysPerWeek], plus the
 * goal and equipment the sentence talks about. Pure, so the numbers are unit-tested and the screen
 * only turns them into words.
 */
data class PlanRationale(
    val goal: OnboardingGoal,
    val equipmentProfile: String?,
    val split: SplitTemplate,
    val daysPerWeek: Int,
    val timesPerMuscleMin: Int,
    val timesPerMuscleMax: Int,
) {
    companion object {
        fun of(goal: OnboardingGoal, equipmentProfile: String?, daysPerWeek: Int): PlanRationale {
            val split = defaultSplitTemplateFor(daysPerWeek)
            // Sessions in one full rotation of the split that each train a given major muscle once.
            val rotation = when (split) {
                SplitTemplate.FULL_BODY -> 1
                SplitTemplate.UPPER_LOWER, SplitTemplate.PHUL -> 2
                SplitTemplate.PPL -> 3
                SplitTemplate.BRO_SPLIT -> 5
                SplitTemplate.CUSTOM -> daysPerWeek.coerceAtLeast(1)
            }
            val min = (daysPerWeek / rotation).coerceAtLeast(1)
            val max = ((daysPerWeek + rotation - 1) / rotation).coerceAtLeast(1)
            return PlanRationale(goal, equipmentProfile, split, daysPerWeek, min, max)
        }
    }
}
