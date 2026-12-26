package com.fitviet.app.ui.workout.finish

import com.fitviet.app.data.local.entity.WorkoutSessionEntity
import com.fitviet.app.domain.StreakPause
import com.fitviet.app.domain.PauseReason
import com.fitviet.app.domain.WeekStreak
import com.fitviet.app.ui.workout.LoggedSet
import com.fitviet.app.ui.workout.PlannedSet
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinishInsightsTest {
    // A Thursday; Monday of its week is 2026-12-21.
    private val today = LocalDate.of(2026, 12, 24)

    private fun weekState(sessionsThisWeek: Int, goal: Int = 3, earlierWeeks: Int = 0, pauses: List<StreakPause> = emptyList()) =
        WeekStreak.compute(
            sessionDates = List(earlierWeeks * goal) { i -> today.minusWeeks((i / goal + 1).toLong()).minusDays((i % goal).toLong()) } +
                List(sessionsThisWeek) { i -> today.minusDays(i.toLong().coerceAtMost(3)) },
            today = today,
            currentGoal = goal,
            pauses = pauses,
        )

    // ---- week ring ----

    @Test
    fun `the session moves the ring one notch`() {
        val week = FinishWeek.from(weekState(sessionsThisWeek = 2, earlierWeeks = 2), countedThisWeek = true)
        assertEquals(1, week.before)
        assertEquals(2, week.after)
        assertEquals(3, week.target)
        assertFalse(week.justMet)
        assertEquals(1, week.remaining)
    }

    @Test
    fun `the session that reaches the goal is the one that met the week`() {
        val week = FinishWeek.from(weekState(sessionsThisWeek = 3, earlierWeeks = 2), countedThisWeek = true)
        assertTrue(week.justMet)
        assertFalse(week.alreadyMet)
        assertEquals(3, week.streakWeeks)
    }

    @Test
    fun `an extra session after the goal is not celebrated again`() {
        val week = FinishWeek.from(weekState(sessionsThisWeek = 4, earlierWeeks = 2), countedThisWeek = true)
        assertFalse(week.justMet)
        assertTrue(week.alreadyMet)
    }

    @Test
    fun `a backdated session from an earlier week leaves the ring where it is`() {
        val week = FinishWeek.from(weekState(sessionsThisWeek = 3, earlierWeeks = 2), countedThisWeek = false)
        assertEquals(week.after, week.before)
        assertFalse(week.justMet)
    }

    @Test
    fun `a paused week says so`() {
        val pause = StreakPause(today.minusDays(3), today.plusDays(3), PauseReason.SICK)
        val week = FinishWeek.from(weekState(sessionsThisWeek = 1, earlierWeeks = 2, pauses = listOf(pause)), countedThisWeek = true)
        assertTrue(week.paused)
        assertTrue(week.target >= 1)
    }

    @Test
    fun `the first session ever moves the ring from zero`() {
        val week = FinishWeek.from(weekState(sessionsThisWeek = 1), countedThisWeek = true)
        assertEquals(0, week.before)
        assertEquals(1, week.after)
    }

    @Test
    fun `backdated sessions count for this week only from Monday to today`() {
        assertTrue(isInCurrentWeek(LocalDate.of(2026, 12, 21), today))
        assertTrue(isInCurrentWeek(today, today))
        assertFalse(isInCurrentWeek(LocalDate.of(2026, 12, 20), today))
    }

    // ---- variants ----

    private val metWeek = FinishWeek(2, 3, 3, justMet = true, alreadyMet = false, streakWeeks = 4, paused = false, remaining = 0, daysLeft = 4)
    private val openWeek = metWeek.copy(after = 2, before = 1, justMet = false, remaining = 1)

    @Test
    fun `variants pick the biggest moment`() {
        assertEquals(FinishVariant.FIRST_SESSION, finishVariant(isFirstSession = true, week = metWeek, prCount = 2))
        assertEquals(FinishVariant.WEEK_MET, finishVariant(isFirstSession = false, week = metWeek, prCount = 2))
        assertEquals(FinishVariant.PR, finishVariant(isFirstSession = false, week = openWeek, prCount = 1))
        assertEquals(FinishVariant.PLAIN, finishVariant(isFirstSession = false, week = openWeek, prCount = 0))
        assertEquals(FinishVariant.PLAIN, finishVariant(isFirstSession = false, week = null, prCount = 0))
    }

    @Test
    fun `confetti only for a record or the week goal`() {
        assertTrue(finishCelebrates(openWeek, prCount = 1))
        assertTrue(finishCelebrates(metWeek, prCount = 0))
        assertFalse(finishCelebrates(openWeek, prCount = 0))
        assertFalse(finishCelebrates(null, prCount = 0))
    }

    // ---- comparison ----

    private fun logged(id: Long, weight: Double, reps: Int, warmup: Boolean = false) = LoggedSet(id, 0, 0, weight, reps, warmup)

    @Test
    fun `comparison sums volume and reps over exercises done both times`() {
        val current = listOf(
            Triple(1L, "Đẩy ngực", listOf(logged(1, 20.0, 10, warmup = true), logged(1, 62.5, 8), logged(1, 62.5, 8))),
            Triple(2L, "Kéo xô", listOf(logged(2, 50.0, 10), logged(2, 50.0, 10))),
            Triple(3L, "Bài mới", listOf(logged(3, 10.0, 12))),
        )
        val previous = mapOf(
            1L to listOf(PlannedSet(20.0, 10, isWarmup = true), PlannedSet(60.0, 8), PlannedSet(60.0, 7)),
            2L to listOf(PlannedSet(50.0, 10), PlannedSet(50.0, 10)),
        )
        val c = FinishComparison.compute(current, previous)
        assertNotNull(c)
        c!!
        // Đẩy ngực: 1000 - 900 = +100; Kéo xô: 0. Reps: 16 - 15 = +1.
        assertEquals(100.0, c.volumeDeltaKg, 0.001)
        assertEquals(1, c.repsDelta)
        assertEquals(2, c.exercisesCompared)
        assertTrue(c.improved)
        assertEquals("Đẩy ngực", c.rows.first().exerciseName)
        assertEquals(PlannedSet(60.0, 8), c.rows.first().previousBest)
        assertEquals(PlannedSet(62.5, 8), c.rows.first().currentBest)
    }

    @Test
    fun `no shared exercise means no comparison`() {
        assertNull(FinishComparison.compute(listOf(Triple(1L, "A", listOf(logged(1, 10.0, 10)))), emptyMap()))
        assertNull(FinishComparison.compute(listOf(Triple(1L, "A", listOf(logged(1, 10.0, 10, warmup = true)))), mapOf(1L to listOf(PlannedSet(10.0, 10)))))
    }

    @Test
    fun `a lighter session is reported, not hidden`() {
        val c = FinishComparison.compute(listOf(Triple(1L, "A", listOf(logged(1, 40.0, 8)))), mapOf(1L to listOf(PlannedSet(50.0, 8))))!!
        assertEquals(-80.0, c.volumeDeltaKg, 0.001)
        assertFalse(c.improved)
    }

    @Test
    fun `bodyweight work compares reps`() {
        val c = FinishComparison.compute(listOf(Triple(1L, "Hít xà", listOf(logged(1, 0.0, 10), logged(1, 0.0, 9)))), mapOf(1L to listOf(PlannedSet(0.0, 8), PlannedSet(0.0, 8))))!!
        assertEquals(0.0, c.volumeDeltaKg, 0.0)
        assertEquals(3, c.repsDelta)
        assertTrue(c.improved)
    }

    @Test
    fun `at most three rows`() {
        val current = (1L..5L).map { id -> Triple(id, "B$id", listOf(logged(id, 10.0 + id, 10))) }
        val previous = (1L..5L).associateWith { listOf(PlannedSet(10.0, 10)) }
        assertEquals(FinishComparison.MAX_ROWS, FinishComparison.compute(current, previous)!!.rows.size)
    }

    // ---- finding the saved row ----

    private fun session(id: Long, label: String, duration: Int, updatedAt: Long, completed: Boolean = true) =
        WorkoutSessionEntity(id = id, dayLabel = label, startedAt = 0, completedAt = if (completed) 1L else null, durationSeconds = duration, updatedAt = updatedAt)

    @Test
    fun `the finished row is the latest written match`() {
        val rows = listOf(session(1, "Thân trên A", 3_000, 10), session(5, "Thân trên A", 3_000, 99), session(6, "Thân dưới", 3_000, 200), session(7, "Thân trên A", 3_000, 300, completed = false))
        assertEquals(5L, findFinishedSession(rows, "Thân trên A", 3_000)?.id)
        assertNull(findFinishedSession(rows, "Thân trên A", 1))
    }
}
