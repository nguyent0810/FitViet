package com.fitviet.app.domain

import com.fitviet.app.data.local.entity.MealEntity
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToInt

/** One day of the "Tuần này" card. [logged] is true when the day has at least one entry. */
data class NutritionWeekDay(
    val epochDay: Long,
    val kcal: Int,
    val proteinG: Int,
    val logged: Boolean,
    /** After today: drawn as an empty slot, never counted. */
    val isFuture: Boolean,
)

/**
 * W2-J — a Monday-to-Sunday week of the food log. Averages only count days that have entries: a
 * day the user did not log is "unknown", not "ate nothing", so it never drags the average to 0.
 */
data class NutritionWeekSummary(
    val weekStart: Long,
    val days: List<NutritionWeekDay>,
    /** Days with at least one entry (future days never count). */
    val loggedDays: Int,
    /** Days of the week up to today (7 for a past week): the denominator of "4/5 ngày". */
    val elapsedDays: Int,
    /** Average kcal over [loggedDays]; null when nothing was logged. */
    val avgKcal: Int?,
    val avgProteinG: Int?,
) {
    val weekEnd: Long get() = weekStart + 6
    fun contains(epochDay: Long): Boolean = epochDay in weekStart..weekEnd
}

object NutritionWeek {
    /** The Monday of [epochDay]'s week. */
    fun weekStart(epochDay: Long): Long =
        epochDay - (LocalDate.ofEpochDay(epochDay).dayOfWeek.value - DayOfWeek.MONDAY.value)

    /** Summarises [meals] (any days; only [weekStart]..+6 are used) as of [todayEpochDay]. */
    fun summarize(meals: List<MealEntity>, weekStart: Long, todayEpochDay: Long): NutritionWeekSummary {
        val byDay = meals.asSequence()
            .filter { it.deletedAt == null && it.epochDay in weekStart..weekStart + 6 }
            .groupBy { it.epochDay }
        val days = (0L..6L).map { offset ->
            val day = weekStart + offset
            val entries = if (day > todayEpochDay) emptyList() else byDay[day].orEmpty()
            NutritionWeekDay(
                epochDay = day,
                kcal = entries.sumOf { it.kcal },
                proteinG = entries.sumOf { it.proteinG },
                logged = entries.isNotEmpty(),
                isFuture = day > todayEpochDay,
            )
        }
        val logged = days.filter { it.logged }
        return NutritionWeekSummary(
            weekStart = weekStart,
            days = days,
            loggedDays = logged.size,
            elapsedDays = days.count { !it.isFuture },
            avgKcal = logged.takeIf { it.isNotEmpty() }?.let { l -> (l.sumOf { it.kcal }.toDouble() / l.size).roundToInt() },
            avgProteinG = logged.takeIf { it.isNotEmpty() }?.let { l -> (l.sumOf { it.proteinG }.toDouble() / l.size).roundToInt() },
        )
    }
}

/**
 * W2-J — how the calorie ring reads. [DEFICIT_OR_MAINTAIN] is the classic "còn … kcal"; for the
 * "Tăng cân" goal ([SURPLUS]) the target is a minimum to reach, so the copy becomes "còn thiếu … để
 * đạt" and going past it is good news, never a warning.
 */
enum class KcalRingMode { DEFICIT_OR_MAINTAIN, SURPLUS }

/** What the line under the ring says, derived once so the screen and tests agree. */
sealed interface KcalStatus {
    /** Below the target in the normal mode: "Còn X kcal". */
    data class Remaining(val kcal: Int) : KcalStatus
    /** Over the target in the normal mode: "Vượt X kcal" (neutral, not red). */
    data class Over(val kcal: Int) : KcalStatus
    /** Below the target in surplus mode: "Còn thiếu X kcal để đạt mục tiêu". */
    data class Short(val kcal: Int) : KcalStatus
    /** At or past the target in surplus mode: "Đã đạt mục tiêu" (+X when over). */
    data class Reached(val extraKcal: Int) : KcalStatus

    companion object {
        fun of(totals: NutritionTotals, targets: NutritionTargets, mode: KcalRingMode): KcalStatus {
            val remaining = totals.remainingKcal(targets)
            return when (mode) {
                KcalRingMode.DEFICIT_OR_MAINTAIN -> if (remaining >= 0) Remaining(remaining) else Over(-remaining)
                KcalRingMode.SURPLUS -> if (remaining > 0) Short(remaining) else Reached(-remaining)
            }
        }
    }
}
