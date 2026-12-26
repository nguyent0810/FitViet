package com.fitviet.app.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

/**
 * The Progress tab's time window (4 weeks / 12 weeks / everything). Windows are whole Monday-start
 * weeks ending with the current week, so the volume chart's buckets and every other section
 * (PR trends, muscle balance, body chart) agree on where "the window" starts.
 */
enum class ProgressRange(val weeks: Int?) {
    FOUR_WEEKS(4),
    TWELVE_WEEKS(12),
    ALL(null),
    ;

    /** First day inside the window, or null for [ALL] (no lower bound). */
    fun startDate(today: LocalDate): LocalDate? =
        weeks?.let { today.with(DayOfWeek.MONDAY).minusWeeks((it - 1).toLong()) }

    /** Lower bound for `SetLogDao.observeCompletedSetBreakdown`: start of [startDate] in [zone], or 0
     * for [ALL]. Keeps the 4/12-week views from loading every set ever logged. */
    fun sinceMillis(today: LocalDate, zone: ZoneId): Long =
        startDate(today)?.atStartOfDay(zone)?.toInstant()?.toEpochMilli() ?: 0L
}
