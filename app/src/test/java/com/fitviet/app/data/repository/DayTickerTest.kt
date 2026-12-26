package com.fitviet.app.data.repository

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * W3-D — Home's "Dinh dưỡng hôm nay" read its meals for whatever day [dayTicker] last emitted. The
 * ticker used to sleep until the next midnight with a coroutine `delay`, which counts monotonic
 * time: it does not advance while the device sleeps, and ignores wall-clock jumps (emulator resume,
 * network time sync). Home could then keep yesterday's day key and show 0 kcal while Nutrition,
 * which re-reads the clock on resume, logged under today.
 */
class DayTickerTest {
    private val zone = ZoneId.of("Asia/Ho_Chi_Minh")

    @Test
    fun emitsTodayFirst() = runTest {
        val now = ZonedDateTime.of(LocalDateTime.of(2026, 12, 27, 9, 0), zone)
        val first = dayTicker(zone) { now }.take(1).toList()
        assertEquals(listOf(LocalDate.of(2026, 12, 27)), first)
    }

    @Test
    fun wallClockJumpPastMidnightIsPickedUpWithinAMinute() = runTest {
        // 23:00, then the device "sleeps": the wall clock reads 08:00 next morning while only a
        // little monotonic (virtual) time has passed.
        var now = ZonedDateTime.of(LocalDateTime.of(2026, 12, 26, 23, 0), zone)
        val seen = mutableListOf<LocalDate>()
        val job = launch { dayTicker(zone) { now }.collect { seen += it } }
        runCurrent()
        now = ZonedDateTime.of(LocalDateTime.of(2026, 12, 27, 8, 0), zone)
        advanceTimeBy(61_000)
        runCurrent()
        job.cancel()
        assertEquals(listOf(LocalDate.of(2026, 12, 26), LocalDate.of(2026, 12, 27)), seen)
    }

    @Test
    fun doesNotReEmitTheSameDay() = runTest {
        val now = ZonedDateTime.of(LocalDateTime.of(2026, 12, 27, 9, 0), zone)
        val seen = mutableListOf<LocalDate>()
        val job = launch { dayTicker(zone) { now }.collect { seen += it } }
        advanceTimeBy(10 * 60_000)
        runCurrent()
        job.cancel()
        assertEquals(listOf(LocalDate.of(2026, 12, 27)), seen)
    }
}
