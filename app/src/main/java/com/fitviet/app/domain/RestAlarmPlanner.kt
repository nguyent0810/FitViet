package com.fitviet.app.domain

/** What the background rest alarm should do when a rest deadline changes (P1-2). */
sealed class RestAlarmCommand {
    /** Arm (or re-arm) the alarm at [triggerAtElapsedMillis] on the `elapsedRealtime` clock. */
    data class Schedule(val triggerAtElapsedMillis: Long, val exact: Boolean) : RestAlarmCommand()

    /** The rest is already over (or too short to matter): drop any pending alarm. */
    data object Cancel : RestAlarmCommand()
}

/**
 * Pure rules behind the "rest is over" alarm. Uses `elapsedRealtime` (the same clock the in-app
 * countdown runs on), so a wall-clock change mid-rest can't move the alarm.
 */
object RestAlarmPlanner {
    /** A deadline closer than this isn't worth an alarm: the in-app timer covers it. */
    const val MIN_LEAD_MILLIS = 1_000L

    fun plan(deadlineElapsedMillis: Long, nowElapsedMillis: Long, canScheduleExact: Boolean): RestAlarmCommand =
        if (deadlineElapsedMillis - nowElapsedMillis < MIN_LEAD_MILLIS) {
            RestAlarmCommand.Cancel
        } else {
            RestAlarmCommand.Schedule(deadlineElapsedMillis, exact = canScheduleExact)
        }
}
