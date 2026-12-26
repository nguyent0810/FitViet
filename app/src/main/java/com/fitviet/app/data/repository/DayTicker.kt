package com.fitviet.app.data.repository

import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Longest the ticker trusts a coroutine `delay` before reading the wall clock again. */
internal const val DAY_TICKER_RECHECK_MILLIS = 60_000L

/**
 * Emits today's date, then the new date each time the local day changes — shared by repositories
 * whose "today"-relative queries would otherwise freeze at whatever date they were first collected
 * on (see Gate 3 PROGRESS.md). DST-safe: uses `ZonedDateTime`/`Duration`, not naive `LocalDateTime`.
 *
 * W3-D: it re-reads the wall clock at least every [DAY_TICKER_RECHECK_MILLIS] instead of sleeping
 * straight to midnight. A coroutine `delay` counts monotonic time, which stops while the device
 * sleeps and ignores wall-clock jumps (network time sync, an emulator resuming), so a single long
 * sleep could leave Home on yesterday's day key while Nutrition logged under today. Collectors only
 * see a value when the date actually changes.
 */
internal fun dayTicker(zone: ZoneId, now: () -> ZonedDateTime = { ZonedDateTime.now(zone) }): Flow<LocalDate> = flow {
    var last: LocalDate? = null
    while (true) {
        val current = now()
        val today = current.toLocalDate()
        if (today != last) {
            emit(today)
            last = today
        }
        val nextMidnight = today.plusDays(1).atStartOfDay(zone)
        val untilMidnight = Duration.between(current, nextMidnight).toMillis()
        delay(untilMidnight.coerceIn(1_000, DAY_TICKER_RECHECK_MILLIS))
    }
}
