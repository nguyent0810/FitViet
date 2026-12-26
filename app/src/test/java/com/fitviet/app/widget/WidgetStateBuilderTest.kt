package com.fitviet.app.widget

import com.fitviet.app.data.repository.ResumableWorkout
import com.fitviet.app.domain.StreakPause
import com.fitviet.app.domain.PauseReason
import com.fitviet.app.domain.ThisWeek
import com.fitviet.app.domain.TodayMonthlyPlanCard
import com.fitviet.app.domain.WeekDayCellState
import com.fitviet.app.domain.WeekOutcome
import com.fitviet.app.domain.WeekStreakState
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetStateBuilderTest {
    private val today = LocalDate.of(2026, 12, 24) // a Thursday
    private val monday = LocalDate.of(2026, 12, 21)

    private fun streak(
        weeks: Int = 3,
        sessions: Int = 2,
        required: Int = 4,
        goal: Int = 4,
        hasHistory: Boolean = true,
        pause: StreakPause? = null,
        buffers: Int = 0,
        best: Int = weeks,
    ) = WeekStreakState(
        weeks = weeks,
        best = best,
        buffers = buffers,
        weeksToNextBuffer = 4,
        thisWeek = ThisWeek(monday, sessions, required, goal, WeekOutcome.PENDING, daysLeft = 4),
        runStart = if (weeks > 0) monday.minusWeeks(weeks.toLong()) else null,
        activePause = pause,
        recentWeeks = emptyList(),
        hasHistory = hasHistory,
    )

    private fun inputs(
        onboarded: Boolean = true,
        todayCard: TodayMonthlyPlanCard = TodayMonthlyPlanCard.Training(dayId = 7, sessionType = "Upper A", exerciseCount = 6, estimatedDurationMinutes = 50),
        tomorrow: TodayMonthlyPlanCard = TodayMonthlyPlanCard.RestDay,
        resumable: ResumableWorkout? = null,
        streak: WeekStreakState = streak(),
        kcalEaten: Int = 1200,
        kcalGoal: Int = 2000,
    ) = WidgetInputs(
        onboardingCompleted = onboarded,
        today = todayCard,
        tomorrow = tomorrow,
        resumable = resumable,
        streak = streak,
        weekDays = List(7) { WeekDayCellState.EMPTY },
        kcalEaten = kcalEaten,
        kcalGoal = kcalGoal,
    )

    // ---- "Hôm nay" ----

    @Test
    fun `scheduled day shows the session with its exercises, minutes and start link`() {
        val model = WidgetStateBuilder.today(inputs())
        assertEquals(TodayContent.Training(dayId = 7, sessionType = "Upper A", exerciseCount = 6, minutes = 50), model.content)
        assertEquals(800, model.kcal?.left)
    }

    @Test
    fun `rest day names tomorrow's session`() {
        val model = WidgetStateBuilder.today(
            inputs(
                todayCard = TodayMonthlyPlanCard.RestDay,
                tomorrow = TodayMonthlyPlanCard.Training(dayId = 8, sessionType = "Lower A", exerciseCount = 5, estimatedDurationMinutes = 45),
            ),
        )
        assertEquals(TodayContent.Rest(TomorrowPlan.Training("Lower A")), model.content)
    }

    @Test
    fun `rest day before another rest day says so, and before the plan's end says nothing`() {
        assertEquals(
            TodayContent.Rest(TomorrowPlan.Rest),
            WidgetStateBuilder.today(inputs(todayCard = TodayMonthlyPlanCard.RestDay, tomorrow = TodayMonthlyPlanCard.RestDay)).content,
        )
        assertEquals(
            TodayContent.Rest(TomorrowPlan.Unknown),
            WidgetStateBuilder.today(inputs(todayCard = TodayMonthlyPlanCard.RestDay, tomorrow = TodayMonthlyPlanCard.PlanFinished)).content,
        )
    }

    @Test
    fun `an open session wins over today's plan and resumes its own day`() {
        val open = ResumableWorkout(sessionId = 3, monthlyPlanDayId = 5, dayLabel = "Push", startedAtMillis = 0, setCount = 4)
        val model = WidgetStateBuilder.today(inputs(resumable = open))
        assertEquals(TodayContent.InProgress(dayLabel = "Push", setCount = 4, monthlyPlanDayId = 5), model.content)
    }

    @Test
    fun `an open session on a rest day is still offered`() {
        val open = ResumableWorkout(sessionId = 3, monthlyPlanDayId = 5, dayLabel = "Push", startedAtMillis = 0, setCount = 0)
        val model = WidgetStateBuilder.today(inputs(todayCard = TodayMonthlyPlanCard.RestDay, resumable = open))
        assertTrue(model.content is TodayContent.InProgress)
    }

    @Test
    fun `before onboarding the widget welcomes and hides kcal, even with an open session`() {
        val open = ResumableWorkout(sessionId = 3, monthlyPlanDayId = 5, dayLabel = "Push", startedAtMillis = 0, setCount = 4)
        val model = WidgetStateBuilder.today(inputs(onboarded = false, resumable = open))
        assertEquals(TodayContent.Welcome, model.content)
        assertNull(model.kcal)
    }

    @Test
    fun `finished day shows done with tomorrow`() {
        val model = WidgetStateBuilder.today(
            inputs(
                todayCard = TodayMonthlyPlanCard.Completed(dayId = 7, sessionType = "Upper A"),
                tomorrow = TodayMonthlyPlanCard.Training(dayId = 8, sessionType = "Lower A", exerciseCount = 5, estimatedDurationMinutes = 45),
            ),
        )
        assertEquals(TodayContent.Done("Upper A", TomorrowPlan.Training("Lower A")), model.content)
    }

    @Test
    fun `no plan, finished plan and an empty day each have their own state`() {
        assertEquals(TodayContent.NoPlan, WidgetStateBuilder.today(inputs(todayCard = TodayMonthlyPlanCard.NoPlan)).content)
        assertEquals(TodayContent.PlanFinished, WidgetStateBuilder.today(inputs(todayCard = TodayMonthlyPlanCard.PlanFinished)).content)
        assertEquals(
            TodayContent.Unavailable(dayId = 9, sessionType = "Legs"),
            WidgetStateBuilder.today(inputs(todayCard = TodayMonthlyPlanCard.Unavailable(dayId = 9, sessionType = "Legs"))).content,
        )
    }

    @Test
    fun `kcal over the target is reported as over, never negative`() {
        val kcal = WidgetStateBuilder.today(inputs(kcalEaten = 2300, kcalGoal = 2000)).kcal
        assertNotNull(kcal)
        assertEquals(0, kcal!!.left)
        assertEquals(300, kcal.over)
        assertEquals(1f, kcal.fraction)
    }

    // ---- "Tuần này" ----

    @Test
    fun `week ring counts this week's sessions against the target`() {
        val week = WidgetStateBuilder.week(inputs(streak = streak(weeks = 5, sessions = 1, required = 4)))
        assertEquals(1, week.sessions)
        assertEquals(4, week.target)
        assertEquals(0.25f, week.fraction)
        assertEquals(3, week.remaining)
        assertEquals(5, week.streakWeeks)
        assertFalse(week.weekMet)
    }

    @Test
    fun `week met and extra sessions never overfill the ring`() {
        val week = WidgetStateBuilder.week(inputs(streak = streak(sessions = 5, required = 4)))
        assertTrue(week.weekMet)
        assertEquals(1f, week.fraction)
        assertEquals(0, week.remaining)
    }

    @Test
    fun `paused week keeps the plain goal as target and is flagged paused`() {
        val pause = StreakPause(monday, monday.plusDays(13), PauseReason.TRAVEL)
        val week = WidgetStateBuilder.week(inputs(streak = streak(sessions = 0, required = 0, goal = 3, pause = pause)))
        assertTrue(week.paused)
        assertEquals(3, week.target)
        assertFalse(week.weekMet)
    }

    @Test
    fun `first week without history is flagged so the copy invites the first session`() {
        val week = WidgetStateBuilder.week(inputs(onboarded = false, streak = streak(weeks = 0, sessions = 0, hasHistory = false)))
        assertTrue(week.firstWeek)
        assertFalse(week.onboarded)
        assertEquals(0f, week.fraction)
    }

    // ---- Refresh timing and copy ----

    @Test
    fun `midnight refresh fires just after the next local midnight, DST-safe`() {
        val zone = ZoneId.of("Asia/Ho_Chi_Minh")
        val now = ZonedDateTime.of(2026, 12, 24, 23, 0, 0, 0, zone)
        assertEquals(61L * 60, MidnightRefreshWorker.delayUntilNextMidnight(now).seconds)
        // A 23-hour day (spring forward) in a DST zone.
        val berlin = ZoneId.of("Europe/Berlin")
        val beforeDst = ZonedDateTime.of(2027, 3, 27, 12, 0, 0, 0, berlin)
        assertEquals(12L * 3600 + 60, MidnightRefreshWorker.delayUntilNextMidnight(beforeDst).seconds)
    }

    @Test
    fun `widget copy has no guilt wording in either language`() {
        val files = listOf("src/main/res/values/strings_w2a.xml", "src/main/res/values-en/strings_w2a.xml").map(::File)
        files.forEach { assertTrue("missing $it", it.exists()) }
        // User-visible text only: XML comments may name the rule itself.
        val text = files.joinToString("\n") { it.readText().replace(Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL), "") }.lowercase()
        listOf("bỏ lỡ", "bỏ quên", "missed", "you failed", "đừng bỏ").forEach { phrase ->
            assertFalse("'$phrase' found in widget strings", text.contains(phrase))
        }
    }
}
