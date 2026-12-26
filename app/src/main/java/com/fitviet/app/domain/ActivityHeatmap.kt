package com.fitviet.app.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** One day of the activity heat calendar (W2-H). */
data class HeatDay(
    val date: LocalDate,
    val sessions: Int,
    val volumeKg: Double,
    /** 0 = rest day, 1..[ActivityHeatmapCalculator.LEVELS] = how hard the day was relative to the user's own days. */
    val level: Int,
    /** After today: drawn as an empty slot, not as a rest day. */
    val isFuture: Boolean,
)

/**
 * A GitHub-style calendar: [weeks] columns, Monday first, oldest week first, ending with the week
 * that contains [today]. Every column has exactly 7 days.
 */
data class ActivityHeatmap(
    val today: LocalDate,
    val weeks: List<List<HeatDay>>,
    val activeDays: Int,
    val sessions: Int,
    val totalVolumeKg: Double,
    /** Month with the most training days in the window, null when there is none. */
    val busiestMonth: YearMonth?,
    val busiestMonthDays: Int,
    /** Longest run of consecutive weeks with at least one session, inside the window. */
    val longestWeekRun: Int,
) {
    val isEmpty: Boolean get() = activeDays == 0
    fun day(date: LocalDate): HeatDay? = weeks.asSequence().flatten().firstOrNull { it.date == date }
}

object ActivityHeatmapCalculator {
    const val LEVELS = 4
    const val DEFAULT_WEEKS = 52

    /**
     * Levels are relative to the user's own active days (quartiles of daily volume), so a beginner's
     * calendar fills up as nicely as a powerlifter's. A day with a session but no load (cardio,
     * mobility, bodyweight logged without kg) is level 1: it still counts as showing up.
     */
    fun build(sessions: List<ProgressSession>, today: LocalDate, weeks: Int = DEFAULT_WEEKS): ActivityHeatmap {
        require(weeks > 0)
        val lastMonday = today.with(DayOfWeek.MONDAY)
        val firstMonday = lastMonday.minusWeeks((weeks - 1).toLong())
        val lastSunday = lastMonday.plusDays(6)
        val inWindow = sessions.filter { !it.date.isBefore(firstMonday) && !it.date.isAfter(today) }
        val byDay = inWindow.groupBy { it.date }
        val dayVolume = byDay.mapValues { (_, list) -> list.sumOf { it.volumeKg.coerceAtLeast(0.0) } }
        val thresholds = levelThresholds(dayVolume.values.filter { it > 0 })

        val columns = (0 until weeks).map { w ->
            val monday = firstMonday.plusWeeks(w.toLong())
            (0..6).map { d ->
                val date = monday.plusDays(d.toLong())
                val count = byDay[date]?.size ?: 0
                val volume = dayVolume[date] ?: 0.0
                HeatDay(
                    date = date,
                    sessions = count,
                    volumeKg = volume,
                    level = if (count == 0) 0 else levelFor(volume, thresholds),
                    isFuture = date.isAfter(today),
                )
            }
        }
        check(columns.last().last().date == lastSunday)

        val activeDates = byDay.keys
        val monthDays = activeDates.groupingBy { YearMonth.from(it) }.eachCount()
        val busiest = monthDays.entries.maxWithOrNull(compareBy<Map.Entry<YearMonth, Int>> { it.value }.thenBy { it.key })
        return ActivityHeatmap(
            today = today,
            weeks = columns,
            activeDays = activeDates.size,
            sessions = inWindow.size,
            totalVolumeKg = dayVolume.values.sum(),
            busiestMonth = busiest?.key,
            busiestMonthDays = busiest?.value ?: 0,
            longestWeekRun = longestRun(columns.map { week -> week.any { it.sessions > 0 } }),
        )
    }

    /**
     * Upper bounds for levels 1..3 (level 4 is everything above): the 25th, 50th and 75th percentile
     * of the positive daily volumes. Empty when there are no loaded days.
     */
    fun levelThresholds(positiveVolumes: Collection<Double>): List<Double> {
        if (positiveVolumes.isEmpty()) return emptyList()
        val sorted = positiveVolumes.sorted()
        return listOf(0.25, 0.5, 0.75).map { q -> percentile(sorted, q) }
    }

    /** Level 1..[LEVELS] for an active day. Zero volume is level 1. */
    fun levelFor(volumeKg: Double, thresholds: List<Double>): Int {
        if (volumeKg <= 0.0 || thresholds.isEmpty()) return 1
        val distinct = thresholds.distinct()
        // All loaded days equal (or a single loaded day): show them at the top level.
        if (distinct.size == 1 && volumeKg >= distinct[0]) return LEVELS
        return when {
            volumeKg <= thresholds[0] -> 1
            volumeKg <= thresholds[1] -> 2
            volumeKg <= thresholds[2] -> 3
            else -> 4
        }
    }

    private fun percentile(sorted: List<Double>, q: Double): Double {
        if (sorted.size == 1) return sorted[0]
        val pos = q * (sorted.size - 1)
        val lo = pos.toInt()
        val hi = minOf(lo + 1, sorted.lastIndex)
        return sorted[lo] + (sorted[hi] - sorted[lo]) * (pos - lo)
    }

    private fun longestRun(flags: List<Boolean>): Int {
        var best = 0
        var run = 0
        flags.forEach { if (it) { run++; best = maxOf(best, run) } else run = 0 }
        return best
    }

    /** Whole weeks between two Mondays; used by the UI to place month labels. */
    fun weekIndexOf(heatmap: ActivityHeatmap, date: LocalDate): Int {
        val first = heatmap.weeks.first().first().date
        return (ChronoUnit.DAYS.between(first, date) / 7).toInt()
    }

    /** Column index where each month first appears (its first Monday-week), oldest first. */
    fun monthStarts(heatmap: ActivityHeatmap): List<Pair<Int, YearMonth>> {
        val result = mutableListOf<Pair<Int, YearMonth>>()
        var previous: YearMonth? = null
        heatmap.weeks.forEachIndexed { index, week ->
            val month = YearMonth.from(week.first().date)
            if (month != previous) {
                // Skip a partial first column so labels never overlap at the left edge.
                if (index != 0 || week.first().date.dayOfMonth <= 7) result += index to month
                previous = month
            }
        }
        return result
    }
}
