package com.fitviet.app.reminders

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** A reminder time and days read from when the user actually trains. */
data class ReminderSuggestion(
    val time: LocalTime,
    /** ISO weekdays (1 = Monday), ascending. */
    val days: List<Int>,
    /** The typical start time the suggestion is based on (shown to the user as the reason). */
    val typicalStart: LocalTime,
    /** Sessions in the window that the suggestion was read from. */
    val sessionCount: Int,
) {
    /** Stable key, so "Để sau" hides exactly this suggestion until the habit changes. */
    val key: String get() = "${time}|${days.joinToString(",")}"
}

/**
 * W3-H — suggests a reminder from the user's real training times: the weekdays they train on most
 * and a time a little before their usual start, so the nudge arrives while there is still time to
 * get ready. No suggestion without enough history: a guess from two sessions would be noise.
 *
 * Pure; see ReminderTimeSuggesterTest.
 */
object ReminderTimeSuggester {
    const val WINDOW_DAYS = 56L
    const val MIN_SESSIONS = 4
    const val MIN_SESSIONS_PER_DAY = 2
    const val LEAD_MINUTES = 30L
    private const val ROUND_MINUTES = 15

    /** Latest suggested time: reminders never land in the quiet window by suggestion. */
    private val LATEST = LocalTime.of(21, 30)

    /**
     * @param sessionStarts local start times of completed sessions (any order, any age).
     * @param existing reminders already set, as (time, days); a suggestion that one of them already
     *   covers is not offered again.
     */
    fun suggest(
        sessionStarts: List<LocalDateTime>,
        today: LocalDate,
        existing: List<Pair<LocalTime, List<Int>>> = emptyList(),
    ): ReminderSuggestion? {
        val from = today.minusDays(WINDOW_DAYS)
        val recent = sessionStarts.filter { !it.toLocalDate().isBefore(from) && !it.toLocalDate().isAfter(today) }
        if (recent.size < MIN_SESSIONS) return null

        val days = recent.groupingBy { it.dayOfWeek.value }.eachCount()
            .filterValues { it >= MIN_SESSIONS_PER_DAY }
            .keys.sorted()
        if (days.isEmpty()) return null

        // Median start on the chosen days only, so a one-off Sunday morning doesn't drag it.
        val minutes = recent.filter { it.dayOfWeek.value in days }
            .map { it.hour * 60 + it.minute }
            .sorted()
        val median = minutes[minutes.size / 2]
        val typical = roundDown(median + ROUND_MINUTES / 2)
        var suggested = roundDown(median - LEAD_MINUTES.toInt())
        if (suggested < 0) suggested = 0
        var time = LocalTime.of(suggested / 60, suggested % 60)
        if (ReminderSmartRules.isQuiet(time)) {
            time = if (time.isBefore(ReminderSmartRules.QUIET_END)) ReminderSmartRules.QUIET_END else LATEST
        }

        val covered = existing.any { (t, d) -> t == time && d.containsAll(days) }
        if (covered) return null
        return ReminderSuggestion(
            time = time,
            days = days,
            typicalStart = LocalTime.of((typical / 60) % 24, typical % 60),
            sessionCount = recent.size,
        )
    }

    private fun roundDown(minuteOfDay: Int): Int = (minuteOfDay / ROUND_MINUTES) * ROUND_MINUTES
}
