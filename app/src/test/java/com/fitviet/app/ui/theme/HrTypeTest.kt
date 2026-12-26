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
    fun numericTokensUseTabularFigures() {
        listOf(HrType.numericXL, HrType.numericL, HrType.numericM, HrType.numericS).forEach {
            assertEquals("tnum", it.fontFeatureSettings)
        }
    }
}
