package com.fitviet.app.domain

import kotlin.math.roundToInt

/** One suggested warm-up set. */
data class WarmupSet(val weightKg: Double, val reps: Int)

/**
 * P1-4 warm-up ramp for a heavy compound lift: 40 % × 8, 60 % × 5, 80 % × 3 of the first working
 * weight, rounded to the nearest 2.5 kg and never lighter than the empty bar. Steps that collapse
 * onto the same weight (light working weights) are merged, and nothing at or above the working
 * weight is suggested.
 */
object WarmupCalculator {
    private val RAMP = listOf(0.4 to 8, 0.6 to 5, 0.8 to 3)
    private const val STEP_KG = 2.5

    /** A working weight below this isn't worth ramping up to. */
    const val MIN_WORKING_KG_FOR_SUGGESTION = 30.0

    fun ramp(workingWeightKg: Double, barKg: Double = PlateCalculator.DEFAULT_BAR_KG): List<WarmupSet> {
        if (workingWeightKg <= barKg) return emptyList()
        val sets = mutableListOf<WarmupSet>()
        for ((fraction, reps) in RAMP) {
            val weight = roundToStep(workingWeightKg * fraction).coerceAtLeast(barKg)
            if (weight >= workingWeightKg) continue
            if (sets.lastOrNull()?.weightKg == weight) continue
            sets += WarmupSet(weight, reps)
        }
        return sets
    }

    /** Whether to offer the warm-up shortcut for an exercise: a compound lift with external load
     * and a working weight heavy enough that ramping up matters. */
    fun shouldSuggest(movementType: String, equipment: String, workingWeightKg: Double): Boolean =
        movementType == MovementType.COMPOUND.name &&
            EquipmentProfiles.usesExternalLoad(equipment) &&
            workingWeightKg >= MIN_WORKING_KG_FOR_SUGGESTION

    private fun roundToStep(kg: Double): Double = (kg / STEP_KG).roundToInt() * STEP_KG
}
