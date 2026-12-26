package com.fitviet.app.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseProgressSummaryTest {
    private val d1 = LocalDate.of(2026, 12, 1)
    private val d2 = d1.plusDays(3)
    private val d3 = d1.plusDays(7)

    @Test
    fun `points are oldest first and best is the highest estimate`() {
        val summary = ExerciseProgressSummary.from(
            listOf(
                ExerciseHistoryEntry(d3, 60.0, 5),
                ExerciseHistoryEntry(d1, 50.0, 10),
                ExerciseHistoryEntry(d2, 62.5, 3),
            ),
        )
        assertEquals(listOf(d1, d2, d3), summary.points.map { it.date })
        // 50x10 = 66.7, 62.5x3 = 68.75, 60x5 = 70.0
        assertEquals(d3, summary.best?.date)
        assertEquals(70.0, summary.best!!.estimatedOneRepMaxKg, 0.001)
        assertEquals(62.5, summary.heaviestKg, 0.001)
        assertEquals(70.0 - 50.0 * (1 + 10 / 30.0), summary.change, 0.001)
        assertEquals(listOf(d3, d2, d1), summary.recent.map { it.date })
        assertTrue(summary.hasLoad)
    }

    @Test
    fun `reps above twelve do not inflate the estimate`() {
        assertEquals(
            ExerciseProgressSummary.estimatedOneRepMax(40.0, 12),
            ExerciseProgressSummary.estimatedOneRepMax(40.0, 20),
            0.0001,
        )
        assertEquals(0.0, ExerciseProgressSummary.estimatedOneRepMax(0.0, 10), 0.0)
    }

    @Test
    fun `bodyweight history charts reps`() {
        val summary = ExerciseProgressSummary.from(listOf(ExerciseHistoryEntry(d1, 0.0, 12), ExerciseHistoryEntry(d2, 0.0, 15)))
        assertFalse(summary.hasLoad)
        assertEquals(15, summary.best?.reps)
        assertEquals(3.0, summary.change, 0.0)
    }

    @Test
    fun `empty and recent cap`() {
        val empty = ExerciseProgressSummary.from(emptyList())
        assertNull(empty.best)
        assertEquals(0.0, empty.change, 0.0)
        val many = ExerciseProgressSummary.from((0L until 8L).map { ExerciseHistoryEntry(d1.plusDays(it), 20.0 + it, 8) })
        assertEquals(ExerciseProgressSummary.RECENT_COUNT, many.recent.size)
        assertEquals(d1.plusDays(7), many.recent.first().date)
    }
}
