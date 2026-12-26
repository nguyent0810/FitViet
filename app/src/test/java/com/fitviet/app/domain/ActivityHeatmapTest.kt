package com.fitviet.app.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ActivityHeatmapTest {
    private val today = LocalDate.of(2026, 12, 23) // a Wednesday

    private fun session(date: LocalDate, kg: Double = 1000.0) = ProgressSession(date, kg, 3600)

    @Test
    fun `grid is 52 Monday-first weeks ending with the current week`() {
        val map = ActivityHeatmapCalculator.build(emptyList(), today)
        assertEquals(52, map.weeks.size)
        assertTrue(map.weeks.all { it.size == 7 })
        assertTrue(map.weeks.all { it.first().date.dayOfWeek == DayOfWeek.MONDAY })
        assertEquals(LocalDate.of(2026, 12, 21), map.weeks.last().first().date)
        assertEquals(LocalDate.of(2026, 12, 27), map.weeks.last().last().date)
        // Thursday..Sunday of this week are future slots, today is not.
        assertEquals(4, map.weeks.last().count { it.isFuture })
        assertFalse(map.day(today)!!.isFuture)
        assertTrue(map.isEmpty)
        assertNull(map.busiestMonth)
    }

    @Test
    fun `sessions outside the window or in the future are ignored`() {
        val firstMonday = LocalDate.of(2026, 12, 21).minusWeeks(51)
        val map = ActivityHeatmapCalculator.build(
            listOf(session(firstMonday.minusDays(1)), session(firstMonday), session(today.plusDays(1))),
            today,
        )
        assertEquals(1, map.activeDays)
        assertEquals(1, map.sessions)
    }

    @Test
    fun `levels are quartiles of the user's own loaded days`() {
        val volumes = listOf(100.0, 200.0, 300.0, 400.0, 500.0, 600.0, 700.0, 800.0)
        val sessions = volumes.mapIndexed { i, kg -> session(today.minusDays(i.toLong() * 2), kg) }
        val map = ActivityHeatmapCalculator.build(sessions, today)
        val byVolume = sessions.associate { it.volumeKg to map.day(it.date)!!.level }
        assertEquals(1, byVolume[100.0])
        assertEquals(1, byVolume[200.0])
        assertEquals(2, byVolume[300.0])
        assertEquals(2, byVolume[400.0])
        assertEquals(3, byVolume[500.0])
        assertEquals(3, byVolume[600.0])
        assertEquals(4, byVolume[700.0])
        assertEquals(4, byVolume[800.0])
    }

    @Test
    fun `two sessions on one day add up and a rest day is level zero`() {
        val map = ActivityHeatmapCalculator.build(
            listOf(session(today, 500.0), session(today, 700.0), session(today.minusDays(3), 100.0)),
            today,
        )
        val day = map.day(today)!!
        assertEquals(2, day.sessions)
        assertEquals(1200.0, day.volumeKg, 0.0)
        assertEquals(4, day.level)
        assertEquals(0, map.day(today.minusDays(1))!!.level)
    }

    @Test
    fun `a day with only unloaded sessions still shows as level one`() {
        val map = ActivityHeatmapCalculator.build(listOf(session(today, 0.0), session(today.minusDays(2), 900.0)), today)
        assertEquals(1, map.day(today)!!.level)
        assertEquals(4, map.day(today.minusDays(2))!!.level)
    }

    @Test
    fun `level thresholds edge cases`() {
        assertEquals(emptyList<Double>(), ActivityHeatmapCalculator.levelThresholds(emptyList()))
        assertEquals(1, ActivityHeatmapCalculator.levelFor(0.0, listOf(1.0, 2.0, 3.0)))
        // One loaded day: thresholds collapse; that day is the top level, not the bottom.
        val single = ActivityHeatmapCalculator.levelThresholds(listOf(500.0))
        assertEquals(ActivityHeatmapCalculator.LEVELS, ActivityHeatmapCalculator.levelFor(500.0, single))
    }

    @Test
    fun `summary finds the busiest month and the longest run of weeks`() {
        val dates = listOf(
            LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 4), LocalDate.of(2026, 11, 9), // Nov: 3 days
            LocalDate.of(2026, 11, 16), // still Nov: 4 days, weeks 45..47 consecutive
            LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 22), // Dec: 2 days
        )
        val map = ActivityHeatmapCalculator.build(dates.map { session(it) }, today)
        assertEquals(YearMonth.of(2026, 11), map.busiestMonth)
        assertEquals(4, map.busiestMonthDays)
        assertEquals(3, map.longestWeekRun)
        assertEquals(6, map.activeDays)
    }

    @Test
    fun `month labels start at the first week of each month and skip a partial first column`() {
        val map = ActivityHeatmapCalculator.build(emptyList(), today)
        val starts = ActivityHeatmapCalculator.monthStarts(map)
        // First column starts Mon 2025-12-29: a partial December, so the first label is January.
        assertEquals(YearMonth.of(2026, 1), starts.first().second)
        assertEquals(12, starts.size)
        assertTrue(starts.zipWithNext().all { (a, b) -> b.first > a.first })
    }

    @Test
    fun `two years of data builds quickly`() {
        val sessions = (0 until 730).filter { it % 2 == 0 }.map { session(today.minusDays(it.toLong()), 500.0 + it) }
        val start = System.nanoTime()
        repeat(20) { ActivityHeatmapCalculator.build(sessions, today) }
        val perBuildMs = (System.nanoTime() - start) / 20 / 1_000_000.0
        assertTrue("build took $perBuildMs ms", perBuildMs < 50)
    }
}
