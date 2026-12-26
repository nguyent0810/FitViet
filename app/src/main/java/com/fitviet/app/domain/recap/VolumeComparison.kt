package com.fitviet.app.domain.recap

import kotlin.math.roundToInt

/**
 * Familiar things to weigh lifted volume against ("bằng 4 con voi"). Weights are round, honest
 * approximations; the UI always says "khoảng".
 */
enum class VolumeThing(val kg: Double) {
    /** A Honda Wave-class scooter, ~100 kg. */
    SCOOTER(100.0),

    /** An Asian elephant, ~4 t. */
    ELEPHANT(4_000.0),

    /** A city bus, ~12 t. */
    BUS(12_000.0),

    /** A passenger railway carriage, ~40 t. */
    RAIL_CAR(40_000.0),

    /** A blue whale, ~150 t. */
    BLUE_WHALE(150_000.0),

    /** A Boeing 747 at take-off weight, ~400 t. */
    JUMBO_JET(400_000.0),
}

data class VolumeComparison(val thing: VolumeThing, val count: Int)

object VolumeComparisons {
    /** Below this a comparison would be silly ("0,3 chiếc xe máy"). */
    const val MIN_KG = 200.0

    /** The largest thing that fits at least once, with how many; null under [MIN_KG]. */
    fun of(volumeKg: Double): VolumeComparison? {
        if (volumeKg < MIN_KG) return null
        val thing = VolumeThing.entries.lastOrNull { volumeKg / it.kg >= 1.0 } ?: VolumeThing.SCOOTER
        return VolumeComparison(thing, (volumeKg / thing.kg).roundToInt().coerceAtLeast(1))
    }
}
