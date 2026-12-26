package com.fitviet.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlateCalculatorTest {
    @Test
    fun `100 kg on a 20 kg bar is 25 plus 15 per side`() {
        val load = PlateCalculator.load(100.0, barKg = 20.0)
        assertEquals(listOf(25.0, 15.0), load.perSide)
        assertEquals(100.0, load.achievableKg, 0.0)
        assertTrue(load.isExact)
    }

    @Test
    fun `small increments use the 2_5 and 1_25 plates`() {
        val load = PlateCalculator.load(62.5, barKg = 20.0)
        // (62.5 - 20) / 2 = 21.25 per side
        assertEquals(listOf(20.0, 1.25), load.perSide)
        assertEquals(62.5, load.achievableKg, 0.0)
    }

    @Test
    fun `a 15 kg bar changes the plates`() {
        val load = PlateCalculator.load(60.0, barKg = 15.0)
        assertEquals(listOf(20.0, 2.5), load.perSide)
        assertEquals(60.0, load.achievableKg, 0.0)
    }

    @Test
    fun `the empty bar needs no plates and anything lighter is clamped to the bar`() {
        assertTrue(PlateCalculator.load(20.0, 20.0).perSide.isEmpty())
        val light = PlateCalculator.load(10.0, 20.0)
        assertTrue(light.perSide.isEmpty())
        assertEquals(20.0, light.achievableKg, 0.0)
        assertTrue(light.isExact)
    }

    @Test
    fun `a weight that cannot be built reports the closest lighter load`() {
        val load = PlateCalculator.load(21.0, 20.0)
        assertFalse(load.isExact)
        assertEquals(20.0, load.achievableKg, 0.0)
        assertEquals(1.0, load.remainderKg, 0.001)
    }

    @Test
    fun `heavy loads repeat the biggest plate`() {
        val load = PlateCalculator.load(220.0, 20.0)
        assertEquals(listOf(25.0, 25.0, 25.0, 25.0), load.perSide)
    }

    @Test
    fun `only barbell equipment gets the plate calculator`() {
        assertTrue(PlateCalculator.isPlateLoaded("Tạ đòn"))
        assertTrue(PlateCalculator.isPlateLoaded("Tạ đòn + ghế"))
        assertTrue(PlateCalculator.isPlateLoaded("Thanh EZ"))
        assertFalse(PlateCalculator.isPlateLoaded("Tạ đơn"))
        assertFalse(PlateCalculator.isPlateLoaded("Thanh đòn cố định"))
    }
}
