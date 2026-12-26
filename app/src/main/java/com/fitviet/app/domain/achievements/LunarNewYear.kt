package com.fitviet.app.domain.achievements

import java.time.LocalDate

/**
 * Mùng 1 Tết (Vietnamese lunar new year) by Gregorian year. A lookup table, not an astronomical
 * calculation: the app only needs the dates people actually train on, and a table is checkable.
 * Years outside the table simply never match.
 */
object LunarNewYear {
    private val FIRST_DAY: Map<Int, LocalDate> = listOf(
        "2015-02-19", "2016-02-08", "2017-01-28", "2018-02-16", "2019-02-05",
        "2020-01-25", "2021-02-12", "2022-02-01", "2023-01-22", "2024-02-10",
        "2025-01-29", "2026-02-17", "2027-02-06", "2028-01-26", "2029-02-13",
        "2030-02-03", "2031-01-23", "2032-02-11", "2033-01-31", "2034-02-19",
        "2035-02-08", "2036-01-28", "2037-02-15", "2038-02-04", "2039-01-24",
        "2040-02-12",
    ).map(LocalDate::parse).associateBy { it.year }

    /** Days of Tết that count: mùng 1, 2 and 3. */
    const val TET_DAYS = 3

    fun firstDay(year: Int): LocalDate? = FIRST_DAY[year]

    /** True on mùng 1–3 Tết. */
    fun isTet(date: LocalDate): Boolean {
        val first = FIRST_DAY[date.year] ?: return false
        return !date.isBefore(first) && date.isBefore(first.plusDays(TET_DAYS.toLong()))
    }
}
