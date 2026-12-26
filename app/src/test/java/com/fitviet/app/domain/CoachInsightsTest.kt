package com.fitviet.app.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoachInsightsTest {

    private val monday = LocalDate.of(2026, 1, 5)

    /** A streak with history, [sessions] done this week against a goal of 3, as of [today]. */
    private fun streak(today: LocalDate, sessions: Int = 0, goal: Int = 3, pauses: List<StreakPause> = emptyList()): WeekStreakState {
        val lastWeek = (0 until goal).map { monday.minusWeeks(1).plusDays(it.toLong()) }
        val thisWeek = (0 until sessions).map { monday.plusDays(it.toLong()) }
        return WeekStreak.compute(lastWeek + thisWeek, today, currentGoal = goal, pauses = pauses)
    }

    private fun set(exerciseId: Long, date: LocalDate, weightKg: Double, reps: Int = 8, group: MuscleGroup = MuscleGroup.CHEST) =
        InsightSet(exerciseId, group.name, date, weightKg, reps)

    // ---- (3) Week close ----

    @Test
    fun `week close reports sessions left while reachable`() {
        val insight = CoachInsights.weekClose(streak(monday.plusDays(4), sessions = 1))
        assertEquals(CoachInsight.WeekClose(remaining = 2, daysLeft = 3, streakWeeks = 1), insight)
    }

    @Test
    fun `no week close once met, when unreachable, paused or for a new user`() {
        assertNull(CoachInsights.weekClose(streak(monday.plusDays(4), sessions = 3)))
        assertNull(CoachInsights.weekClose(streak(monday.plusDays(6), sessions = 0))) // 3 left, 1 day
        val pause = WeekStreak.newPause(monday.plusDays(2), 1, PauseReason.SICK)
        assertNull(CoachInsights.weekClose(streak(monday.plusDays(2), pauses = listOf(pause))))
        assertNull(CoachInsights.weekClose(WeekStreak.compute(emptyList(), monday, currentGoal = 3)))
    }

    @Test
    fun `an urgent week close comes first, an early-week one comes last`() {
        val sets = (0..3).map { set(1, monday.minusDays(12L - it * 3), 60.0) } // a stalled bench press
        val names = mapOf(1L to "Đẩy ngực")
        val late = CoachInsights.compute(CoachInputs(monday.plusDays(4), streak(monday.plusDays(4), sessions = 1), sets, names))
        assertTrue(late.first() is CoachInsight.WeekClose)
        val early = CoachInsights.compute(CoachInputs(monday, streak(monday), sets, names))
        assertTrue(early.first() is CoachInsight.Stalled)
        assertTrue(early.last() is CoachInsight.WeekClose)
    }

    // ---- (6) Deload ----

    @Test
    fun `deload ahead within a week, running now, or not at all`() {
        val weeks = listOf(PlanWeekWindow(monday, PlanPhase.PEAK.name), PlanWeekWindow(monday.plusWeeks(1), PlanPhase.DELOAD.name))
        assertEquals(CoachInsight.DeloadAhead(3), CoachInsights.deload(monday.plusDays(4), weeks))
        assertEquals(CoachInsight.DeloadAhead(0), CoachInsights.deload(monday.plusWeeks(1).plusDays(2), weeks))
        assertNull(CoachInsights.deload(monday.minusDays(5), weeks)) // 12 days away
        assertNull(CoachInsights.deload(monday.plusWeeks(2), weeks)) // already over
    }

    // ---- (2) Stalled ----

    @Test
    fun `three sessions without beating the earlier best is a stall`() {
        val today = monday.plusDays(10)
        val sets = listOf(
            set(1, today.minusDays(12), 60.0),
            set(1, today.minusDays(9), 57.5),
            set(1, today.minusDays(5), 60.0),
            set(1, today.minusDays(2), 60.0),
        )
        val insight = CoachInsights.stalled(today, sets, mapOf(1L to "Đẩy ngực"))
        assertEquals(CoachInsight.Stalled(1, "Đẩy ngực", 3, 60.0), insight)
    }

    @Test
    fun `a new best in the last three sessions is not a stall`() {
        val today = monday.plusDays(10)
        val sets = listOf(
            set(1, today.minusDays(12), 60.0),
            set(1, today.minusDays(9), 60.0),
            set(1, today.minusDays(5), 60.0),
            set(1, today.minusDays(2), 62.5),
        )
        assertNull(CoachInsights.stalled(today, sets, mapOf(1L to "Đẩy ngực")))
    }

    @Test
    fun `stall needs four sessions, recent training and weighted sets`() {
        val today = monday.plusDays(30)
        val three = (1..3).map { set(1, today.minusDays(it * 2L), 60.0) }
        assertNull(CoachInsights.stalled(today, three, mapOf(1L to "A")))
        val old = (0..3).map { set(1, today.minusDays(20L + it * 3), 60.0) }
        assertNull(CoachInsights.stalled(today, old, mapOf(1L to "A")))
        val bodyweight = (0..3).map { set(2, today.minusDays(it * 2L), 0.0, reps = 10) }
        assertNull(CoachInsights.stalled(today, bodyweight, mapOf(2L to "Hít đất")))
    }

    // ---- (1) Neglected ----

    @Test
    fun `a group trained before but not in two weeks is neglected`() {
        val today = monday.plusDays(20)
        val sets = listOf(
            set(1, today.minusDays(30), 50.0, group = MuscleGroup.LEGS),
            set(1, today.minusDays(25), 50.0, group = MuscleGroup.LEGS),
            set(2, today.minusDays(3), 40.0, group = MuscleGroup.CHEST),
            set(2, today.minusDays(1), 40.0, group = MuscleGroup.CHEST),
        )
        assertEquals(CoachInsight.Neglected(MuscleGroup.LEGS, 14), CoachInsights.neglected(today, sets))
    }

    @Test
    fun `no neglect hint when the user was away or the group is minor`() {
        val today = monday.plusDays(20)
        val away = listOf(
            set(1, today.minusDays(30), 50.0, group = MuscleGroup.LEGS),
            set(2, today.minusDays(1), 40.0, group = MuscleGroup.CHEST),
        )
        assertNull(CoachInsights.neglected(today, away)) // one training day in the last two weeks
        val minor = listOf(
            set(1, today.minusDays(30), 0.0, group = MuscleGroup.CARDIO),
            set(2, today.minusDays(3), 40.0, group = MuscleGroup.CHEST),
            set(2, today.minusDays(1), 40.0, group = MuscleGroup.CHEST),
        )
        assertNull(CoachInsights.neglected(today, minor))
    }

    // ---- (4) Tonnage ----

    @Test
    fun `tonnage milestone within one typical session`() {
        val volumes = List(9) { 1_000.0 } + 600.0 // 9.6 t lifted, typical ≈ 1 t
        assertEquals(CoachInsight.TonnageNear(10_000.0, 400.0), CoachInsights.tonnage(volumes))
    }

    @Test
    fun `no tonnage hint when the milestone is far or nothing was lifted`() {
        assertNull(CoachInsights.tonnage(List(6) { 1_000.0 })) // 6 t, 4 t to the 10 t mark
        assertNull(CoachInsights.tonnage(emptyList()))
        assertNull(CoachInsights.tonnage(listOf(400.0))) // under half of the first milestone
    }

    // ---- (5) Protein ----

    @Test
    fun `low protein over logged days only`() {
        val days = (1..4).associate { monday.minusDays(it.toLong()) to 80 }
        assertEquals(CoachInsight.LowProtein(80, 130, 4), CoachInsights.lowProtein(days, 130))
    }

    @Test
    fun `no protein hint with few logged days, no target, or near target`() {
        val twoDays = (1..2).associate { monday.minusDays(it.toLong()) to 50 }
        assertNull(CoachInsights.lowProtein(twoDays, 130))
        val days = (1..4).associate { monday.minusDays(it.toLong()) to 110 }
        assertNull(CoachInsights.lowProtein(days, 130)) // 110 ≥ 80 % of 130
        assertNull(CoachInsights.lowProtein(days, 0))
    }

    // ---- Picking ----

    @Test
    fun `pick skips hints hidden today`() {
        val insights = listOf(CoachInsight.DeloadAhead(2), CoachInsight.LowProtein(80, 130, 4))
        assertEquals(insights[1], CoachInsights.pick(insights, setOf("deload")))
        assertNull(CoachInsights.pick(insights, setOf("deload", "protein")))
        assertNull(CoachInsights.pick(emptyList(), emptySet()))
    }

    @Test
    fun `nothing applies for a brand-new user`() {
        val inputs = CoachInputs(monday, WeekStreak.compute(emptyList(), monday, currentGoal = 3))
        assertTrue(CoachInsights.compute(inputs).isEmpty())
    }
}
