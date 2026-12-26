package com.fitviet.app.ui.exercise

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class IllustrationColorMatrixTest {
    private val ink = Color(0xFFE4EAD6)
    private val paper = Color(0xFF161B0E)
    private val matrix = illustrationColorMatrix(ink, paper)

    private fun rgb255(c: Color) = floatArrayOf(c.red * 255f, c.green * 255f, c.blue * 255f)

    @Test
    fun blackLinesBecomeInk() {
        assertArrayEquals(rgb255(ink), applyIllustrationMatrix(matrix, 0), 0.6f)
    }

    @Test
    fun whitePaperBecomesThePaperColour() {
        assertArrayEquals(rgb255(paper), applyIllustrationMatrix(matrix, 255), 0.6f)
    }

    @Test
    fun midGreyLandsHalfwayAndAlphaIsUntouched() {
        val mid = applyIllustrationMatrix(matrix, 128)
        val expected = FloatArray(3) { c -> rgb255(ink)[c] + (rgb255(paper)[c] - rgb255(ink)[c]) * 128f / 255f }
        assertArrayEquals(expected, mid, 0.6f)
        // Alpha row: passes the source alpha through, no offset.
        assertEquals(1f, matrix[18], 0f)
        assertEquals(0f, matrix[15] + matrix[16] + matrix[17] + matrix[19], 0f)
    }

    @Test
    fun lightThemeKeepsDarkLinesOnWhite() {
        val light = illustrationColorMatrix(Color(0xFF1B2110), Color.White)
        assertArrayEquals(floatArrayOf(255f, 255f, 255f), applyIllustrationMatrix(light, 255), 0.6f)
        assertArrayEquals(rgb255(Color(0xFF1B2110)), applyIllustrationMatrix(light, 0), 0.6f)
    }
}
