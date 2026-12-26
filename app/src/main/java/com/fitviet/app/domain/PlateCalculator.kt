package com.fitviet.app.domain

import kotlin.math.roundToLong

/** What to load on each side of the bar for a target weight. */
data class PlateLoad(
    /** Plates for ONE side, heaviest first. */
    val perSide: List<Double>,
    val barKg: Double,
    /** The weight these plates actually make (bar + 2 × plates). Equal to the target unless the
     * target can't be built with the available plates, in which case it's the closest lighter load. */
    val achievableKg: Double,
    /** Target minus [achievableKg]; 0 when the target is exact. */
    val remainderKg: Double,
) {
    val isExact: Boolean get() = remainderKg < 0.001
}

/**
 * P1-4 plate calculator, W2-G any bar and any plate set. Plates come in unlimited pairs. The loader
 * finds the heaviest load that does not go over the target and, among loads of that weight, the
 * one with the fewest plates, heaviest first. With a home gym's odd set (no 5 kg plates, or only
 * 15s and 10s) a heaviest-first greedy can miss loads that exist — 2 × 10 beats 15 alone for 20 kg
 * a side — so this is an exact search over reachable totals, not a greedy one.
 */
object PlateCalculator {
    val STANDARD_PLATES_KG = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)

    /** Every plate the "bánh có sẵn" picker offers (standard ones plus 0.5 kg change plates). */
    val SELECTABLE_PLATES_KG = STANDARD_PLATES_KG + 0.5

    /** Built-in bars: Olympic 20 kg, women's/technique 15 kg, an EZ or short bar 10 kg. A Smith
     * machine or any other bar is added by the user as a custom weight. */
    val BAR_OPTIONS_KG = listOf(20.0, 15.0, 10.0)
    const val DEFAULT_BAR_KG = 20.0
    const val MIN_BAR_KG = 0.0
    const val MAX_BAR_KG = 50.0

    fun load(targetKg: Double, barKg: Double = DEFAULT_BAR_KG, plates: List<Double> = STANDARD_PLATES_KG): PlateLoad {
        // Work in hundredths of a kilo so 1.25 and 2.5 never accumulate floating-point drift.
        val sorted = plates.filter { it > 0.0 }.map(::toCenti).distinct().sortedDescending()
        val targetPerSide = toCenti(((targetKg - barKg) / 2.0).coerceAtLeast(0.0))
        val perSideCenti = bestPerSide(targetPerSide, sorted)
        val perSide = perSideCenti.map { it / 100.0 }
        val achievable = barKg + 2.0 * perSide.sum()
        val target = targetKg.coerceAtLeast(barKg)
        return PlateLoad(
            perSide = perSide,
            barKg = barKg,
            achievableKg = achievable.roundTo2(),
            remainderKg = (target - achievable).coerceAtLeast(0.0).roundTo2(),
        )
    }

    /** Plates for one side (centi-kg, heaviest first): the largest total ≤ [target], fewest plates. */
    private fun bestPerSide(target: Long, plates: List<Long>): List<Long> {
        if (target <= 0L || plates.isEmpty()) return emptyList()
        val unit = plates.fold(0L) { acc, plate -> gcd(acc, plate) }
        val size = (target / unit).toInt()
        val steps = plates.map { (it / unit).toInt() }
        // fewest[s] = fewest plates making exactly s units, or MAX when s can't be made.
        val fewest = IntArray(size + 1) { Int.MAX_VALUE }
        fewest[0] = 0
        for (sum in 1..size) {
            for (step in steps) {
                if (step <= sum && fewest[sum - step] != Int.MAX_VALUE && fewest[sum - step] + 1 < fewest[sum]) {
                    fewest[sum] = fewest[sum - step] + 1
                }
            }
        }
        var sum = (size downTo 0).first { fewest[it] != Int.MAX_VALUE }
        val result = mutableListOf<Long>()
        while (sum > 0) {
            // Heaviest plate that still leads to a fewest-plates load.
            val index = steps.indices.first { i -> steps[i] <= sum && fewest[sum - steps[i]] == fewest[sum] - 1 }
            result += plates[index]
            sum -= steps[index]
        }
        return result.sortedDescending()
    }

    private tailrec fun gcd(a: Long, b: Long): Long = if (b == 0L) a else gcd(b, a % b)

    /** Exercises loaded on a bar with plates ("Tạ đòn", "Thanh EZ" and their bench/rack variants) —
     * the ones the plate calculator is offered for. Same free-text matching caveat as
     * [EquipmentProfiles]. */
    fun isPlateLoaded(equipment: String): Boolean =
        equipment.startsWith("Tạ đòn") || equipment.startsWith("Thanh EZ")

    private fun toCenti(kg: Double): Long = (kg * 100.0).roundToLong()
    private fun Double.roundTo2(): Double = (this * 100.0).roundToLong() / 100.0
}
