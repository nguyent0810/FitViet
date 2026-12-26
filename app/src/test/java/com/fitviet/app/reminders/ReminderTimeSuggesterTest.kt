package com.fitviet.app.reminders

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ReminderTimeSuggesterTest {
    private val today = LocalDate.of(2026, 12, 27) // a Sunday

    /** A session on [day] of the week [weeksAgo] weeks back, at [time]. */
    private fun at(weeksAgo: Long, day: DayOfWeek, time: String): LocalDateTime =
        today.minusWeeks(weeksAgo).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).with(TemporalAdjusters.nextOrSame(day))
            .atTime(LocalTime.parse(time))

    @Test
    fun `suggests half an hour before the usual start on the usual days`() {
        val starts = (1L..3L).flatMap { w ->
            listOf(at(w, DayOfWeek.MONDAY, "18:05"), at(w, DayOfWeek.WEDNESDAY, "18:10"), at(w, DayOfWeek.FRIDAY, "17:55"))
        }
        val suggestion = ReminderTimeSuggester.suggest(starts, today)!!
        assertEquals(LocalTime.of(17, 30), suggestion.time)
        assertEquals(listOf(1, 3, 5), suggestion.days)
        assertEquals(LocalTime.of(18, 0), suggestion.typicalStart)
        assertEquals(9, suggestion.sessionCount)
    }

    @Test
    fun `no suggestion from too little history`() {
        val starts = listOf(at(1, DayOfWeek.MONDAY, "18:00"), at(2, DayOfWeek.MONDAY, "18:00"), at(1, DayOfWeek.TUESDAY, "18:00"))
        assertNull(ReminderTimeSuggester.suggest(starts, today))
    }

    @Test
    fun `no suggestion when no weekday repeats`() {
        val starts = listOf(
            at(1, DayOfWeek.MONDAY, "18:00"),
            at(2, DayOfWeek.TUESDAY, "18:00"),
            at(3, DayOfWeek.WEDNESDAY, "18:00"),
            at(4, DayOfWeek.THURSDAY, "18:00"),
        )
        assertNull(ReminderTimeSuggester.suggest(starts, today))
    }

    @Test
    fun `sessions older than the window are ignored`() {
        val old = (10L..14L).map { at(it, DayOfWeek.TUESDAY, "06:30") }
        assertNull(ReminderTimeSuggester.suggest(old, today))
    }

    @Test
    fun `one-off days do not drag the time or join the days`() {
        val starts = (1L..3L).map { at(it, DayOfWeek.TUESDAY, "19:00") } + (1L..2L).map { at(it, DayOfWeek.THURSDAY, "19:00") } +
            at(1, DayOfWeek.SUNDAY, "08:00")
        val suggestion = ReminderTimeSuggester.suggest(starts, today)!!
        assertEquals(listOf(2, 4), suggestion.days)
        assertEquals(LocalTime.of(18, 30), suggestion.time)
    }

    @Test
    fun `an early-morning habit never suggests a time inside quiet hours`() {
        val starts = (1L..3L).flatMap { listOf(at(it, DayOfWeek.MONDAY, "05:40"), at(it, DayOfWeek.THURSDAY, "05:50")) }
        assertEquals(LocalTime.of(6, 0), ReminderTimeSuggester.suggest(starts, today)!!.time)
    }

    @Test
    fun `a late-night habit is pulled back before quiet hours`() {
        val starts = (1L..3L).flatMap { listOf(at(it, DayOfWeek.MONDAY, "23:00"), at(it, DayOfWeek.THURSDAY, "23:10")) }
        assertEquals(LocalTime.of(21, 30), ReminderTimeSuggester.suggest(starts, today)!!.time)
    }

    @Test
    fun `not offered again once a reminder already covers it`() {
        val starts = (1L..3L).flatMap { listOf(at(it, DayOfWeek.MONDAY, "18:00"), at(it, DayOfWeek.WEDNESDAY, "18:00")) }
        val existing = listOf(LocalTime.of(17, 30) to listOf(1, 2, 3, 4, 5))
        assertNull(ReminderTimeSuggester.suggest(starts, today, existing))
        assertNotNull(ReminderTimeSuggester.suggest(starts, today, listOf(LocalTime.of(7, 0) to listOf(1, 3))))
    }

    @Test
    fun `key changes when the habit changes`() {
        val a = ReminderSuggestion(LocalTime.of(17, 30), listOf(1, 3), LocalTime.of(18, 0), 6)
        val b = a.copy(days = listOf(1, 3, 5))
        assertNotEquals(a.key, b.key)
    }
}
