package com.fitviet.app.domain

import com.fitviet.app.data.local.entity.ReminderEntity
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeSummaryTest {

    @Test
    fun `day period boundaries`() {
        assertEquals(DayPeriod.NIGHT, DayPeriod.of(LocalTime.of(3, 59)))
        assertEquals(DayPeriod.MORNING, DayPeriod.of(LocalTime.of(4, 0)))
        assertEquals(DayPeriod.MORNING, DayPeriod.of(LocalTime.of(10, 59)))
        assertEquals(DayPeriod.NOON, DayPeriod.of(LocalTime.of(11, 0)))
        assertEquals(DayPeriod.AFTERNOON, DayPeriod.of(LocalTime.of(13, 0)))
        assertEquals(DayPeriod.AFTERNOON, DayPeriod.of(LocalTime.of(17, 59)))
        assertEquals(DayPeriod.EVENING, DayPeriod.of(LocalTime.of(18, 0)))
        assertEquals(DayPeriod.NIGHT, DayPeriod.of(LocalTime.of(22, 0)))
        assertEquals(DayPeriod.NIGHT, DayPeriod.of(LocalTime.MIDNIGHT))
    }

    @Test
    fun `weekly ring math`() {
        val half = WeeklyRing.of(done = 2, target = 4)
        assertEquals(0.5f, half.fraction, 0.0001f)
        assertEquals(2, half.remaining)
        assertEquals(0, half.extra)
        assertFalse(half.isComplete)

        val over = WeeklyRing.of(done = 5, target = 4)
        assertEquals(1f, over.fraction, 0.0001f)
        assertEquals(0, over.remaining)
        assertEquals(1, over.extra)
        assertTrue(over.isComplete)

        val noTarget = WeeklyRing.of(done = 3, target = null)
        assertNull(noTarget.target)
        assertEquals(0f, noTarget.fraction, 0.0001f)
        assertFalse(noTarget.isComplete)

        val zeroTarget = WeeklyRing.of(done = 1, target = 0)
        assertNull(zeroTarget.target)
        assertEquals(0, WeeklyRing.of(done = -1, target = 3).done)
    }

    @Test
    fun `kcal summary never goes negative`() {
        val under = KcalSummary.of(eaten = 1500, goal = 2000)
        assertEquals(500, under.left)
        assertEquals(0, under.over)
        assertEquals(0.75f, under.fraction, 0.0001f)
        val over = KcalSummary.of(eaten = 2300, goal = 2000)
        assertEquals(0, over.left)
        assertEquals(300, over.over)
        assertEquals(1f, over.fraction, 0.0001f)
        assertEquals(1, KcalSummary.of(eaten = 0, goal = 0).goal)
    }

    @Test
    fun `avatar initials`() {
        assertEquals("NA", avatarInitials("Nguyễn Văn An"))
        assertEquals("A", avatarInitials("  an "))
        assertEquals("ĐH", avatarInitials("đức  hải"))
        assertEquals("", avatarInitials("   "))
    }

    @Test
    fun `next upcoming reminder picks the soonest armed one`() {
        val zone = ZoneId.of("Asia/Ho_Chi_Minh")
        // 2026-03-02 is a Monday.
        val now = ZonedDateTime.of(LocalDate.of(2026, 3, 2), LocalTime.of(8, 0), zone)
        val tuesdayMorning = ReminderEntity(id = 1, hour = 7, minute = 0, daysOfWeek = listOf(2))
        val mondayEvening = ReminderEntity(id = 2, hour = 18, minute = 30, daysOfWeek = listOf(1))
        val disabled = ReminderEntity(id = 3, hour = 9, minute = 0, daysOfWeek = listOf(1), enabled = false)
        val noDays = ReminderEntity(id = 4, hour = 9, minute = 0, daysOfWeek = emptyList())

        val next = nextUpcomingReminder(listOf(tuesdayMorning, mondayEvening, disabled, noDays), now)
        assertEquals(2L, next?.reminder?.id)
        assertEquals(LocalTime.of(18, 30), next?.at?.toLocalTime())
        assertNull(nextUpcomingReminder(listOf(disabled, noDays), now))
    }
}
