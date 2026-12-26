package com.fitviet.app.reminders

import java.time.LocalTime

// W3-H — what a workout reminder says, and whether it says anything at all. Pure Kotlin (no Android
// types) so every rule is covered by ReminderSmartRulesTest; ReminderContextLoader gathers the inputs
// from the repositories and ReminderNotifier turns the answer into a notification.

/** Today's plan, reduced to what the reminder needs (see `domain.TodayMonthlyPlanCard`). */
sealed interface ReminderPlanToday {
    data class Training(val sessionType: String, val exerciseCount: Int, val estimatedMinutes: Int) : ReminderPlanToday

    /** A training day that resolved to no exercises: the workout screen explains it. */
    data class Unavailable(val sessionType: String) : ReminderPlanToday
    data object Rest : ReminderPlanToday
    data object Completed : ReminderPlanToday

    /** No active plan, or the plan has ended. */
    data object None : ReminderPlanToday
}

/** The current week as the week streak sees it (see `domain.ThisWeek`). */
data class ReminderWeek(
    val sessions: Int,
    /** Sessions this week needs; 0 when the whole week is paused. */
    val required: Int,
    /** Days left this week including today (7 on Monday, 1 on Sunday). */
    val daysLeft: Int,
) {
    val remaining: Int get() = (required - sessions).coerceAtLeast(0)
    val met: Boolean get() = required > 0 && sessions >= required
}

/** An unfinished session with logged sets, which "Tiếp tục" reopens. */
data class ReminderOpenSession(val monthlyPlanDayId: Long, val dayLabel: String, val setCount: Int)

/** Everything the rules look at when an alarm fires. */
data class ReminderContext(
    /** The reminder's own (user-chosen) time. */
    val reminderTime: LocalTime,
    /** When the alarm was actually delivered. */
    val now: LocalTime,
    val plan: ReminderPlanToday,
    val trainedToday: Boolean,
    val openSession: ReminderOpenSession?,
    /** "Tạm nghỉ" covers today. */
    val paused: Boolean,
    val week: ReminderWeek,
    /** A reminder notification was already posted today (the 1-per-day cap). */
    val alreadyNotifiedToday: Boolean,
)

/** What a posted reminder says. String resolution happens in [ReminderNotifier]. */
sealed interface ReminderMessage {
    /** Today's plan session. [weekNudge] is "N more to hit the week", or null. */
    data class Session(
        val sessionType: String,
        val exerciseCount: Int,
        val estimatedMinutes: Int,
        val weekNudge: Int?,
        val weekAlreadyMet: Boolean,
    ) : ReminderMessage

    /** A session started earlier and not finished. */
    data class Resume(val session: ReminderOpenSession) : ReminderMessage

    /** A rest day in the plan, but the week can still be reached and is close to the end. */
    data class WeekNudge(val remaining: Int) : ReminderMessage

    /** No plan (or nothing specific for today): the plain "time to train" line. */
    data class General(val weekNudge: Int?) : ReminderMessage
}

enum class ReminderSkipReason { DAILY_CAP, PAUSED, TRAINED_TODAY, REST_DAY, QUIET_HOURS }

sealed interface ReminderDecision {
    data class Post(val message: ReminderMessage) : ReminderDecision
    data class Skip(val reason: ReminderSkipReason) : ReminderDecision
}

object ReminderSmartRules {
    /** Night window in which FitViet never volunteers anything (start inclusive, end exclusive). */
    val QUIET_START: LocalTime = LocalTime.of(22, 0)
    val QUIET_END: LocalTime = LocalTime.of(6, 0)

    /** "Còn N buổi để đạt tuần" only from Friday on (3 days left or fewer): earlier in the week
     * there is plenty of time and the line would just be pressure. */
    const val NUDGE_MAX_DAYS_LEFT = 3

    fun isQuiet(time: LocalTime): Boolean = !time.isBefore(QUIET_START) || time.isBefore(QUIET_END)

    /**
     * Decides whether a reminder alarm posts, and with what. In order:
     * 1. at most one reminder notification a day;
     * 2. never while "Tạm nghỉ" is on;
     * 3. never once today's training is done;
     * 4. never when an inexact alarm slipped into the night although the reminder itself was set
     *    for the day (a reminder the user deliberately set at night still fires);
     * 5. an unfinished session wins ("Tiếp tục");
     * 6. otherwise today's plan: its session, a week nudge on a rest day, or nothing on a rest day.
     */
    fun decide(context: ReminderContext): ReminderDecision {
        if (context.alreadyNotifiedToday) return ReminderDecision.Skip(ReminderSkipReason.DAILY_CAP)
        if (context.paused) return ReminderDecision.Skip(ReminderSkipReason.PAUSED)
        if (context.trainedToday || context.plan == ReminderPlanToday.Completed) {
            return ReminderDecision.Skip(ReminderSkipReason.TRAINED_TODAY)
        }
        if (isQuiet(context.now) && !isQuiet(context.reminderTime)) {
            return ReminderDecision.Skip(ReminderSkipReason.QUIET_HOURS)
        }
        context.openSession?.let { return ReminderDecision.Post(ReminderMessage.Resume(it)) }

        val nudge = weekNudge(context.week)
        val message = when (val plan = context.plan) {
            is ReminderPlanToday.Training -> ReminderMessage.Session(
                sessionType = plan.sessionType,
                exerciseCount = plan.exerciseCount,
                estimatedMinutes = plan.estimatedMinutes,
                weekNudge = nudge,
                weekAlreadyMet = context.week.met,
            )
            ReminderPlanToday.Rest ->
                if (nudge == null) return ReminderDecision.Skip(ReminderSkipReason.REST_DAY) else ReminderMessage.WeekNudge(nudge)
            is ReminderPlanToday.Unavailable, ReminderPlanToday.None -> ReminderMessage.General(nudge)
            ReminderPlanToday.Completed -> return ReminderDecision.Skip(ReminderSkipReason.TRAINED_TODAY)
        }
        return ReminderDecision.Post(message)
    }

    /**
     * Sessions still needed this week, but only when saying so helps: late in the week, the week not
     * yet met, and still reachable by training once a day from today on. Null otherwise; a week that
     * can no longer be reached is never mentioned.
     */
    fun weekNudge(week: ReminderWeek): Int? {
        if (week.required <= 0 || week.met) return null
        val remaining = week.remaining
        if (remaining <= 0 || remaining > week.daysLeft) return null
        if (week.daysLeft > NUDGE_MAX_DAYS_LEFT) return null
        return remaining
    }
}
