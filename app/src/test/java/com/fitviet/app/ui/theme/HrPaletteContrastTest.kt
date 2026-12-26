package com.fitviet.app.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WCAG 2.x contrast for both palettes (W1-E: the full matrix, not a sample).
 *
 * - **Text (1.4.3, 4.5:1):** every text token on every surface text can sit on.
 * - **UI components and graphics (1.4.11, 3:1):** accent marks (progress arcs, bars, checkmarks,
 *   icons) and the macro bars against the surfaces and tracks they are drawn on.
 * - **Exempt on purpose** (decorative, never the only way to read state): `glyphFaint`, `border`,
 *   `borderSoft`, `borderAccentDim`, `borderGradient`, `dangerBorder` and the `barDim` track itself.
 *   A card's outline or a bar's empty track carries no information; the filled part does, and that
 *   is what is checked.
 *
 * The ratio table in PROGRESS.md ("W1-E contrast table") lists the same pairs.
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

    /** Collects every failing pair, so one run reports the whole picture instead of the first miss. */
    private fun failures(paletteName: String, pairs: List<Triple<String, Color, Color>>, minimum: Double): List<String> =
        pairs.mapNotNull { (name, fg, bg) ->
            val ratio = contrast(fg, bg)
            if (ratio >= minimum) null else "$paletteName $name: %.2f:1 < %.1f:1".format(ratio, minimum)
        }

    private fun textTokens(p: HrPalette) = mapOf(
        "textHi" to p.textHi,
        "textMid" to p.textMid,
        "textLow" to p.textLow,
        "textFaint" to p.textFaint,
        "accent" to p.accent,
        "accentHover" to p.accentHover,
        "danger" to p.danger,
    )

    /** Every surface the app puts text on (screens, cards, inputs, selected rows, hero cards, round buttons). */
    private fun textSurfaces(p: HrPalette) = mapOf(
        "bg" to p.bg,
        "bgDeep" to p.bgDeep,
        "surface" to p.surface,
        "surfaceInput" to p.surfaceInput,
        "surfaceAccent" to p.surfaceAccent,
        "gradientCardStart" to p.gradientCardStart,
        "gradientCardEnd" to p.gradientCardEnd,
        "btnCircle" to p.btnCircle,
    )

    private fun textPairs(p: HrPalette): List<Triple<String, Color, Color>> {
        val grid = textTokens(p).flatMap { (fgName, fg) ->
            textSurfaces(p).map { (bgName, bg) -> Triple("$fgName on $bgName", fg, bg) }
        }
        return grid + listOf(
            Triple("onAccent on accentFill", p.onAccent, p.accentFill),
            Triple("danger on dangerSurface", p.danger, p.dangerSurface),
            Triple("textHi on dangerSurface", p.textHi, p.dangerSurface),
            // The snackbar / transient overlay is dark in both themes and uses the dark text tokens.
            Triple("snackbar text on surfaceRaised", HrPalettes.Dark.textHi, p.surfaceRaised),
            Triple("snackbar action on surfaceRaised", HrPalettes.Dark.accent, p.surfaceRaised),
        )
    }

    private fun graphicPairs(p: HrPalette): List<Triple<String, Color, Color>> {
        val markSurfaces = mapOf(
            "bg" to p.bg,
            "surface" to p.surface,
            "surfaceInput" to p.surfaceInput,
            "surfaceAccent" to p.surfaceAccent,
            "btnCircle" to p.btnCircle,
            // Tracks: progress arcs and bars are drawn over these.
            "barDim" to p.barDim,
            "border" to p.border,
        )
        val marks = mapOf("accent" to p.accent, "macroCarb" to p.macroCarb, "macroFat" to p.macroFat, "danger" to p.danger)
        return marks.flatMap { (fgName, fg) -> markSurfaces.map { (bgName, bg) -> Triple("$fgName vs $bgName", fg, bg) } } +
            Triple("onAccent icon vs accentFill", p.onAccent, p.accentFill)
    }

    private fun check(paletteName: String, p: HrPalette) {
        val problems = failures(paletteName, textPairs(p), AA_TEXT) + failures(paletteName, graphicPairs(p), AA_NON_TEXT)
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun darkPaletteMeetsWcagAa() = check("Dark", HrPalettes.Dark)

    @Test
    fun lightPaletteMeetsWcagAa() = check("Light", HrPalettes.Light)

    @Test
    fun exerciseDrawingsKeepStrongInk() {
        for ((name, p) in mapOf("Dark" to HrPalettes.Dark, "Light" to HrPalettes.Light)) {
            val ratio = contrast(p.illustrationInk, p.illustrationPaper)
            assertTrue("$name illustration ink on paper %.2f:1".format(ratio), ratio >= 7.0)
        }
    }

    @Test
    fun textFaintStaysBelowTextLow() {
        // The hierarchy must survive the contrast fixes: faint is still quieter than low.
        for (p in listOf(HrPalettes.Dark, HrPalettes.Light)) {
            assertTrue(contrast(p.textFaint, p.bg) < contrast(p.textLow, p.bg))
        }
    }

    @Test
    fun lightPaletteUsesBrandLimeOnlyAsAFill() {
        // Lime text on a light page would be unreadable; the light palette must not use it as content.
        assertTrue(contrast(HrPalettes.Light.accentFill, HrPalettes.Light.bg) < AA_NON_TEXT)
        assertTrue(HrPalettes.Light.accent != HrPalettes.Light.accentFill)
        // In the dark palette the fill and the content accent are the same brand lime.
        assertTrue(HrPalettes.Dark.accent == HrPalettes.Dark.accentFill)
    }

    private companion object {
        const val AA_TEXT = 4.5
        const val AA_NON_TEXT = 3.0
    }
}
