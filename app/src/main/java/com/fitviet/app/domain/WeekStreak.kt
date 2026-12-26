package com.fitviet.app.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil

/** Why the user paused their streak ("Tạm nghỉ"). Stored by [name]. */
enum class PauseReason { SICK, INJURY, TRAVEL, TET, OTHER }

/** A "Tạm nghỉ" period, both ends inclusive. While a day is paused it neither counts nor breaks. */
data class StreakPause(val start: LocalDate, val end: LocalDate, val reason: PauseReason) {
    fun covers(date: LocalDate): Boolean = !date.isBefore(start) && !date.isAfter(end)
}

/** The weekly session goal in force from [effectiveFrom] (a Monday) on, until the next change. */
data class GoalChange(val effectiveFrom: LocalDate, val goal: Int)

/** How one Monday–Sunday week went for the streak. */
enum class WeekOutcome {
    /** Sessions reached the week's requirement: the streak grows by one. */
    MET,

    /** Missed, but a buffer week ("tuần dự phòng") covered it: the streak holds, does not grow. */
    SAVED,

    /** Every day of the week was paused (or before the first session): the streak holds. */
    FROZEN,

    /** Missed with no buffer left: the streak went back to 0. */
    MISSED,

    /** The current week, not met yet. Never breaks the streak while it is still running. */
    PENDING,
}

data class WeekRecord(val monday: LocalDate, val sessions: Int, val required: Int, val outcome: WeekOutcome)

/** The current week as Home and Progress show it. */
data class ThisWeek(
    val monday: LocalDate,
    val sessions: Int,
    /** Sessions this week needs (the goal, scaled down for paused days or a first, partial week).
     * 0 when the whole week is paused. */
    val required: Int,
    /** The plain weekly goal (sessions per week), before any scaling. */
    val goal: Int,
    val outcome: WeekOutcome,
    /** Days left this week including today (7 on Monday, 1 on Sunday). */
    val daysLeft: Int,
) {
    val remaining: Int get() = (required - sessions).coerceAtLeast(0)

    /** What the week's ring counts towards: the requirement, or the plain goal when fully paused. */
    val target: Int get() = if (required > 0) required else goal

    /** Whether the requirement can still be reached by training once a day from today on. */
    val reachable: Boolean get() = remaining <= daysLeft
}

data class WeekStreakState(
    /** Consecutive met weeks, ending this week if it is already met, else last week. */
    val weeks: Int,
    /** Longest streak ever reached. */
    val best: Int,
    /** Buffer weeks banked, 0..[WeekStreak.MAX_BUFFERS]. */
    val buffers: Int,
    /** Met weeks still needed for the next buffer; null while the bank is full. */
    val weeksToNextBuffer: Int?,
    val thisWeek: ThisWeek,
    /** Monday of the first met week of the current run; null while [weeks] is 0. Lets milestone
     * celebrations fire again after a streak restarts. */
    val runStart: LocalDate?,
    /** The pause covering today, if any. */
    val activePause: StreakPause?,
    /** Up to the last [WeekStreak.HISTORY_WEEKS] weeks, oldest first, ending with this week. */
    val recentWeeks: List<WeekRecord>,
    /** False until the first completed session. */
    val hasHistory: Boolean,
) {
    val isPaused: Boolean get() = activePause != null

    companion object {
        fun empty(today: LocalDate, goal: Int): WeekStreakState {
            val monday = today.with(DayOfWeek.MONDAY)
            val g = goal.coerceIn(WeekStreak.MIN_GOAL, WeekStreak.MAX_GOAL)
            return WeekStreakState(
                weeks = 0,
                best = 0,
                buffers = 0,
                weeksToNextBuffer = WeekStreak.WEEKS_PER_BUFFER,
                thisWeek = ThisWeek(monday, 0, g, g, WeekOutcome.PENDING, daysLeft(today)),
                runStart = null,
                activePause = null,
                recentWeeks = emptyList(),
                hasHistory = false,
            )
        }

        internal fun daysLeft(today: LocalDate): Int = 8 - today.dayOfWeek.value
    }
}

