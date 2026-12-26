package com.fitviet.app.domain

import kotlin.math.roundToLong

/**
 * W2-G — the "tăng tiến kép" (double progression) hint: once every working set of the last session
 * reached the top of the rep range, the next session should add weight.
 *
 * Only NORMAL and FAILURE sets are looked at: a warm-up says nothing about the working weight and a
 * drop set is lighter on purpose. Bodyweight work (0 kg) gets no weight hint.
 */
object DoubleProgression {
    const val DEFAULT_INCREMENT_KG = 2.5

    /** A suggestion to load [suggestedKg] (last session's top weight [fromKg] + one step). */
    data class Suggestion(val fromKg: Double, val suggestedKg: Double, val repsMax: Int)

    /**
     * [previous] are last session's sets of this exercise as (weight, reps, type); [repsMax] the top
     * of today's planned range. Returns null when there is no history, no range, a set fell short
     * of [repsMax], or the work was bodyweight.
     */
    fun suggest(
        previous: List<Triple<Double, Int, SetType>>,
        repsMax: Int?,
        incrementKg: Double = DEFAULT_INCREMENT_KG,
    ): Suggestion? {
        if (repsMax == null || repsMax <= 0) return null
        val working = previous.filter { it.third.countsTowardRecords }
        if (working.isEmpty()) return null
        if (working.any { it.second < repsMax }) return null
        val top = working.maxOf { it.first }
        if (top <= 0.0) return null
        return Suggestion(fromKg = top, suggestedKg = roundToHalf(top + incrementKg), repsMax = repsMax)
    }

    private fun roundToHalf(kg: Double): Double = (kg * 2.0).roundToLong() / 2.0
}
