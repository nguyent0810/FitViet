package com.fitviet.app.domain

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

/** One set as lifted or as prescribed. */
data class LiftedSet(val weightKg: Double, val reps: Int)

/**
 * Relates weight and reps through the Epley estimate, `1RM = weight * (1 + reps / 30)`, so that a
 * heavy set of few reps is never suggested again for many reps.
 *
 * It is an estimate (it can be off by 10% or more, and most for high reps) and knows nothing about
 * fatigue from earlier sets, so every result is a starting point the user can change.
 */
object LoadCalculator {
    const val EPLEY_DIVISOR = 30.0

    /** Reps above this say more about endurance than strength, so they don't raise the estimate. */
    const val MAX_ESTIMATE_REPS = 12

    /** The weight stepper's own step. */
    const val STEP_KG = 2.5

    private const val MAX_ASCENDING_REPS = 15
    private const val ROUNDING_SLACK = 1e-6

    private fun oneRepMax(weightKg: Double, reps: Int): Double = weightKg * (1 + reps / EPLEY_DIVISOR)

    /** How many reps of [weightKg] the strength shown by [shown] allows, rounded down. */
    private fun repsAt(shown: LiftedSet, weightKg: Double): Int =
        floor(EPLEY_DIVISOR * (oneRepMax(shown.weightKg, shown.reps) / weightKg - 1) + ROUNDING_SLACK).toInt()

    /** The weight to use for [reps] reps, given the [best] set so far. It lands a whole number of
     * [STEP_KG] steps from the weight really lifted, so it stays on plates or dumbbells the user has. */
    fun weightFor(best: LiftedSet, reps: Int): Double {
        val estimate = oneRepMax(best.weightKg, min(best.reps, MAX_ESTIMATE_REPS)) / (1 + reps / EPLEY_DIVISOR)
        val stepped = best.weightKg + round((estimate - best.weightKg) / STEP_KG) * STEP_KG
        val floorKg = if (best.reps >= reps) best.weightKg else 0.0
        return max(stepped, floorKg)
    }

    /**
     * Spreads [sets] sets of [target] into sets that get heavier while the reps come down. The
     * planned set itself is the second to last; the last one goes one step above it.
     */
    fun ascendingSets(target: LiftedSet, sets: Int): List<LiftedSet> =
        if (sets < 2) List(sets) { target } else climb(target, steps = -(sets - 2)..1, fewestReps = (target.reps - 3).coerceIn(1, 4))

    /** The [remaining] sets to suggest after the user did [done] in an ascending exercise and it
     * wasn't what was suggested: they go on from what was really lifted. */
    fun ascendingSetsAfter(done: LiftedSet, remaining: Int): List<LiftedSet> =
        climb(done, steps = 1..remaining, fewestReps = done.reps.coerceIn(1, 4))

    /**
     * The sets [steps] weight steps away from [anchor], each with the reps its weight allows. Steps
     * are 5 kg where the reps allow it, otherwise [STEP_KG]. A set that would need more than
     * [MAX_ASCENDING_REPS] reps, or leave fewer than [fewestReps], takes the nearest weight that
     * doesn't, so light weights, where one step is a big jump, may repeat a set.
     */
    private fun climb(anchor: LiftedSet, steps: IntRange, fewestReps: Int): List<LiftedSet> {
        if (anchor.weightKg <= 0.0 || anchor.reps < 1) return steps.map { anchor }

        val mostReps = max(MAX_ASCENDING_REPS, anchor.reps)
        fun weightAt(step: Int, stepKg: Double) = anchor.weightKg + step * stepKg
        fun fits(weightKg: Double) = weightKg > 0.0 && repsAt(anchor, weightKg) in fewestReps..mostReps

        val stepKg = if (steps.all { fits(weightAt(it, 2 * STEP_KG)) }) 2 * STEP_KG else STEP_KG
        return steps.map { wanted ->
            var step = wanted
            while (step != 0 && !fits(weightAt(step, stepKg))) step += if (step < 0) 1 else -1
            val weightKg = weightAt(step, stepKg)
            LiftedSet(weightKg, repsAt(anchor, weightKg))
        }
    }
}