/**
 * The week streak (plan W1-C, Q5/Q6): one number Home and Progress share, counted in weeks that met
 * the weekly session goal, because a 3–5 sessions/week lifter never builds a day streak.
 *
 * Rules, in order of a week's evaluation (Monday–Sunday, local dates):
 * - A week's requirement is the goal in force that week ([GoalChange]), scaled by the share of its
 *   days that count: days before the very first session and paused days don't count. So a first
 *   week started on Friday with a goal of 4 asks ceil(4 × 3/7) = 2 sessions. A week with no
 *   counting day is [WeekOutcome.FROZEN] (unless the full goal was trained anyway).
 * - Sessions ≥ requirement: [WeekOutcome.MET], the streak grows. Every [WEEKS_PER_BUFFER] met
 *   weeks within a run bank one buffer week, at most [MAX_BUFFERS].
 * - A finished week below requirement spends a buffer ([WeekOutcome.SAVED], streak holds) or, with
 *   none left, resets the streak ([WeekOutcome.MISSED]).
 * - The running week is only ever MET or PENDING (or FROZEN when fully paused): it never breaks a
 *   streak before it is over, so Monday morning shows last week's streak intact.
 *
 * Pure and Android-free; every rule is covered in WeekStreakTest.
 */
object WeekStreak {
    const val MIN_GOAL = 1
    const val MAX_GOAL = 7
    const val WEEKS_PER_BUFFER = 4
    const val MAX_BUFFERS = 2
    const val HISTORY_WEEKS = 8

    /**
     * @param sessionDates one entry per completed session (two sessions on a day count twice).
     * @param goals goal changes in any order; weeks before the earliest change use the earliest goal.
     * @param currentGoal used when [goals] is empty.
     */
    fun compute(
        sessionDates: List<LocalDate>,
        today: LocalDate,
        currentGoal: Int,
        goals: List<GoalChange> = emptyList(),
        pauses: List<StreakPause> = emptyList(),
    ): WeekStreakState {
        val activePause = pauses.firstOrNull { it.covers(today) }
        val pastSessions = sessionDates.filter { !it.isAfter(today) }
        val firstDate = pastSessions.minOrNull()
        val thisMonday = today.with(DayOfWeek.MONDAY)
        val sortedGoals = goals.sortedBy { it.effectiveFrom }
        fun goalFor(monday: LocalDate): Int {
            val g = sortedGoals.lastOrNull { !it.effectiveFrom.isAfter(monday) }?.goal
                ?: sortedGoals.firstOrNull()?.goal
                ?: currentGoal
            return g.coerceIn(MIN_GOAL, MAX_GOAL)
        }

        if (firstDate == null) {
            val empty = WeekStreakState.empty(today, goalFor(thisMonday))
            val required = requirement(goalFor(thisMonday), thisMonday, null, pauses)
            return empty.copy(
                thisWeek = empty.thisWeek.copy(
                    required = required,
                    outcome = if (required == 0) WeekOutcome.FROZEN else WeekOutcome.PENDING,
                ),
                activePause = activePause,
            )
        }

        val sessionsByWeek: Map<LocalDate, Int> = pastSessions.groupingBy { it.with(DayOfWeek.MONDAY) }.eachCount()
        var streak = 0
        var best = 0
        var buffers = 0
        var metInRun = 0
        var runStart: LocalDate? = null
        val history = ArrayDeque<WeekRecord>()

        var monday = firstDate.with(DayOfWeek.MONDAY)
        while (!monday.isAfter(thisMonday)) {
            val isCurrent = monday == thisMonday
            val goal = goalFor(monday)
            val sessions = sessionsByWeek[monday] ?: 0
            val required = requirement(goal, monday, firstDate, pauses)
            val met = if (required == 0) sessions >= goal else sessions >= required
            val outcome = when {
                met -> WeekOutcome.MET
                required == 0 -> WeekOutcome.FROZEN
                isCurrent -> WeekOutcome.PENDING
                buffers > 0 -> WeekOutcome.SAVED
                else -> WeekOutcome.MISSED
            }
            when (outcome) {
                WeekOutcome.MET -> {
                    streak++
                    metInRun++
                    if (runStart == null) runStart = monday
                    if (metInRun % WEEKS_PER_BUFFER == 0 && buffers < MAX_BUFFERS) buffers++
                }
                WeekOutcome.SAVED -> buffers--
                WeekOutcome.MISSED -> {
                    streak = 0
                    metInRun = 0
                    runStart = null
                }
                WeekOutcome.FROZEN, WeekOutcome.PENDING -> Unit
            }
            best = maxOf(best, streak)
            history.addLast(WeekRecord(monday, sessions, required, outcome))
            if (history.size > HISTORY_WEEKS) history.removeFirst()
            monday = monday.plusWeeks(1)
        }

        val current = history.last()
        return WeekStreakState(
            weeks = streak,
            best = best,
            buffers = buffers,
            weeksToNextBuffer = if (buffers >= MAX_BUFFERS) null else WEEKS_PER_BUFFER - (metInRun % WEEKS_PER_BUFFER),
            thisWeek = ThisWeek(
                monday = thisMonday,
                sessions = current.sessions,
                required = current.required,
                goal = goalFor(thisMonday),
                outcome = current.outcome,
                daysLeft = WeekStreakState.daysLeft(today),
            ),
            runStart = runStart,
            activePause = activePause,
            recentWeeks = history.toList(),
            hasHistory = true,
        )
    }

