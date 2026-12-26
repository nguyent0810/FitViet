package com.fitviet.app.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnitType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HrTypeTest {
    private val tokens: Map<String, TextStyle> = mapOf(
        "displayXL" to HrType.displayXL, "displayL" to HrType.displayL, "displayM" to HrType.displayM,
        "displayS" to HrType.displayS, "headlineL" to HrType.headlineL, "headlineM" to HrType.headlineM,
        "titleL" to HrType.titleL, "titleM" to HrType.titleM, "titleS" to HrType.titleS,
        "button" to HrType.button, "labelL" to HrType.labelL, "labelM" to HrType.labelM,
        "labelS" to HrType.labelS, "labelXS" to HrType.labelXS, "bodyL" to HrType.bodyL,
        "bodyM" to HrType.bodyM, "bodyS" to HrType.bodyS, "bodyXS" to HrType.bodyXS,
        "caption" to HrType.caption, "overline" to HrType.overline,
        "numericXL" to HrType.numericXL, "numericL" to HrType.numericL,
        "numericM" to HrType.numericM, "numericS" to HrType.numericS,
    )

    @Test
    fun everyTokenIsSpSoItFollowsTheSystemFontSize() {
        for ((name, style) in tokens) {
            assertEquals("$name fontSize", TextUnitType.Sp, style.fontSize.type)
            assertEquals("$name lineHeight", TextUnitType.Sp, style.lineHeight.type)
        }
    }

    @Test
    fun nothingIsSmallerThanTheMinimumTextSize() {
        for ((name, style) in tokens) {
            assertTrue("$name is ${style.fontSize}", style.fontSize.value >= HrType.MinTextSize.value)
        }
    }

    @Test
    fun lineHeightLeavesRoomForStackedVietnameseDiacritics() {
        for ((name, style) in tokens) {
            assertTrue("$name line height ${style.lineHeight} vs size ${style.fontSize}", style.lineHeight.value >= style.fontSize.value * 1.07f)
        }
    }

    @Test
    fun minimumTextSizeIsTwelveSp() {
        assertEquals(12f, HrType.MinTextSize.value)
        assertEquals(TextUnitType.Sp, HrType.MinTextSize.type)
    }

    @Test
    fun materialFallbackTypographyRespectsTheMinimumToo() {
        // Unstyled Material widgets read FitVietTypography; labelSmall used to be 9sp.
        val t = FitVietTypography
        val styles = mapOf(
            "displayLarge" to t.displayLarge, "displayMedium" to t.displayMedium, "displaySmall" to t.displaySmall,
            "headlineLarge" to t.headlineLarge, "headlineMedium" to t.headlineMedium, "headlineSmall" to t.headlineSmall,
            "titleLarge" to t.titleLarge, "titleMedium" to t.titleMedium, "titleSmall" to t.titleSmall,
            "bodyLarge" to t.bodyLarge, "bodyMedium" to t.bodyMedium, "bodySmall" to t.bodySmall,
            "labelLarge" to t.labelLarge, "labelMedium" to t.labelMedium, "labelSmall" to t.labelSmall,
        )
        for ((name, style) in styles) {
            assertTrue("$name is ${style.fontSize}", style.fontSize.value >= HrType.MinTextSize.value)
        }
    }

    @Test
    fun numericTokensUseTabularFigures() {
        listOf(HrType.numericXL, HrType.numericL, HrType.numericM, HrType.numericS).forEach {
            assertEquals("tnum", it.fontFeatureSettings)
        }
    }
}
