package com.fitviet.app.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Covers [WeekDayCellCalculator.compute]: the "Tuần này" circles for the calendar week (W1-C). */
class WeekDayCellCalculatorTest {

    private val today = LocalDate.of(2024, 1, 10) // a Wednesday
    private val monday = LocalDate.of(2024, 1, 8)

    private fun cellOn(cells: List<WeekDayCell>, date: LocalDate) = cells.first { it.date == date }

    @Test
    fun `always returns Monday to Sunday of today's week`() {
        val cells = WeekDayCellCalculator.compute(today, trainedDates = emptySet())

        assertEquals(7, cells.size)
        assertEquals(monday, cells.first().date)
        assertEquals(monday.plusDays(6), cells.last().date)
    }

    @Test
    fun `today with a session is TODAY_DONE, without one TODAY_PENDING`() {
        assertEquals(WeekDayCellState.TODAY_DONE, cellOn(WeekDayCellCalculator.compute(today, setOf(today)), today).state)
        assertEquals(WeekDayCellState.TODAY_PENDING, cellOn(WeekDayCellCalculator.compute(today, emptySet()), today).state)
    }

    @Test
    fun `a past trained day is DONE and a past untrained day is EMPTY`() {
        val cells = WeekDayCellCalculator.compute(today, trainedDates = setOf(monday))

        assertEquals(WeekDayCellState.DONE, cellOn(cells, monday).state)
        assertEquals(WeekDayCellState.EMPTY, cellOn(cells, monday.plusDays(1)).state)
    }

    @Test
    fun `days after today are UPCOMING`() {
        val cells = WeekDayCellCalculator.compute(today, trainedDates = emptySet())

        assertTrue(cells.filter { it.date.isAfter(today) }.all { it.state == WeekDayCellState.UPCOMING })
    }

    @Test
    fun `paused days without a session are PAUSED, trained paused days stay DONE`() {
        val pause = StreakPause(monday, today, PauseReason.SICK)
        val cells = WeekDayCellCalculator.compute(today, trainedDates = setOf(monday), pauses = listOf(pause))

        assertEquals(WeekDayCellState.DONE, cellOn(cells, monday).state)
        assertEquals(WeekDayCellState.PAUSED, cellOn(cells, monday.plusDays(1)).state)
        assertEquals(WeekDayCellState.PAUSED, cellOn(cells, today).state)
        assertEquals(WeekDayCellState.UPCOMING, cellOn(cells, today.plusDays(1)).state)
    }

    @Test
    fun `trained dates outside the week do not affect any cell`() {
        val cells = WeekDayCellCalculator.compute(today, trainedDates = setOf(monday.minusDays(1)))

        assertTrue(cells.none { it.state == WeekDayCellState.DONE })
    }
}