    /** Sessions a week needs: the goal scaled by the share of counting days (not before
     * [firstDate], not paused), rounded up, at least 1. 0 when no day counts. */
    internal fun requirement(goal: Int, monday: LocalDate, firstDate: LocalDate?, pauses: List<StreakPause>): Int {
        val countingDays = (0L until 7L).count { offset ->
            val day = monday.plusDays(offset)
            (firstDate == null || !day.isBefore(firstDate)) && pauses.none { it.covers(day) }
        }
        if (countingDays == 0) return 0
        return ceil(goal * countingDays / 7.0).toInt().coerceIn(1, goal)
    }

    /** Appends a goal change effective from [monday]'s week when [goal] differs from the goal in force,
     * replacing a change already recorded for that same week. Returns [goals] unchanged otherwise. */
    fun withGoal(goals: List<GoalChange>, monday: LocalDate, goal: Int): List<GoalChange> {
        val sorted = goals.sortedBy { it.effectiveFrom }
        val inForce = sorted.lastOrNull { !it.effectiveFrom.isAfter(monday) }?.goal
        if (sorted.isEmpty()) return listOf(GoalChange(LocalDate.of(2000, 1, 3), goal))
        if (inForce == goal) return goals
        return sorted.filter { it.effectiveFrom != monday } + GoalChange(monday, goal)
    }

    /** Pause choices offered in the sheet, in weeks. */
    val PAUSE_LENGTH_WEEKS = listOf(1, 2, 4)

    /** A new pause from [today] for [weeks] weeks (ending the day before the same weekday). */
    fun newPause(today: LocalDate, weeks: Int, reason: PauseReason): StreakPause =
        StreakPause(today, today.plusWeeks(weeks.toLong()).minusDays(1), reason)

    /**
     * Ends the pause covering [today] ("Tập lại"): a pause that started today disappears, an older one
     * now ends yesterday so the days already paused stay frozen. Other pauses are kept.
     */
    fun endPause(pauses: List<StreakPause>, today: LocalDate): List<StreakPause> = pauses.mapNotNull { pause ->
        when {
            !pause.covers(today) -> pause
            pause.start == today -> null
            else -> pause.copy(end = today.minusDays(1))
        }
    }

    /** Days from [today] to the pause's last day, inclusive of both (1 on its last day). */
    fun pauseDaysLeft(pause: StreakPause, today: LocalDate): Long = ChronoUnit.DAYS.between(today, pause.end) + 1
}
