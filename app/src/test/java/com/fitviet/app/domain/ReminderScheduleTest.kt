package com.fitviet.app.domain

import com.fitviet.app.data.local.entity.ReminderEntity
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderScheduleTest {

    private val zone: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")

    // 2026-03-02 is a Monday, so MONDAY.plusDays(n) lands on ISO weekday n + 1.
    private val monday: LocalDate = LocalDate.of(2026, 3, 2)
    private val tuesday: LocalDate = monday.plusDays(1)
    private val wednesday: LocalDate = monday.plusDays(2)
    private val saturday: LocalDate = monday.plusDays(5)
    private val sunday: LocalDate = monday.plusDays(6)
    private val nextMonday: LocalDate = monday.plusDays(7)

    private val weekdays = listOf(1, 2, 3, 4, 5)

    private fun at(date: LocalDate, hour: Int, minute: Int, second: Int = 0): ZonedDateTime =
        ZonedDateTime.of(date, LocalTime.of(hour, minute, second), zone)

    private fun reminder(
        hour: Int = 7,
        minute: Int = 0,
        days: List<Int> = weekdays,
        enabled: Boolean = true,
        snoozedOn: LocalDate? = null,
    ) = ReminderEntity(
        id = 1,
        hour = hour,
        minute = minute,
        daysOfWeek = days,
        enabled = enabled,
        snoozedUntilEpochDay = snoozedOn?.toEpochDay(),
    )

    private fun isDue(reminder: ReminderEntity, now: ZonedDateTime, grace: Duration = REMINDER_DELIVERY_GRACE) =
        dueOccurrence(reminder, now, grace) != null

    private fun ZonedDateTime.millis() = toInstant().toEpochMilli()

    // --- nextTriggerAt ---

    @Test
    fun `fires later today when today's time has not passed yet`() {
        assertEquals(at(monday, 7, 0), nextTriggerAt(reminder(), at(monday, 6, 0)))
    }

    @Test
    fun `moves to the next matching day once today's time has passed`() {
        assertEquals(at(tuesday, 7, 0), nextTriggerAt(reminder(), at(monday, 8, 0)))
    }

    @Test
    fun `skips days that are not selected`() {
        val result = nextTriggerAt(reminder(days = listOf(1, 3)), at(monday, 8, 0))

        assertEquals(at(wednesday, 7, 0), result)
    }

    @Test
    fun `wraps around to next week when the only selected day already passed today`() {
        val result = nextTriggerAt(reminder(days = listOf(1)), at(monday, 8, 0))

        assertEquals(at(nextMonday, 7, 0), result)
    }

    @Test
    fun `wraps around the weekend to the first selected day of next week`() {
        val result = nextTriggerAt(reminder(days = listOf(1)), at(saturday, 12, 0))

        assertEquals(at(nextMonday, 7, 0), result)
    }

    @Test
    fun `sunday is ISO weekday 7`() {
        val result = nextTriggerAt(reminder(days = listOf(7)), at(saturday, 12, 0))

        assertEquals(at(sunday, 7, 0), result)
    }

    @Test
    fun `disabled reminder never triggers`() {
        assertNull(nextTriggerAt(reminder(enabled = false), at(monday, 6, 0)))
    }

    @Test
    fun `reminder with no day selected never triggers`() {
        assertNull(nextTriggerAt(reminder(days = emptyList()), at(monday, 6, 0)))
    }

    @Test
    fun `out-of-range weekday values are ignored`() {
        assertNull(nextTriggerAt(reminder(days = listOf(0, 8)), at(monday, 6, 0)))
        assertEquals(at(tuesday, 7, 0), nextTriggerAt(reminder(days = listOf(0, 2, 8)), at(monday, 6, 0)))
    }

    @Test
    fun `out-of-range time never triggers`() {
        assertNull(nextTriggerAt(reminder(hour = 24), at(monday, 6, 0)))
        assertNull(nextTriggerAt(reminder(minute = 60), at(monday, 6, 0)))
    }

    @Test
    fun `snoozed today skips to the next occurrence`() {
        val result = nextTriggerAt(reminder(snoozedOn = monday), at(monday, 6, 0))

        assertEquals(at(tuesday, 7, 0), result)
    }

    @Test
    fun `snoozed today with a single selected day skips a whole week`() {
        val result = nextTriggerAt(reminder(days = listOf(1), snoozedOn = monday), at(monday, 6, 0))

        assertEquals(at(nextMonday, 7, 0), result)
    }

    @Test
    fun `stale snooze from a past day is ignored`() {
        val result = nextTriggerAt(reminder(snoozedOn = monday.minusDays(1)), at(monday, 6, 0))

        assertEquals(at(monday, 7, 0), result)
    }

    @Test
    fun `only the snoozed day itself is skipped`() {
        val result = nextTriggerAt(reminder(snoozedOn = tuesday), at(monday, 8, 0))

        assertEquals(at(wednesday, 7, 0), result)
    }

    @Test
    fun `exactly at the trigger minute returns the next occurrence, not now`() {
        assertEquals(at(tuesday, 7, 0), nextTriggerAt(reminder(), at(monday, 7, 0)))
    }

    @Test
    fun `one second before the trigger minute still returns today`() {
        assertEquals(at(monday, 7, 0), nextTriggerAt(reminder(), at(monday, 6, 59, 59)))
    }

    @Test
    fun `result is always strictly after now and in now's zone`() {
        val now = at(wednesday, 23, 59, 59)

        val result = nextTriggerAt(reminder(hour = 0, minute = 0, days = listOf(1, 2, 3, 4, 5, 6, 7)), now)

        assertEquals(at(wednesday.plusDays(1), 0, 0), result)
        assertTrue(result!!.isAfter(now))
        assertEquals(zone, result.zone)
    }

    @Test
    fun `time inside a spring-forward gap is shifted forward by the gap`() {
        val newYork = ZoneId.of("America/New_York")
        // Clocks jump from 02:00 to 03:00 on Sunday 2026-03-08 in New York — 02:30 doesn't exist.
        val now = ZonedDateTime.of(LocalDate.of(2026, 3, 7), LocalTime.of(12, 0), newYork)

        val result = nextTriggerAt(reminder(hour = 2, minute = 30, days = listOf(7)), now)

        assertEquals(LocalDate.of(2026, 3, 8), result?.toLocalDate())
        assertEquals(LocalTime.of(3, 30), result?.toLocalTime())
    }

    @Test
    fun `time inside an autumn overlap resolves to its first occurrence`() {
        val newYork = ZoneId.of("America/New_York")
        // Clocks fall back from 02:00 to 01:00 on Sunday 2026-11-01 — 01:30 happens twice.
        val now = ZonedDateTime.of(LocalDate.of(2026, 10, 31), LocalTime.of(12, 0), newYork)

        val result = nextTriggerAt(reminder(hour = 1, minute = 30, days = listOf(7)), now)

        assertEquals(LocalDate.of(2026, 11, 1), result?.toLocalDate())
        assertEquals(LocalTime.of(1, 30), result?.toLocalTime())
        assertEquals(ZoneOffset.ofHours(-4), result?.offset)
    }

    // --- isSnoozedOn ---

    @Test
    fun `isSnoozedOn matches only the snoozed day`() {
        val snoozed = reminder(snoozedOn = monday)

        assertTrue(isSnoozedOn(snoozed, monday))
        assertFalse(isSnoozedOn(snoozed, tuesday))
        assertFalse(isSnoozedOn(reminder(), monday))
    }

    // --- shouldNotifyAt ---

    @Test
    fun `notifies when delivered exactly at the scheduled minute`() {
        assertTrue(isDue(reminder(), at(monday, 7, 0)))
    }

    @Test
    fun `notifies when delivered a few minutes late`() {
        assertTrue(isDue(reminder(), at(monday, 7, 9, 30)))
    }

    @Test
    fun `does not notify before today's scheduled time`() {
        // A stale alarm left over from an earlier time setting: the row now says 07:00.
        assertFalse(isDue(reminder(), at(monday, 6, 30)))
    }

    @Test
    fun `does not notify once the grace window has passed`() {
        assertTrue(isDue(reminder(), at(monday, 9, 0)))
        assertFalse(isDue(reminder(), at(monday, 9, 0, 1)))
        assertFalse(isDue(reminder(), at(monday, 7, 6), grace = Duration.ofMinutes(5)))
    }

    @Test
    fun `does not notify when disabled`() {
        assertFalse(isDue(reminder(enabled = false), at(monday, 7, 0)))
    }

    @Test
    fun `does not notify on a day that is not selected`() {
        assertFalse(isDue(reminder(days = listOf(2, 4)), at(monday, 7, 0)))
    }

    @Test
    fun `does not notify when no day is selected`() {
        assertFalse(isDue(reminder(days = emptyList()), at(monday, 7, 0)))
    }

    @Test
    fun `does not notify on the snoozed day`() {
        assertFalse(isDue(reminder(snoozedOn = monday), at(monday, 7, 0)))
    }

    @Test
    fun `stale snooze does not block today's notification`() {
        assertTrue(isDue(reminder(snoozedOn = monday.minusDays(1)), at(monday, 7, 0)))
    }

    @Test
    fun `late-evening reminder delivered just after midnight still notifies`() {
        val lateMonday = reminder(hour = 23, minute = 59, days = listOf(1))

        assertTrue(isDue(lateMonday, at(tuesday, 0, 3)))
    }

    @Test
    fun `yesterday's occurrence does not notify when yesterday was snoozed`() {
        val lateMonday = reminder(hour = 23, minute = 59, days = listOf(1), snoozedOn = monday)

        assertFalse(isDue(lateMonday, at(tuesday, 0, 3)))
    }

    // --- triggerToArm / shouldNotifyAt: re-arming around a delivery ---

    @Test
    fun `re-arming keeps an alarm that is due but not delivered yet`() {
        val due = at(monday, 7, 0)

        assertEquals(due, triggerToArm(reminder(), at(monday, 7, 40), due.millis()))
    }

    @Test
    fun `re-arming before the due time changes nothing`() {
        val due = at(monday, 7, 0)

        assertEquals(due, triggerToArm(reminder(), at(monday, 6, 0), due.millis()))
    }

    @Test
    fun `re-arming after delivery moves to the next occurrence`() {
        assertEquals(at(tuesday, 7, 0), triggerToArm(reminder(), at(monday, 7, 40), REMINDER_DELIVERED))
    }

    @Test
    fun `an alarm undelivered beyond the grace window is given up`() {
        assertEquals(at(tuesday, 7, 0), triggerToArm(reminder(), at(monday, 9, 1), at(monday, 7, 0).millis()))
    }

    @Test
    fun `a reminder created just after its own time waits for the next day`() {
        assertEquals(at(tuesday, 7, 0), triggerToArm(reminder(), at(monday, 7, 30), armedAt = null))
    }

    @Test
    fun `moving a due reminder to another past time waits for the next day`() {
        assertEquals(
            at(tuesday, 7, 20),
            triggerToArm(reminder(minute = 20), at(monday, 7, 40), at(monday, 7, 0).millis()),
        )
    }

    @Test
    fun `snoozing or disabling a due reminder drops it`() {
        val armed = at(monday, 7, 0).millis()

        assertEquals(at(tuesday, 7, 0), triggerToArm(reminder(snoozedOn = monday), at(monday, 7, 40), armed))
        assertNull(triggerToArm(reminder(enabled = false), at(monday, 7, 40), armed))
    }

    @Test
    fun `an alarm delivered twice notifies once`() {
        val now = at(monday, 7, 40)

        assertTrue(shouldNotifyAt(reminder(), now, at(monday, 7, 0).millis()))
        assertFalse(shouldNotifyAt(reminder(), now, REMINDER_DELIVERED))
        assertFalse(shouldNotifyAt(reminder(), now, at(tuesday, 7, 0).millis()))
    }

    @Test
    fun `an alarm armed by an older app version still notifies`() {
        assertTrue(shouldNotifyAt(reminder(), at(monday, 7, 5), armedAt = null))
        assertFalse(shouldNotifyAt(reminder(), at(monday, 6, 55), armedAt = null))
    }
}
