package com.fitviet.app.ui.diary

import org.junit.Assert.assertEquals
import org.junit.Test

class CompareSplitTest {
    @Test
    fun stepsMoveByATenth() {
        assertEquals(0.6f, CompareSplit.step(0.5f, 1), 1e-6f)
        assertEquals(0.4f, CompareSplit.step(0.5f, -1), 1e-6f)
    }

    @Test
    fun aDraggedValueSnapsToTheNearestTenthFirst() {
        assertEquals(0.6f, CompareSplit.step(0.47f, 1), 1e-6f)
        assertEquals(0.4f, CompareSplit.step(0.47f, -1), 1e-6f)
    }

    @Test
    fun neverLeavesZeroToOne() {
        assertEquals(1f, CompareSplit.step(1f, 1), 1e-6f)
        assertEquals(0f, CompareSplit.step(0f, -1), 1e-6f)
        assertEquals(1f, CompareSplit.step(1.7f, 0), 1e-6f)
    }

    @Test
    fun percentOfTheOlderPhoto() {
        assertEquals(50, CompareSplit.beforePercent(0.5f))
        assertEquals(100, CompareSplit.beforePercent(1.2f))
    }
}
