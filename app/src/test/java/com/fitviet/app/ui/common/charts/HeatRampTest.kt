package com.fitviet.app.ui.common.charts

import androidx.compose.ui.graphics.Color
import com.fitviet.app.ui.theme.HrPalette
import com.fitviet.app.ui.theme.HrPalettes
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W2-H acceptance: the heat levels must still read when the screen is turned to grayscale, so each
 * step has to differ from the previous one in luminance, not just in hue, and the strongest step
 * must stand out from the card as a meaningful graphic (WCAG 1.4.11, 3:1).
 */
class HeatRampTest {
    private fun channel(c: Float): Double {
        val v = c.toDouble()
        return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(color: Color): Double = 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)

    private fun contrast(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    private fun check(name: String, palette: HrPalette) {
        val ramp = HeatRamp.colors(palette)
        assertEquals(5, ramp.size)
        val lum = ramp.map(::luminance)
        val steps = lum.zipWithNext()
        // Dark: brighter with each level; light: darker with each level.
        if (palette.isLight) {
            assertTrue("$name ramp must darken: $lum", steps.all { (a, b) -> b < a })
        } else {
            assertTrue("$name ramp must brighten: $lum", steps.all { (a, b) -> b > a })
        }
        // Neighbouring levels are distinguishable in grayscale: ≥ 1.2:1 between steps.
        ramp.zipWithNext().forEach { (a, b) ->
            assertTrue("$name neighbouring steps too close: ${contrast(a, b)}", contrast(a, b) >= 1.2)
        }
        assertTrue("$name top level vs surface ${contrast(ramp[4], palette.surface)}", contrast(ramp[4], palette.surface) >= 3.0)
    }

    @Test
    fun darkRampReadsInGrayscale() = check("dark", HrPalettes.Dark)

    @Test
    fun lightRampReadsInGrayscale() = check("light", HrPalettes.Light)

    @Test
    fun levelIsClamped() {
        assertEquals(HeatRamp.colors(HrPalettes.Dark)[0], HeatRamp.color(HrPalettes.Dark, -3))
        assertEquals(HeatRamp.colors(HrPalettes.Dark)[4], HeatRamp.color(HrPalettes.Dark, 9))
    }
}
