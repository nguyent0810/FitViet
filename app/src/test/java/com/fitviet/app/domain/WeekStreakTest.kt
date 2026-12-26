package com.fitviet.app.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeekStreakTest {

    // 2026-01-05 is a Monday; 2025-12-29 (Monday) starts the ISO week that crosses the new year.
    private val monday = LocalDate.of(2026, 1, 5)

    /** [count] sessions in the week starting [weekMonday], one a day from Monday (or from [fromDay]). */
    private fun week(weekMonday: LocalDate, count: Int, fromDay: Long = 0): List<LocalDate> =
        (0 until count).map { weekMonday.plusDays(fromDay + it % (7 - fromDay)) }

    /** [weeks] consecutive met weeks (goal [goal]) ending the week before [thisMonday]. */
    private fun metWeeksBefore(thisMonday: LocalDate, weeks: Int, goal: Int = 3): List<LocalDate> =
        (weeks downTo 1).flatMap { week(thisMonday.minusWeeks(it.toLong()), goal) }

    private fun compute(
        sessions: List<LocalDate>,
        today: LocalDate,
        goal: Int = 3,
        goals: List<GoalChange> = emptyList(),
        pauses: List<StreakPause> = emptyList(),
    ) = WeekStreak.compute(sessions, today, currentGoal = goal, goals = goals, pauses = pauses)

    // ---- New user ----

    @Test
    fun `no sessions gives an empty pending week with the full goal`() {
        val state = compute(emptyList(), monday.plusDays(2), goal = 4)
        assertEquals(0, state.weeks)
        assertFalse(state.hasHistory)
        assertEquals(WeekOutcome.PENDING, state.thisWeek.outcome)
        assertEquals(4, state.thisWeek.required)
        assertEquals(4, state.thisWeek.goal)
    }

    @Test
    fun `sessions after today are ignored`() {
        val state = compute(listOf(monday.plusDays(3)), monday)
        assertFalse(state.hasHistory)
    }

    // ---- Counting ----

    @Test
    fun `current week reaching the goal counts at once`() {
        val state = compute(week(monday, 3), monday.plusDays(2))
        assertEquals(1, state.weeks)
        assertEquals(WeekOutcome.MET, state.thisWeek.outcome)
    }

    @Test
    fun `an unfinished current week never breaks the streak`() {
        val state = compute(metWeeksBefore(monday, 2), monday)
        assertEquals(2, state.weeks)
        assertEquals(WeekOutcome.PENDING, state.thisWeek.outcome)
        assertEquals(3, state.thisWeek.remaining)
    }

    @Test
    fun `two sessions on one day count twice`() {
        val state = compute(listOf(monday, monday, monday.plusDays(1)), monday.plusDays(1))
        assertEquals(1, state.weeks)
    }

    @Test
    fun `a finished week below goal resets the streak`() {
        val sessions = metWeeksBefore(monday.minusWeeks(1), 3) + week(monday.minusWeeks(1), 2)
        val state = compute(sessions, monday)
        assertEquals(0, state.weeks)
        assertEquals(WeekOutcome.MISSED, state.recentWeeks[state.recentWeeks.size - 2].outcome)
    }

    @Test
    fun `best streak survives a reset`() {
        val sessions = metWeeksBefore(monday.minusWeeks(2), 3) + week(monday.minusWeeks(1), 3)
        val state = compute(sessions, monday)
        assertEquals(1, state.weeks)
        assertEquals(3, state.best)
    }

    @Test
    fun `the streak runs across the new year`() {
        val newYearWeek = LocalDate.of(2025, 12, 29)
        // Mon 29 Dec, Wed 31 Dec and Fri 2 Jan form one ISO week.
        val sessions = week(newYearWeek.minusWeeks(1), 3) +
            listOf(newYearWeek, newYearWeek.plusDays(2), newYearWeek.plusDays(4))
        val state = compute(sessions, LocalDate.of(2026, 1, 5))
        assertEquals(2, state.weeks)
        assertEquals(3, state.recentWeeks.single { it.monday == newYearWeek }.sessions)
    }

    // ---- First, partial week ----

    @Test
    fun `a first week started on Friday asks for a share of the goal`() {
        val friday = monday.plusDays(4)
        val state = compute(listOf(friday, friday.plusDays(1)), friday.plusDays(1), goal = 4)
        assertEquals(2, state.thisWeek.required) // ceil(4 × 3/7)
        assertEquals(1, state.weeks)
    }

    @Test
    fun `a first week started on Sunday needs one session`() {
        val sunday = monday.plusDays(6)
        val state = compute(listOf(sunday), sunday, goal = 5)
        assertEquals(1, state.thisWeek.required)
        assertEquals(1, state.weeks)
    }

    @Test
    fun `a first week started on Monday needs the full goal`() {
        val state = compute(listOf(monday), monday, goal = 3)
        assertEquals(3, state.thisWeek.required)
    }

    // ---- Buffer weeks ----

    @Test
    fun `four met weeks bank one buffer week`() {
        val state = compute(metWeeksBefore(monday, 4), monday)
        assertEquals(1, state.buffers)
        assertEquals(4, state.weeksToNextBuffer)
    }

    @Test
    fun `a buffer week covers a missed week and the streak holds`() {
        val missed = monday.minusWeeks(1)
        val sessions = metWeeksBefore(missed, 4) + week(missed, 1)
        val state = compute(sessions, monday)
        assertEquals(4, state.weeks)
        assertEquals(0, state.buffers)
        assertEquals(WeekOutcome.SAVED, state.recentWeeks.single { it.monday == missed }.outcome)
    }

    @Test
    fun `buffer weeks are capped at two`() {
        val state = compute(metWeeksBefore(monday, 12), monday)
        assertEquals(WeekStreak.MAX_BUFFERS, state.buffers)
        assertNull(state.weeksToNextBuffer)
    }

    @Test
    fun `a second miss with one buffer resets the streak`() {
        val firstMiss = monday.minusWeeks(2)
        val sessions = metWeeksBefore(firstMiss, 4) // weeks 2 and 1 before this one have nothing
        val state = compute(sessions, monday)
        assertEquals(0, state.weeks)
        val outcomes = state.recentWeeks.takeLast(3).map { it.outcome }
        assertEquals(listOf(WeekOutcome.SAVED, WeekOutcome.MISSED, WeekOutcome.PENDING), outcomes)
    }

    @Test
    fun `buffer progress restarts after a reset`() {
        val missed = monday.minusWeeks(3)
        val sessions = metWeeksBefore(missed, 2) + metWeeksBefore(monday, 2)
        val state = compute(sessions, monday)
        assertEquals(2, state.weeks)
        assertEquals(2, state.weeksToNextBuffer)
    }

    // ---- Tạm nghỉ ----

    @Test
    fun `a fully paused week is frozen and the streak holds`() {
        val paused = monday.minusWeeks(1)
        val pause = StreakPause(paused, paused.plusDays(6), PauseReason.SICK)
        val state = compute(metWeeksBefore(paused, 2), monday, pauses = listOf(pause))
        assertEquals(2, state.weeks)
        assertEquals(WeekOutcome.FROZEN, state.recentWeeks.single { it.monday == paused }.outcome)
    }

    @Test
    fun `a partly paused week asks for a share of the goal`() {
        val pause = StreakPause(monday, monday.plusDays(3), PauseReason.TRAVEL) // Mon–Thu
        val state = compute(metWeeksBefore(monday, 1), monday.plusDays(4), goal = 4, pauses = listOf(pause))
        assertEquals(2, state.thisWeek.required) // ceil(4 × 3/7)
    }

    @Test
    fun `the pause covering today is reported`() {
        val pause = WeekStreak.newPause(monday, 2, PauseReason.INJURY)
        val state = compute(metWeeksBefore(monday, 1), monday.plusDays(1), pauses = listOf(pause))
        assertTrue(state.isPaused)
        assertEquals(PauseReason.INJURY, state.activePause?.reason)
        assertEquals(WeekOutcome.FROZEN, state.thisWeek.outcome)
        assertEquals(3, state.thisWeek.target) // fully paused: the ring counts towards the plain goal
    }

    @Test
    fun `training the full goal during a paused week still counts`() {
        val pause = StreakPause(monday, monday.plusDays(6), PauseReason.TET)
        val state = compute(week(monday, 3), monday.plusDays(3), pauses = listOf(pause))
        assertEquals(1, state.weeks)
        assertEquals(WeekOutcome.MET, state.thisWeek.outcome)
    }

    @Test
    fun `an ended pause keeps its weeks frozen`() {
        val pausedWeek = monday.minusWeeks(2)
        val pause = StreakPause(pausedWeek, pausedWeek.plusDays(6), PauseReason.SICK)
        val sessions = metWeeksBefore(pausedWeek, 1) + week(monday.minusWeeks(1), 3)
        val state = compute(sessions, monday, pauses = listOf(pause))
        assertEquals(2, state.weeks)
        assertFalse(state.isPaused)
    }

    @Test
    fun `newPause ends the day before the same weekday`() {
        val pause = WeekStreak.newPause(monday.plusDays(2), 1, PauseReason.OTHER)
        assertEquals(monday.plusDays(8), pause.end)
        assertEquals(7L, WeekStreak.pauseDaysLeft(pause, pause.start))
    }

    @Test
    fun `ending a pause removes one started today and trims an older one`() {
        val today = monday.plusDays(3)
        val startedToday = StreakPause(today, today.plusDays(6), PauseReason.SICK)
        val older = StreakPause(monday, today.plusDays(10), PauseReason.TRAVEL)
        val past = StreakPause(monday.minusWeeks(3), monday.minusWeeks(2), PauseReason.TET)
        assertEquals(listOf(past), WeekStreak.endPause(listOf(past, startedToday), today))
        assertEquals(listOf(older.copy(end = today.minusDays(1))), WeekStreak.endPause(listOf(older), today))
    }

    // ---- Goal changes ----

    @Test
    fun `raising the goal keeps earlier weeks judged by the old goal`() {
        val goals = listOf(GoalChange(LocalDate.of(2000, 1, 3), 3), GoalChange(monday, 5))
        val state = compute(metWeeksBefore(monday, 3, goal = 3), monday, goal = 5, goals = goals)
        assertEquals(3, state.weeks)
        assertEquals(5, state.thisWeek.required)
    }

    @Test
    fun `a goal changed mid-week applies to the whole current week`() {
        val goals = listOf(GoalChange(LocalDate.of(2000, 1, 3), 4), GoalChange(monday, 2))
        val state = compute(metWeeksBefore(monday, 1, goal = 4) + week(monday, 2), monday.plusDays(3), goal = 2, goals = goals)
        assertEquals(2, state.weeks)
        assertEquals(WeekOutcome.MET, state.thisWeek.outcome)
    }

    @Test
    fun `weeks before the first recorded change use the earliest goal`() {
        val goals = listOf(GoalChange(monday.minusWeeks(1), 2))
        val state = compute(metWeeksBefore(monday, 3, goal = 2), monday, goal = 2, goals = goals)
        assertEquals(3, state.weeks)
    }

    @Test
    fun `withGoal records the first goal for all history and later changes from their week`() {
        val first = WeekStreak.withGoal(emptyList(), monday, 3)
        assertEquals(1, first.size)
        assertTrue(first.single().effectiveFrom.isBefore(monday.minusYears(10)))
        assertEquals(first, WeekStreak.withGoal(first, monday, 3))
        val changed = WeekStreak.withGoal(first, monday, 4)
        assertEquals(GoalChange(monday, 4), changed.last())
        val changedAgain = WeekStreak.withGoal(changed, monday, 5)
        assertEquals(2, changedAgain.size)
        assertEquals(GoalChange(monday, 5), changedAgain.last())
    }

    // ---- Shape of the result ----

    @Test
    fun `runStart is the first met week of the current run`() {
        val sessions = metWeeksBefore(monday.minusWeeks(3), 2) + metWeeksBefore(monday, 2)
        val state = compute(sessions, monday)
        assertEquals(monday.minusWeeks(2), state.runStart)
        assertNull(compute(week(monday.minusWeeks(1), 1), monday).runStart)
    }

    @Test
    fun `recent weeks hold at most eight weeks ending with this week`() {
        val state = compute(metWeeksBefore(monday, 12), monday)
        assertEquals(WeekStreak.HISTORY_WEEKS, state.recentWeeks.size)
        assertEquals(monday, state.recentWeeks.last().monday)
    }

    @Test
    fun `days left and reachability follow the weekday`() {
        val sunday = monday.plusDays(6)
        val onSunday = compute(metWeeksBefore(monday, 1) + listOf(monday), sunday)
        assertEquals(1, onSunday.thisWeek.daysLeft)
        assertEquals(2, onSunday.thisWeek.remaining)
        assertFalse(onSunday.thisWeek.reachable)
        assertEquals(7, compute(metWeeksBefore(monday, 1), monday).thisWeek.daysLeft)
    }

    @Test
    fun `the requirement stays between one and the goal`() {
        assertEquals(1, WeekStreak.requirement(1, monday, monday.plusDays(6), emptyList()))
        assertEquals(7, WeekStreak.requirement(7, monday, null, emptyList()))
        assertEquals(0, WeekStreak.requirement(4, monday, null, listOf(StreakPause(monday, monday.plusDays(6), PauseReason.SICK))))
    }

    @Test
    fun `out-of-range goals are clamped`() {
        assertEquals(WeekStreak.MAX_GOAL, compute(emptyList(), monday, goal = 12).thisWeek.goal)
        assertEquals(WeekStreak.MIN_GOAL, compute(emptyList(), monday, goal = 0).thisWeek.goal)
    }
}
