package com.fitviet.app.domain

import com.fitviet.app.data.local.entity.MealEntity
import kotlin.math.roundToInt

/** A day's kcal/macro targets. Personalised ones come from [NutritionTargetsCalculator.targetsFor]
 * and are stored in Settings; [DEFAULT] (the 1g spec's 2200/140/250/70) is only the fallback while
 * the user has not filled in a body profile. */
data class NutritionTargets(
    val kcal: Int,
    val proteinG: Int,
    val carbG: Int,
    val fatG: Int,
) {
    companion object {
        val DEFAULT = NutritionTargets(kcal = 2200, proteinG = 140, carbG = 250, fatG = 70)
    }
}

data class NutritionTotals(
    val kcal: Int = 0,
    val proteinG: Int = 0,
    val carbG: Int = 0,
    val fatG: Int = 0,
) {
    fun kcalPercent(targets: NutritionTargets): Int = percentOf(kcal, targets.kcal)
    fun proteinPercent(targets: NutritionTargets): Int = percentOf(proteinG, targets.proteinG)
    fun carbPercent(targets: NutritionTargets): Int = percentOf(carbG, targets.carbG)
    fun fatPercent(targets: NutritionTargets): Int = percentOf(fatG, targets.fatG)
}

// Rounds rather than truncates, matching the prototype's `Math.round(...)`. A zero target (a carb
// target can floor at 0 on a very low-kcal profile) reads as "goal met" rather than dividing by 0.
private fun percentOf(value: Int, goal: Int): Int =
    if (goal <= 0) 100 else (value * 100.0 / goal).roundToInt().coerceIn(0, 100)

/** Pure sum of a day's logged meals — the 1g kcal ring + macro bars. */
object NutritionCalculator {
    fun compute(meals: List<MealEntity>): NutritionTotals = NutritionTotals(
        kcal = meals.sumOf { it.kcal },
        proteinG = meals.sumOf { it.proteinG },
        carbG = meals.sumOf { it.carbG },
        fatG = meals.sumOf { it.fatG },
    )
}
