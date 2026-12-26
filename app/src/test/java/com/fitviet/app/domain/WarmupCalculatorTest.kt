package com.fitviet.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WarmupCalculatorTest {
    @Test
    fun `100 kg ramps 40, 60 and 80 percent`() {
        assertEquals(
            listOf(WarmupSet(40.0, 8), WarmupSet(60.0, 5), WarmupSet(80.0, 3)),
            WarmupCalculator.ramp(100.0),
        )
    }

    @Test
    fun `steps round to 2_5 kg`() {
        // 62.5 -> 25, 37.5, 50
        assertEquals(listOf(25.0, 37.5, 50.0), WarmupCalculator.ramp(62.5).map { it.weightKg })
        // 85 -> 34 -> 35, 51 -> 50, 68 -> 67.5
        assertEquals(listOf(35.0, 50.0, 67.5), WarmupCalculator.ramp(85.0).map { it.weightKg })
    }

    @Test
    fun `light working weights never go below the bar and merge duplicate steps`() {
        // 40 kg: 16 -> bar 20, 24 -> 25, 32 -> 32.5
        assertEquals(listOf(20.0, 25.0, 32.5), WarmupCalculator.ramp(40.0).map { it.weightKg })
        // 30 kg: 12 -> 20, 18 -> 20 (merged), 24 -> 25
        assertEquals(listOf(WarmupSet(20.0, 8), WarmupSet(25.0, 3)), WarmupCalculator.ramp(30.0))
    }

    @Test
    fun `nothing at or below the bar weight`() {
        assertTrue(WarmupCalculator.ramp(20.0).isEmpty())
        assertTrue(WarmupCalculator.ramp(15.0, barKg = 15.0).isEmpty())
    }

    @Test
    fun `a 15 kg bar is the floor when chosen`() {
        assertEquals(15.0, WarmupCalculator.ramp(35.0, barKg = 15.0).first().weightKg, 0.0)
    }

    @Test
    fun `suggested only for heavy loaded compound lifts`() {
        assertTrue(WarmupCalculator.shouldSuggest(MovementType.COMPOUND.name, "Tạ đòn", 60.0))
        assertFalse(WarmupCalculator.shouldSuggest(MovementType.ISOLATION.name, "Tạ đòn", 60.0))
        assertFalse(WarmupCalculator.shouldSuggest(MovementType.COMPOUND.name, "Tạ đòn", 25.0))
        assertFalse(WarmupCalculator.shouldSuggest(MovementType.COMPOUND.name, "Không thiết bị", 60.0))
    }
}
