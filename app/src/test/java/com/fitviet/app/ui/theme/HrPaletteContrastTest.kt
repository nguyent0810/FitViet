package com.fitviet.app.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WCAG 2.x contrast checks for the key colour pairs of both palettes: 4.5:1 for body text, 3:1 for
 * large text (≥18sp, or ≥14sp bold) and meaningful non-text marks.
 */
class HrPaletteContrastTest {

    private fun channel(c: Float): Double {
        val v = c.toDouble()
        return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(color: Color): Double =
        0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)

    private fun contrast(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    private fun assertContrast(name: String, fg: Color, bg: Color, minimum: Double) {
        val ratio = contrast(fg, bg)
        assertTrue("$name: contrast %.2f:1 is below %.1f:1".format(ratio, minimum), ratio >= minimum)
    }

    private fun checkBodyText(paletteName: String, p: HrPalette) {
        val backgrounds = mapOf("bg" to p.bg, "surface" to p.surface, "surfaceInput" to p.surfaceInput)
        val texts = mapOf(
            "textHi" to p.textHi,
            "textMid" to p.textMid,
            "textLow" to p.textLow,
            "textFaint" to p.textFaint,
            "accent" to p.accent,
            "danger" to p.danger,
        )
        for ((bgName, bg) in backgrounds) {
            for ((fgName, fg) in texts) {
                assertContrast("$paletteName $fgName on $bgName", fg, bg, AA_BODY)
            }
        }
        // Main text on the accent-tinted surfaces (selected rows, hero card).
        for ((bgName, bg) in mapOf("surfaceAccent" to p.surfaceAccent, "gradientCardStart" to p.gradientCardStart, "gradientCardEnd" to p.gradientCardEnd)) {
            assertContrast("$paletteName textHi on $bgName", p.textHi, bg, AA_BODY)
            assertContrast("$paletteName textLow on $bgName", p.textLow, bg, AA_BODY)
            assertContrast("$paletteName accent on $bgName", p.accent, bg, AA_LARGE)
        }
        // Content on filled accent surfaces (primary buttons, selected chips).
        assertContrast("$paletteName onAccent on accentFill", p.onAccent, p.accentFill, AA_BODY)
        // Danger text on its own tinted surface (Reset app button).
        assertContrast("$paletteName danger on dangerSurface", p.danger, p.dangerSurface, AA_BODY)
        // Exercise drawings: re-inked lines against their paper.
        assertContrast("$paletteName illustration ink on paper", p.illustrationInk, p.illustrationPaper, 7.0)
    }

    @Test
    fun darkPaletteMeetsWcagAa() = checkBodyText("Dark", HrPalettes.Dark)

    @Test
    fun lightPaletteMeetsWcagAa() = checkBodyText("Light", HrPalettes.Light)

    @Test
    fun accentMarksAreVisibleAsNonText() {
        for ((name, p) in mapOf("Dark" to HrPalettes.Dark, "Light" to HrPalettes.Light)) {
            // Progress bars / dots drawn in accent over the dim bar track and page.
            assertContrast("$name accent vs bg", p.accent, p.bg, AA_LARGE)
            assertContrast("$name accent vs barDim", p.accent, p.barDim, AA_LARGE)
        }
    }

    @Test
    fun lightPaletteUsesBrandLimeOnlyAsAFill() {
        // Lime text on a light page would be unreadable; the light palette must not use it as content.
        assertTrue(contrast(HrPalettes.Light.accentFill, HrPalettes.Light.bg) < AA_LARGE)
        assertTrue(HrPalettes.Light.accent != HrPalettes.Light.accentFill)
        // In the dark palette the fill and the content accent are the same brand lime.
        assertTrue(HrPalettes.Dark.accent == HrPalettes.Dark.accentFill)
    }

    @Test
    fun snackbarErrorSurfaceIsReadableInBothThemes() {
        for (p in listOf(HrPalettes.Dark, HrPalettes.Light)) {
            assertContrast("snackbar text on surfaceRaised (light=${p.isLight})", HrPalettes.Dark.textHi, p.surfaceRaised, AA_BODY)
            assertContrast("snackbar action on surfaceRaised (light=${p.isLight})", HrPalettes.Dark.accent, p.surfaceRaised, AA_BODY)
        }
    }

    private companion object {
        const val AA_BODY = 4.5
        const val AA_LARGE = 3.0
    }
}
