package com.fitviet.app.domain

import java.time.DayOfWeek
import java.time.LocalDate

/** One of the 7 circles on Home's "Tuần này" card. A trained day is [DONE] (or [TODAY_DONE]) even when
 * paused; an untrained paused day is [PAUSED]; days after today are [UPCOMING]; any other past day
 * without a session is [EMPTY] (a rest day and a skipped day look the same: no guilt). */
enum class WeekDayCellState { TODAY_DONE, TODAY_PENDING, DONE, EMPTY, UPCOMING, PAUSED }

data class WeekDayCell(val date: LocalDate, val state: WeekDayCellState)

/**
 * W1-C — the circles show the calendar week (Monday to Sunday), the same week the week streak and the
 * ring judge, so "2/4 buổi" and the ticks always agree. (Before W1-C they showed the trailing 7 days.)
 */
object WeekDayCellCalculator {
    fun compute(today: LocalDate, trainedDates: Set<LocalDate>, pauses: List<StreakPause> = emptyList()): List<WeekDayCell> {
        val monday = today.with(DayOfWeek.MONDAY)
        return (0L until 7L).map { offset ->
            val date = monday.plusDays(offset)
            val isDone = date in trainedDates
            val state = when {
                date == today && isDone -> WeekDayCellState.TODAY_DONE
                isDone -> WeekDayCellState.DONE
                pauses.any { it.covers(date) } -> WeekDayCellState.PAUSED
                date == today -> WeekDayCellState.TODAY_PENDING
                date.isAfter(today) -> WeekDayCellState.UPCOMING
                else -> WeekDayCellState.EMPTY
            }
            WeekDayCell(date, state)
        }
    }
}
