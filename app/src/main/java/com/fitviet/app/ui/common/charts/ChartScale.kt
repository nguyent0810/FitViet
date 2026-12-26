package com.fitviet.app.ui.common.charts

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.fitviet.app.ui.theme.HrPalette
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/**
 * Pure maths behind the shared charts (W2-H), kept free of Compose state so it is unit-tested.
 */
object ChartScale {

    /**
     * Three value-axis ticks: 0, the middle and a "nice" top that is ≥ [maxValue]
     * (1, 2, 2.5, 5 × 10ⁿ steps), e.g. 8 430 → [0, 5 000, 10 000]. A non-positive max gives [0, 1, 2]
     * so an empty chart still has a sane scale.
     */
    fun niceTicks(maxValue: Double): List<Double> {
        if (maxValue.isNaN() || maxValue <= 0.0) return listOf(0.0, 1.0, 2.0)
        val rawStep = maxValue / 2
        val magnitude = 10.0.pow(floor(log10(rawStep)))
        val normalized = rawStep / magnitude
        val niceNormalized = NICE_STEPS.first { it >= normalized - 1e-9 }
        val step = niceNormalized * magnitude
        return listOf(0.0, step, step * 2)
    }

    private val NICE_STEPS = listOf(1.0, 2.0, 2.5, 5.0, 10.0)

    /**
     * Compact axis label: 950 → "950", 2 500 → "2,5k", 10 000 → "10k", 1 200 000 → "1,2M". Uses a
     * comma decimal separator in Vietnamese and a dot in English ([decimalSeparator], from resources).
     */
    fun compactLabel(value: Double, decimalSeparator: Char = ','): String {
        val abs = kotlin.math.abs(value)
        val (scaled, suffix) = when {
            abs >= 1_000_000 -> value / 1_000_000 to "M"
            abs >= 1_000 -> value / 1_000 to "k"
            else -> value to ""
        }
        val rounded = Math.round(scaled * 10) / 10.0
        val text = if (rounded == floor(rounded)) rounded.toLong().toString() else rounded.toString()
        return text.replace('.', decimalSeparator) + suffix
    }

    /** Value → y in a box of [height] whose top is [top] (screen y grows downwards). */
    fun yFor(value: Double, top: Double, height: Float): Float {
        if (top <= 0.0) return height
        return height - (height * (value / top).coerceIn(0.0, 1.0)).toFloat()
    }

    /** Largest bucket index, for the "peak" label; null when every value is ≤ 0. */
    fun peakIndex(values: List<Double>): Int? {
        val best = values.indices.maxByOrNull { values[it] } ?: return null
        return best.takeIf { values[it] > 0 }
    }

    /** Percent change of [last] over the mean of [others], or null without a baseline. */
    fun percentVsAverage(last: Double, others: List<Double>): Int? {
        val base = others.filter { it > 0 }.takeIf { it.isNotEmpty() }?.average() ?: return null
        return Math.round((last - base) / base * 100).toInt()
    }
}

/**
 * The 5-step ramp shared by the heat calendar and the muscle map: index 0 is "nothing", 1..4 get
 * stronger. Derived from the palette so it follows the theme: on dark the steps get brighter toward
 * the brand lime, on light they get darker toward the olive accent. Either way the luminance is
 * monotonic, so the levels still read in grayscale (checked by `HeatRampTest`).
 */
object HeatRamp {
    /** Interpolation positions from the empty track to the accent for levels 1..4. */
    val STOPS = floatArrayOf(0.3f, 0.52f, 0.76f, 1f)

    fun colors(palette: HrPalette): List<Color> {
        val empty = palette.barDim
        // Light theme: the accent is a deep olive (content colour) so the top step contrasts with white.
        val full = palette.accent
        return listOf(empty) + STOPS.map { lerp(empty, full, it) }
    }

    /** Level → colour with [level] clamped to 0..4. */
    fun color(palette: HrPalette, level: Int): Color = colors(palette)[level.coerceIn(0, 4)]
}
