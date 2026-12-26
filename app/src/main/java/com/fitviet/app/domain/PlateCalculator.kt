package com.fitviet.app.domain

import kotlin.math.floor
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
 * P1-4 plate calculator. Standard gym plates in kg, unlimited count of each; greedy heaviest-first,
 * which is optimal for this denomination set (each plate is a multiple of the 1.25 kg step).
 */
object PlateCalculator {
    val STANDARD_PLATES_KG = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)
    val BAR_OPTIONS_KG = listOf(20.0, 15.0)
    const val DEFAULT_BAR_KG = 20.0

    fun load(targetKg: Double, barKg: Double = DEFAULT_BAR_KG, plates: List<Double> = STANDARD_PLATES_KG): PlateLoad {
        val sorted = plates.filter { it > 0.0 }.sortedDescending()
        // Work in hundredths of a kilo so 1.25 and 2.5 never accumulate floating-point drift.
        var remainingPerSide = toCenti(((targetKg - barKg) / 2.0).coerceAtLeast(0.0))
        val perSide = mutableListOf<Double>()
        for (plate in sorted) {
            val plateCenti = toCenti(plate)
            val count = floor(remainingPerSide.toDouble() / plateCenti).toInt()
            repeat(count) { perSide += plate }
            remainingPerSide -= count * plateCenti
        }
        val achievable = barKg + 2.0 * perSide.sum()
        val target = targetKg.coerceAtLeast(barKg)
        return PlateLoad(
            perSide = perSide,
            barKg = barKg,
            achievableKg = achievable,
            remainderKg = (target - achievable).coerceAtLeast(0.0).roundTo2(),
        )
    }

    /** Exercises loaded on a bar with plates ("Tạ đòn", "Thanh EZ" and their bench/rack variants) —
     * the ones the plate calculator is offered for. Same free-text matching caveat as
     * [EquipmentProfiles]. */
    fun isPlateLoaded(equipment: String): Boolean =
        equipment.startsWith("Tạ đòn") || equipment.startsWith("Thanh EZ")

    private fun toCenti(kg: Double): Long = (kg * 100.0).roundToLong()
    private fun Double.roundTo2(): Double = (this * 100.0).roundToLong() / 100.0
}
