package com.fitviet.app.domain

import com.fitviet.app.data.local.entity.ReminderEntity
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

// Pure trigger-time rules for workout reminders — no Android types, so the same answers drive the
// AlarmManager scheduling (reminders/AlarmReminderScheduler), the "should this alarm really
// notify?" check in reminders/ReminderReceiver, and the "Lần tới: …" line on the Reminders screen.
// Everything is evaluated in the zone of the `now` passed in.

/** Longest stretch that can pass before a weekly reminder comes round again even when both
 * today's slot has already passed and the one a week out is the snoozed day. */
private const val MAX_LOOKAHEAD_DAYS = 14L

/** How long after its scheduled minute a delivered alarm still counts as "that occurrence" — see
 * [dueOccurrence]. */
val REMINDER_DELIVERY_GRACE: Duration = Duration.ofHours(2)

/**
 * The next moment [reminder] should fire: the earliest date-time **strictly after** [now] whose
 * ISO day-of-week is one of [ReminderEntity.daysOfWeek], at the reminder's `hour:minute` in
 * [now]'s zone. Returns `null` when the reminder is disabled, has no (valid) day selected, or
 * carries an out-of-range time.
 *
 * The calendar day equal to [ReminderEntity.snoozedUntilEpochDay] is skipped ("Hoãn hôm nay" sets
 * it to today's epoch day); a stale value pointing at a past day simply never matches a candidate,
 * so it is ignored without needing to be cleared.
 *
 * DST: candidates are built with `ZonedDateTime.of(date, time, zone)`, so a time that falls into a
 * spring-forward gap is shifted forward by the length of the gap (02:30 becomes 03:30 on that one
 * day) and a time inside an autumn overlap resolves to its first occurrence.
 */
fun nextTriggerAt(reminder: ReminderEntity, now: ZonedDateTime): ZonedDateTime? {
    if (!reminder.enabled) return null
    val time = reminder.timeOrNull() ?: return null
    val days = reminder.daysOfWeek.filter { it in 1..7 }
    if (days.isEmpty()) return null

    val today = now.toLocalDate()
    for (offset in 0L..MAX_LOOKAHEAD_DAYS) {
        val date = today.plusDays(offset)
        if (date.dayOfWeek.value !in days) continue
        if (isSnoozedOn(reminder, date)) continue
        val candidate = ZonedDateTime.of(date, time, now.zone)
        if (candidate.isAfter(now)) return candidate
    }
    return null
}

/** True when [reminder] is snoozed for exactly [date] — the only day a snooze ever applies to. */
fun isSnoozedOn(reminder: ReminderEntity, date: LocalDate): Boolean =
    reminder.snoozedUntilEpochDay == date.toEpochDay()

/**
 * The un-snoozed occurrence of [reminder] that fell due within the last [grace], or `null`. This is
 * what an alarm delivered at [now] is about. The alarm itself only carries the reminder's id, so by
 * the time it is delivered the row may have been disabled, snoozed, or moved to another time/day —
 * this re-checks against the current row instead of trusting whatever was scheduled.
 *
 * Alarms are never delivered early, so an occurrence still in the future means the alarm is stale;
 * and a nudge that arrives hours late (clock jumped forward, device was held back) is no longer
 * useful, so it is dropped rather than shown. Yesterday is checked too so a 23:59 reminder
 * delivered a few minutes past midnight still counts.
 */
fun dueOccurrence(
    reminder: ReminderEntity,
    now: ZonedDateTime,
    grace: Duration = REMINDER_DELIVERY_GRACE,
): ZonedDateTime? {
    if (!reminder.enabled) return null
    val time = reminder.timeOrNull() ?: return null
    val today = now.toLocalDate()
    for (offset in 0L..1L) {
        val date = today.minusDays(offset)
        if (date.dayOfWeek.value !in reminder.daysOfWeek) continue
        if (isSnoozedOn(reminder, date)) continue
        val occurrence = ZonedDateTime.of(date, time, now.zone)
        if (occurrence.isAfter(now)) continue
        if (Duration.between(occurrence, now) <= grace) return occurrence
    }
    return null
}

/** Recorded in place of an alarm's trigger time once that alarm has been delivered. */
const val REMINDER_DELIVERED = 0L

/**
 * When to arm [reminder]'s alarm, given the trigger time recorded for its current one ([armedAt],
 * epoch millis). Normally the next occurrence. But an inexact alarm can be delivered up to an hour
 * late, and re-arming in that window (every app start does) must not drop it: an alarm that is due
 * and still undelivered keeps its past time, which makes the system deliver it at once.
 *
 * A due occurrence nothing was armed for (a reminder created or moved at 07:30 for 07:00) is not
 * a missed one, and waits for its next day.
 */
fun triggerToArm(reminder: ReminderEntity, now: ZonedDateTime, armedAt: Long?): ZonedDateTime? =
    dueOccurrence(reminder, now)?.takeIf { it.toInstant().toEpochMilli() == armedAt }
        ?: nextTriggerAt(reminder, now)

/**
 * Whether an alarm for [reminder] delivered at [now] should notify. False when [armedAt] says this
 * occurrence was already handled ([REMINDER_DELIVERED], or the next one is armed): re-arming a due
 * alarm just as it is being delivered makes it arrive twice. No record at all (an alarm from an
 * older app version) counts as undelivered.
 */
fun shouldNotifyAt(reminder: ReminderEntity, now: ZonedDateTime, armedAt: Long?): Boolean {
    val due = dueOccurrence(reminder, now) ?: return false
    return armedAt == null || armedAt == due.toInstant().toEpochMilli()
}

private fun ReminderEntity.timeOrNull(): LocalTime? =
    if (hour in 0..23 && minute in 0..59) LocalTime.of(hour, minute) else null
