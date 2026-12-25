package com.fitviet.app.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class PostAgeTest {
    private val zone = ZoneId.of("Asia/Ho_Chi_Minh")
    private val posted = LocalDateTime.of(2026, 12, 25, 8, 0).atZone(zone).toInstant().toEpochMilli()

    private fun ageAfter(minutes: Long) = PostAge.of(posted, posted + minutes * 60_000, zone)

    @Test
    fun `age moves through each unit at its boundary`() {
        assertEquals(PostAge.JustNow, ageAfter(0))
        assertEquals(PostAge.Minutes(1), ageAfter(1))
        assertEquals(PostAge.Minutes(59), ageAfter(59))
        assertEquals(PostAge.Hours(1), ageAfter(60))
        assertEquals(PostAge.Hours(23), ageAfter(24 * 60 - 1))
        assertEquals(PostAge.Days(1), ageAfter(24 * 60))
        assertEquals(PostAge.Days(6), ageAfter(7 * 24 * 60 - 1))
        assertEquals(PostAge.On(LocalDate.of(2026, 12, 25)), ageAfter(7 * 24 * 60))
    }

    @Test
    fun `a post dated in the future reads as just now`() {
        assertEquals(PostAge.JustNow, ageAfter(-90))
    }
}
