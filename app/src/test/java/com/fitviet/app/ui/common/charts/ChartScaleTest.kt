package com.fitviet.app.ui.common.charts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartScaleTest {
    @Test
    fun `nice ticks are 0, middle and a round top at or above the max`() {
        assertEquals(listOf(0.0, 5000.0, 10000.0), ChartScale.niceTicks(8430.0))
        assertEquals(listOf(0.0, 50.0, 100.0), ChartScale.niceTicks(100.0))
        assertEquals(listOf(0.0, 2500.0, 5000.0), ChartScale.niceTicks(4100.0))
        assertEquals(listOf(0.0, 2.0, 4.0), ChartScale.niceTicks(3.0))
        assertEquals(listOf(0.0, 0.5, 1.0), ChartScale.niceTicks(0.7))
        assertEquals(listOf(0.0, 1.0, 2.0), ChartScale.niceTicks(0.0))
        assertEquals(listOf(0.0, 1.0, 2.0), ChartScale.niceTicks(-5.0))
        assertEquals(listOf(0.0, 1.0, 2.0), ChartScale.niceTicks(Double.NaN))
    }

    @Test
    fun `nice top always covers the max for many magnitudes`() {
        var v = 0.013
        while (v < 5e7) {
            val ticks = ChartScale.niceTicks(v)
            assertEquals(3, ticks.size)
            assertTrue("$v → $ticks", ticks.last() >= v)
            assertTrue("$v → $ticks too loose", ticks.last() <= v * 2.6)
            assertEquals(ticks[1] * 2, ticks[2], 1e-9)
            v *= 1.37
        }
    }

    @Test
    fun `compact labels use k and M with the given decimal separator`() {
        assertEquals("0", ChartScale.compactLabel(0.0))
        assertEquals("950", ChartScale.compactLabel(950.0))
        assertEquals("2,5k", ChartScale.compactLabel(2500.0))
        assertEquals("2.5k", ChartScale.compactLabel(2500.0, '.'))
        assertEquals("10k", ChartScale.compactLabel(10000.0))
        assertEquals("1,2M", ChartScale.compactLabel(1_200_000.0))
    }

    @Test
    fun `y position maps value onto the plot height`() {
        assertEquals(100f, ChartScale.yFor(0.0, 10.0, 100f))
        assertEquals(50f, ChartScale.yFor(5.0, 10.0, 100f))
        assertEquals(0f, ChartScale.yFor(12.0, 10.0, 100f))
        assertEquals(100f, ChartScale.yFor(5.0, 0.0, 100f))
    }

    @Test
    fun `peak and percent vs average`() {
        assertEquals(2, ChartScale.peakIndex(listOf(1.0, 3.0, 5.0, 2.0)))
        assertNull(ChartScale.peakIndex(listOf(0.0, 0.0)))
        assertNull(ChartScale.peakIndex(emptyList()))
        assertEquals(20, ChartScale.percentVsAverage(120.0, listOf(100.0, 100.0)))
        assertEquals(-50, ChartScale.percentVsAverage(50.0, listOf(100.0, 0.0)))
        assertNull(ChartScale.percentVsAverage(50.0, listOf(0.0)))
    }
}
