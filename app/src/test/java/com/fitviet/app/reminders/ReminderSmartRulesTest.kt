package com.fitviet.app.reminders

import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReminderSmartRulesTest {
    private val upperA = ReminderPlanToday.Training(sessionType = "Upper A", exerciseCount = 6, estimatedMinutes = 50)

    /** Wednesday-ish defaults: 1 of 4 done, 5 days left, nothing special. */
    private fun context(
        plan: ReminderPlanToday = upperA,
        trainedToday: Boolean = false,
        openSession: ReminderOpenSession? = null,
        paused: Boolean = false,
        week: ReminderWeek = ReminderWeek(sessions = 1, required = 4, daysLeft = 5),
        alreadyNotifiedToday: Boolean = false,
        reminderTime: LocalTime = LocalTime.of(17, 30),
        now: LocalTime = LocalTime.of(17, 30),
    ) = ReminderContext(reminderTime, now, plan, trainedToday, openSession, paused, week, alreadyNotifiedToday)

    private fun post(context: ReminderContext): ReminderMessage =
        (ReminderSmartRules.decide(context) as ReminderDecision.Post).message

    private fun skip(context: ReminderContext): ReminderSkipReason =
        (ReminderSmartRules.decide(context) as ReminderDecision.Skip).reason

    // ── The 8+ contexts ──────────────────────────────────────────────────────────────────────────

    @Test
    fun `1 training day mid-week names the session and its length, without a week nudge`() {
        assertEquals(
            ReminderMessage.Session("Upper A", 6, 50, weekNudge = null, weekAlreadyMet = false),
            post(context()),
        )
    }

    @Test
    fun `2 training day late in the week adds the reachable remaining count`() {
        val message = post(context(week = ReminderWeek(sessions = 3, required = 4, daysLeft = 2))) as ReminderMessage.Session
        assertEquals(1, message.weekNudge)
    }

    @Test
    fun `3 training day with the week already met says today is a bonus`() {
        val message = post(context(week = ReminderWeek(sessions = 4, required = 4, daysLeft = 2))) as ReminderMessage.Session
        assertNull(message.weekNudge)
        assertEquals(true, message.weekAlreadyMet)
    }

    @Test
    fun `4 already trained today stays quiet`() {
        assertEquals(ReminderSkipReason.TRAINED_TODAY, skip(context(trainedToday = true)))
        assertEquals(ReminderSkipReason.TRAINED_TODAY, skip(context(plan = ReminderPlanToday.Completed)))
    }

    @Test
    fun `5 Tam nghi stays quiet even late in a reachable week`() {
        assertEquals(
            ReminderSkipReason.PAUSED,
            skip(context(paused = true, week = ReminderWeek(sessions = 3, required = 4, daysLeft = 1))),
        )
    }

    @Test
    fun `6 rest day is left alone unless the week is close and reachable`() {
        assertEquals(ReminderSkipReason.REST_DAY, skip(context(plan = ReminderPlanToday.Rest)))
        assertEquals(
            ReminderMessage.WeekNudge(remaining = 2),
            post(context(plan = ReminderPlanToday.Rest, week = ReminderWeek(sessions = 2, required = 4, daysLeft = 3))),
        )
    }

    @Test
    fun `7 an unfinished session is offered to resume first`() {
        val open = ReminderOpenSession(monthlyPlanDayId = 9, dayLabel = "Push", setCount = 5)
        assertEquals(ReminderMessage.Resume(open), post(context(openSession = open)))
    }

    @Test
    fun `8 no plan gives the plain reminder, with a nudge only when it helps`() {
        assertEquals(ReminderMessage.General(weekNudge = null), post(context(plan = ReminderPlanToday.None)))
        assertEquals(
            ReminderMessage.General(weekNudge = 1),
            post(context(plan = ReminderPlanToday.None, week = ReminderWeek(sessions = 2, required = 3, daysLeft = 1))),
        )
        assertEquals(ReminderMessage.General(weekNudge = null), post(context(plan = ReminderPlanToday.Unavailable("Legs"))))
    }

    @Test
    fun `9 an unreachable week is never mentioned`() {
        val message = post(context(week = ReminderWeek(sessions = 0, required = 4, daysLeft = 2))) as ReminderMessage.Session
        assertNull(message.weekNudge)
        assertEquals(ReminderSkipReason.REST_DAY, skip(context(plan = ReminderPlanToday.Rest, week = ReminderWeek(0, 4, 2))))
    }

    @Test
    fun `10 an alarm that slipped into the night stays quiet, a night reminder the user chose still fires`() {
        assertEquals(
            ReminderSkipReason.QUIET_HOURS,
            skip(context(reminderTime = LocalTime.of(21, 45), now = LocalTime.of(22, 40))),
        )
        assertEquals(upperA.sessionType, (post(context(reminderTime = LocalTime.of(22, 30), now = LocalTime.of(22, 31))) as ReminderMessage.Session).sessionType)
    }

    // ── The 1-per-day cap ────────────────────────────────────────────────────────────────────────

    @Test
    fun `daily cap wins over everything`() {
        val open = ReminderOpenSession(1, "Pull", 2)
        assertEquals(ReminderSkipReason.DAILY_CAP, skip(context(alreadyNotifiedToday = true)))
        assertEquals(ReminderSkipReason.DAILY_CAP, skip(context(alreadyNotifiedToday = true, openSession = open)))
        assertEquals(
            ReminderSkipReason.DAILY_CAP,
            skip(context(alreadyNotifiedToday = true, week = ReminderWeek(sessions = 3, required = 4, daysLeft = 1))),
        )
    }

    // ── Week nudge boundaries ────────────────────────────────────────────────────────────────────

    @Test
    fun `week nudge only from three days left on`() {
        assertNull(ReminderSmartRules.weekNudge(ReminderWeek(sessions = 2, required = 3, daysLeft = 4)))
        assertEquals(1, ReminderSmartRules.weekNudge(ReminderWeek(sessions = 2, required = 3, daysLeft = 3)))
    }

    @Test
    fun `week nudge needs every remaining session to fit in the days left`() {
        assertEquals(2, ReminderSmartRules.weekNudge(ReminderWeek(sessions = 1, required = 3, daysLeft = 2)))
        assertNull(ReminderSmartRules.weekNudge(ReminderWeek(sessions = 0, required = 3, daysLeft = 2)))
    }

    @Test
    fun `fully paused week has no requirement and no nudge`() {
        assertNull(ReminderSmartRules.weekNudge(ReminderWeek(sessions = 0, required = 0, daysLeft = 1)))
    }

    @Test
    fun `quiet window covers 22h to 6h`() {
        assertEquals(true, ReminderSmartRules.isQuiet(LocalTime.of(22, 0)))
        assertEquals(true, ReminderSmartRules.isQuiet(LocalTime.of(5, 59)))
        assertEquals(false, ReminderSmartRules.isQuiet(LocalTime.of(6, 0)))
        assertEquals(false, ReminderSmartRules.isQuiet(LocalTime.of(21, 59)))
    }
}
