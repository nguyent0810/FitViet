package com.fitviet.app.domain

import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressStatsCalculatorTest {
    // Thursday.
    private val today = LocalDate.of(2026, 12, 24)
    private val monday = LocalDate.of(2026, 12, 21)

    private fun session(date: LocalDate, kg: Double = 1000.0, seconds: Int = 3600) = ProgressSession(date, kg, seconds)

    @Test
    fun `range start dates are whole Monday weeks ending this week`() {
        assertEquals(monday.minusWeeks(3), ProgressRange.FOUR_WEEKS.startDate(today))
        assertEquals(monday.minusWeeks(11), ProgressRange.TWELVE_WEEKS.startDate(today))
        assertNull(ProgressRange.ALL.startDate(today))
    }

    @Test
    fun `range sinceMillis bounds the set query and is 0 for all`() {
        val millis = ProgressRange.FOUR_WEEKS.sinceMillis(today, ZoneOffset.UTC)
        assertEquals(monday.minusWeeks(3).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(), millis)
        assertEquals(0L, ProgressRange.ALL.sinceMillis(today, ZoneOffset.UTC))
    }

    @Test
    fun `week summary counts only this Monday-to-Sunday week`() {
        val sessions = listOf(
            session(monday, 500.0, 1800),
            session(today, 700.0, 2400),
            session(monday.minusDays(1), 9999.0, 9999), // last Sunday
        )
        val summary = ProgressStatsCalculator.weekSummary(sessions, today, goalPerWeek = 4)
        assertEquals(2, summary.sessions)
        assertEquals(4, summary.goal)
        assertEquals(1200.0, summary.volumeKg, 0.001)
        assertEquals(70, summary.minutes)
        assertEquals(0.5f, summary.goalFraction, 0.001f)
    }

    @Test
    fun `goal is at least one and fraction caps at one`() {
        val summary = ProgressStatsCalculator.weekSummary(listOf(session(today), session(today)), today, goalPerWeek = 0)
        assertEquals(1, summary.goal)
        assertEquals(1f, summary.goalFraction, 0.0f)
    }

    @Test
    fun `week streak counts consecutive trained weeks and tolerates an empty current week`() {
        val dates = setOf(monday.minusWeeks(1), monday.minusWeeks(2).plusDays(3), monday.minusWeeks(4))
        // This week empty -> start from last week: weeks -1 and -2 trained, -3 missing.
        assertEquals(2, ProgressStatsCalculator.weekStreak(dates, today))
        assertEquals(3, ProgressStatsCalculator.weekStreak(dates + today, today))
        assertEquals(0, ProgressStatsCalculator.weekStreak(setOf(monday.minusWeeks(3)), today))
    }

    @Test
    fun `volume trend gives exactly 4 and 12 weekly buckets oldest first`() {
        val sessions = listOf(session(today, 100.0), session(today, 50.0), session(monday.minusWeeks(3), 30.0), session(monday.minusWeeks(4), 999.0))
        val four = ProgressStatsCalculator.volumeTrend(sessions, today, ProgressRange.FOUR_WEEKS)
        assertEquals(4, four.size)
        assertEquals(monday.minusWeeks(3), four.first().start)
        assertEquals(30.0, four.first().volumeKg, 0.001)
        assertEquals(150.0, four.last().volumeKg, 0.001)
        assertEquals(2, four.last().sessions)
        assertTrue(four.all { it.size == TrendBucketSize.WEEK })
        assertEquals(12, ProgressStatsCalculator.volumeTrend(sessions, today, ProgressRange.TWELVE_WEEKS).size)
    }

    @Test
    fun `all-time trend starts at the first session and keeps at least 4 weeks`() {
        val short = ProgressStatsCalculator.volumeTrend(listOf(session(today)), today, ProgressRange.ALL)
        assertEquals(4, short.size)
        val tenWeeks = ProgressStatsCalculator.volumeTrend(listOf(session(monday.minusWeeks(9)), session(today)), today, ProgressRange.ALL)
        assertEquals(10, tenWeeks.size)
        assertEquals(monday.minusWeeks(9), tenWeeks.first().start)
        assertEquals(4, ProgressStatsCalculator.volumeTrend(emptyList(), today, ProgressRange.ALL).size)
    }

    @Test
    fun `long all-time history switches to monthly buckets`() {
        val first = LocalDate.of(2025, 11, 15)
        val trend = ProgressStatsCalculator.volumeTrend(listOf(session(first, 10.0), session(today, 20.0)), today, ProgressRange.ALL)
        assertTrue(trend.all { it.size == TrendBucketSize.MONTH })
        assertEquals(LocalDate.of(2025, 11, 1), trend.first().start)
        assertEquals(LocalDate.of(2026, 12, 1), trend.last().start)
        assertEquals(14, trend.size)
        assertEquals(30.0, trend.sumOf { it.volumeKg }, 0.001)
    }

    @Test
    fun `estimated 1RM uses Epley with capped reps and ignores empty sets`() {
        assertEquals(100.0 * (1 + 5 / 30.0), ProgressStatsCalculator.estimatedOneRepMax(100.0, 5), 0.0001)
        assertEquals(
            ProgressStatsCalculator.estimatedOneRepMax(50.0, LoadCalculator.MAX_ESTIMATE_REPS),
            ProgressStatsCalculator.estimatedOneRepMax(50.0, 20),
            0.0001,
        )
        assertEquals(0.0, ProgressStatsCalculator.estimatedOneRepMax(0.0, 10), 0.0)
        assertEquals(0.0, ProgressStatsCalculator.estimatedOneRepMax(60.0, 0), 0.0)
    }

    @Test
    fun `record trends keep best order and use each day's best estimate`() {
        val bests = listOf(PersonalBestInput(1, "Squat", 120.0), PersonalBestInput(2, "Curl", 20.0))
        val d1 = monday.minusWeeks(1)
        val sets = listOf(
            ProgressSet(1, d1, 100.0, 5),
            ProgressSet(1, d1, 90.0, 8), // weaker estimate same day
            ProgressSet(1, today, 105.0, 5),
            ProgressSet(3, today, 50.0, 5), // not a listed best
        )
        val trends = ProgressStatsCalculator.personalRecordTrends(bests, sets)
        assertEquals(listOf(1L, 2L), trends.map { it.exerciseId })
        val squat = trends[0]
        assertEquals(2, squat.points.size)
        assertEquals(d1, squat.points.first().date)
        assertEquals(100.0 * (1 + 5 / 30.0), squat.points.first().e1rmKg, 0.0001)
        assertEquals(105.0 * (1 + 5 / 30.0), squat.bestE1rmKg!!, 0.0001)
        assertEquals(5.0 * (1 + 5 / 30.0), squat.e1rmChangeKg!!, 0.0001)
        val curl = trends[1]
        assertNull(curl.bestE1rmKg)
        assertNull(curl.e1rmChangeKg)
    }

    @Test
    fun `muscle heat is relative to the most trained group by set count`() {
        val workload = listOf(
            MuscleGroupWorkload(MuscleGroup.CHEST, 5000.0, 10),
            MuscleGroupWorkload(MuscleGroup.BICEPS, 300.0, 5),
            MuscleGroupWorkload(MuscleGroup.LEGS, 0.0, 0),
        )
        val heat = ProgressStatsCalculator.muscleHeat(workload)
        assertEquals(1f, heat[MuscleGroup.CHEST]!!, 0f)
        assertEquals(0.5f, heat[MuscleGroup.BICEPS]!!, 0f)
        assertEquals(0f, heat[MuscleGroup.LEGS]!!, 0f)
        assertTrue(ProgressStatsCalculator.muscleHeat(listOf(MuscleGroupWorkload(MuscleGroup.ABS, 0.0, 0))).values.all { it == 0f })
    }

    @Test
    fun `least trained only names a clearly neglected major group`() {
        fun w(vararg pairs: Pair<MuscleGroup, Int>) = MuscleGroup.entries.map { g -> MuscleGroupWorkload(g, 0.0, pairs.toMap()[g] ?: 0) }
        assertNull(ProgressStatsCalculator.leastTrained(w()))
        // Cardio at 0 doesn't count; the major groups are all trained evenly.
        val even = w(*ProgressStatsCalculator.MAJOR_GROUPS.map { it to 6 }.toTypedArray())
        assertNull(ProgressStatsCalculator.leastTrained(even))
        val lopsided = w(*ProgressStatsCalculator.MAJOR_GROUPS.map { it to if (it == MuscleGroup.LEGS) 1 else 9 }.toTypedArray())
        assertEquals(MuscleGroup.LEGS, ProgressStatsCalculator.leastTrained(lopsided))
    }

    @Test
    fun `visible groups are the majors plus any trained extra group`() {
        val workload = MuscleGroup.entries.map { MuscleGroupWorkload(it, 0.0, if (it == MuscleGroup.CARDIO) 2 else 0) }
        val visible = ProgressStatsCalculator.visibleGroups(workload).map { it.muscleGroup }
        assertEquals(ProgressStatsCalculator.MAJOR_GROUPS.size + 1, visible.size)
        assertTrue(MuscleGroup.CARDIO in visible)
        assertTrue(MuscleGroup.STRETCHING !in visible)
    }
}
