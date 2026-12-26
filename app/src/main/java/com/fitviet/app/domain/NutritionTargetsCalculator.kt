package com.fitviet.app.domain

import kotlin.math.roundToInt

/** Sex as the Mifflin–St Jeor equation uses it (the only two constants it defines). Stored as its
 * `.name` in `settings.bodySex`. */
enum class BiologicalSex {
    MALE, FEMALE;

    companion object {
        fun fromStored(value: String?): BiologicalSex? = entries.find { it.name == value }
    }
}

/** Everyday activity level with the usual TDEE multipliers. Stored as its `.name` in
 * `settings.activityLevel`. */
enum class ActivityLevel(val multiplier: Double) {
    SEDENTARY(1.2),
    LIGHT(1.375),
    MODERATE(1.55),
    ACTIVE(1.725),
    VERY_ACTIVE(1.9);

    companion object {
        fun fromStored(value: String?): ActivityLevel? = entries.find { it.name == value }
    }
}

/** Everything the daily targets are computed from. [weightKg] is the latest measurement's weight. */
data class BodyProfile(
    val sex: BiologicalSex,
    val birthYear: Int,
    val heightCm: Double,
    val weightKg: Double,
    val activityLevel: ActivityLevel,
    val goal: NutritionGoal,
)

object NutritionTargetsCalculator {
    // Plan-wizard slider pre-fills (used when no body profile exists): mid-range kcal-per-kg
    // heuristics for a moderately active adult (CUT 24-28, MAINTAIN 28-32, BULK 32-36 kcal/kg).
    private const val CUT_KCAL_PER_KG = 26.0
    private const val MAINTAIN_KCAL_PER_KG = 30.0
    private const val BULK_KCAL_PER_KG = 34.0
    private const val WEIGHT_GAIN_KCAL_PER_KG = 37.0

    // The design brief states this outright — not a judgment call.
    private const val PROTEIN_G_PER_KG = 2.0

    // Goal adjustment applied to TDEE: a moderate 20 % deficit to cut, a lean 10 % surplus to bulk.
    private const val CUT_FACTOR = 0.80
    private const val BULK_FACTOR = 1.10

    // W1-F "Tăng cân": a larger, still controlled surplus for people who start out thin — about
    // +300–450 kcal on a typical 2,000–3,000 kcal TDEE, the range usually advised for gaining
    // mostly lean mass at a beginner's rate (roughly 0.25–0.5 kg a week).
    const val WEIGHT_GAIN_FACTOR = 1.15

    // Protein per kg of body weight: higher while cutting (muscle retention) and bulking than for
    // maintenance. Fat is a fixed share of kcal; carbs take what is left.
    private const val CUT_PROTEIN_G_PER_KG = 2.2
    private const val MAINTAIN_PROTEIN_G_PER_KG = 1.6
    private const val BULK_PROTEIN_G_PER_KG = 2.0
    private const val FAT_SHARE_OF_KCAL = 0.25

    /** No target goes below this, whatever the inputs: very low intakes need medical supervision. */
    const val MIN_KCAL = 1200

    // Input sanity ranges for the body profile form (and a guard here).
    const val MIN_AGE = 14
    const val MAX_AGE = 100
    const val MIN_HEIGHT_CM = 120.0
    const val MAX_HEIGHT_CM = 230.0
    const val MIN_WEIGHT_KG = 30.0
    const val MAX_WEIGHT_KG = 300.0

    /** [weightGain] only matters for [NutritionGoal.BULK]: the "Tăng cân" goal's larger surplus. */
    fun defaultKcalTarget(weightKg: Double, goal: NutritionGoal, weightGain: Boolean = false): Int {
        val kcalPerKg = when (goal) {
            NutritionGoal.CUT -> CUT_KCAL_PER_KG
            NutritionGoal.MAINTAIN -> MAINTAIN_KCAL_PER_KG
            NutritionGoal.BULK -> if (weightGain) WEIGHT_GAIN_KCAL_PER_KG else BULK_KCAL_PER_KG
        }
        return (weightKg * kcalPerKg).roundToInt()
    }

    fun defaultProteinTargetG(weightKg: Double): Int = (weightKg * PROTEIN_G_PER_KG).roundToInt()

    /** The multiplier applied to TDEE for [goal]: below 1 is a deficit, above 1 a surplus.
     * [weightGain] only changes [NutritionGoal.BULK]. */
    fun goalFactor(goal: NutritionGoal, weightGain: Boolean = false): Double = when (goal) {
        NutritionGoal.CUT -> CUT_FACTOR
        NutritionGoal.MAINTAIN -> 1.0
        NutritionGoal.BULK -> if (weightGain) WEIGHT_GAIN_FACTOR else BULK_FACTOR
    }

    /** Mifflin–St Jeor resting energy: 10·kg + 6.25·cm − 5·age, +5 for men, −161 for women. */
    fun bmr(sex: BiologicalSex, ageYears: Int, heightCm: Double, weightKg: Double): Double {
        val base = 10.0 * weightKg + 6.25 * heightCm - 5.0 * ageYears
        return when (sex) {
            BiologicalSex.MALE -> base + 5.0
            BiologicalSex.FEMALE -> base - 161.0
        }
    }

    /** Daily kcal and macro targets for [profile] in [currentYear]. Age, height and weight are
     * clamped to sane ranges so a typo can't produce a negative or absurd target. [weightGain]
     * (the onboarding "Tăng cân" goal) swaps the lean-bulk surplus for [WEIGHT_GAIN_FACTOR]; it is
     * ignored unless the goal is [NutritionGoal.BULK]. */
    fun targetsFor(profile: BodyProfile, currentYear: Int, weightGain: Boolean = false): NutritionTargets {
        val age = (currentYear - profile.birthYear).coerceIn(MIN_AGE, MAX_AGE)
        val heightCm = profile.heightCm.coerceIn(MIN_HEIGHT_CM, MAX_HEIGHT_CM)
        val weightKg = profile.weightKg.coerceIn(MIN_WEIGHT_KG, MAX_WEIGHT_KG)
        val tdee = bmr(profile.sex, age, heightCm, weightKg) * profile.activityLevel.multiplier
        val goalFactor = goalFactor(profile.goal, weightGain)
        val kcal = (tdee * goalFactor).roundToInt().coerceAtLeast(MIN_KCAL)
        val proteinPerKg = when (profile.goal) {
            NutritionGoal.CUT -> CUT_PROTEIN_G_PER_KG
            NutritionGoal.MAINTAIN -> MAINTAIN_PROTEIN_G_PER_KG
            NutritionGoal.BULK -> BULK_PROTEIN_G_PER_KG
        }
        val proteinG = (weightKg * proteinPerKg).roundToInt()
        val fatG = (kcal * FAT_SHARE_OF_KCAL / 9.0).roundToInt()
        val carbG = ((kcal - proteinG * 4 - fatG * 9) / 4.0).roundToInt().coerceAtLeast(0)
        return NutritionTargets(kcal = kcal, proteinG = proteinG, carbG = carbG, fatG = fatG)
    }
}
