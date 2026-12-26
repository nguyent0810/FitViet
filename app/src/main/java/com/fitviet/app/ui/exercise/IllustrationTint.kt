package com.fitviet.app.ui.exercise

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import com.fitviet.app.ui.theme.HrColors

/**
 * The exercise drawings are black line art on white paper. Shown as-is in the dark theme they are a
 * glaring white box, so they are re-inked to match the theme instead: a colour matrix maps each
 * pixel's luminance L (0 = black line, 1 = white paper) onto a straight line between [ink] and
 * [paper]:
 *
 *     out = ink + (paper - ink) · L,   L = 0.2126 R + 0.7152 G + 0.0722 B
 *
 * so black becomes [ink], white becomes [paper] and the anti-aliased greys in between stay smooth.
 * It is a [ColorFilter] applied while drawing: no bitmap is copied or re-encoded, and the decoded
 * bitmaps in the photo cache stay shared between themes.
 *
 * Returns the 4×5 matrix in Android's row-major order (inputs and offsets in 0..255).
 */
fun illustrationColorMatrix(ink: Color, paper: Color): FloatArray {
    val inkRgb = floatArrayOf(ink.red, ink.green, ink.blue)
    val paperRgb = floatArrayOf(paper.red, paper.green, paper.blue)
    val m = FloatArray(20)
    for (channel in 0..2) {
        val span = paperRgb[channel] - inkRgb[channel]
        val row = channel * 5
        m[row] = span * LUMA_R
        m[row + 1] = span * LUMA_G
        m[row + 2] = span * LUMA_B
        m[row + 3] = 0f
        m[row + 4] = inkRgb[channel] * 255f
    }
    // Alpha passes through unchanged.
    m[18] = 1f
    return m
}

/** What [illustrationColorMatrix] maps one opaque grey level (0..255) to, per RGB channel (0..255).
 * Mirrors the GPU filter so the mapping can be unit-tested. */
fun applyIllustrationMatrix(matrix: FloatArray, grey: Int): FloatArray =
    FloatArray(3) { c ->
        val row = c * 5
        (matrix[row] * grey + matrix[row + 1] * grey + matrix[row + 2] * grey + matrix[row + 4]).coerceIn(0f, 255f)
    }

/** The filter for the active theme: light lines on a dark card in the dark theme, dark lines on a
 * white card in the light theme. Re-created only when the palette changes. */
@Composable
fun rememberIllustrationColorFilter(): ColorFilter {
    val ink = HrColors.IllustrationInk
    val paper = HrColors.IllustrationPaper
    return remember(ink, paper) { ColorFilter.colorMatrix(ColorMatrix(illustrationColorMatrix(ink, paper))) }
}

private const val LUMA_R = 0.2126f
private const val LUMA_G = 0.7152f
private const val LUMA_B = 0.0722f
