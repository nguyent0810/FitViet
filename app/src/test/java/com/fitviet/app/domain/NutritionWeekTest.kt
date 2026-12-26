package com.fitviet.app.domain

import com.fitviet.app.data.local.entity.MealEntity
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NutritionWeekTest {
    // Monday 21 Dec 2026 .. Sunday 27 Dec 2026.
    private val monday = LocalDate.of(2026, 12, 21).toEpochDay()

    private fun meal(day: Long, kcal: Int, protein: Int = 0, deletedAt: Long? = null) =
        MealEntity(epochDay = day, slot = "Bữa trưa", nameVi = "x", kcal = kcal, proteinG = protein, carbG = 0, fatG = 0, deletedAt = deletedAt)

    @Test
    fun `week starts on Monday for every day of the week`() {
        (0L..6L).forEach { assertEquals(monday, NutritionWeek.weekStart(monday + it)) }
        assertEquals(monday + 7, NutritionWeek.weekStart(monday + 7))
    }

    @Test
    fun `days without entries are not counted as zero in the averages`() {
        val meals = listOf(
            meal(monday, 1500, 100),
            meal(monday, 500, 20), // Monday 2000 kcal, 120 g
            meal(monday + 2, 2400, 140), // Wednesday
        )
        val week = NutritionWeek.summarize(meals, monday, todayEpochDay = monday + 4)
        assertEquals(2, week.loggedDays)
        assertEquals(5, week.elapsedDays)
        assertEquals(2200, week.avgKcal)
        assertEquals(130, week.avgProteinG)
        assertEquals(listOf(true, false, true, false, false, false, false), week.days.map { it.logged })
        assertEquals(listOf(false, false, false, false, false, true, true), week.days.map { it.isFuture })
    }

    @Test
    fun `nothing logged gives no averages`() {
        val week = NutritionWeek.summarize(emptyList(), monday, todayEpochDay = monday + 6)
        assertEquals(0, week.loggedDays)
        assertEquals(7, week.elapsedDays)
        assertNull(week.avgKcal)
        assertNull(week.avgProteinG)
    }

    @Test
    fun `deleted entries, other weeks and future days are ignored`() {
        val meals = listOf(
            meal(monday, 800, deletedAt = 5L),
            meal(monday - 1, 3000),
            meal(monday + 7, 3000),
            meal(monday + 1, 1800, 90),
            meal(monday + 5, 999), // after "today"
        )
        val week = NutritionWeek.summarize(meals, monday, todayEpochDay = monday + 3)
        assertEquals(1, week.loggedDays)
        assertEquals(1800, week.avgKcal)
        assertFalse(week.days[0].logged)
        assertEquals(0, week.days[5].kcal)
        assertTrue(week.contains(monday + 6))
        assertFalse(week.contains(monday + 7))
    }

    @Test
    fun `averages round to the nearest kcal`() {
        val week = NutritionWeek.summarize(listOf(meal(monday, 1001), meal(monday + 1, 1000)), monday, monday + 6)
        assertEquals(1001, week.avgKcal) // 1000.5 rounds half up
    }

    // ---- Ring copy ----

    private val target = NutritionTargets(kcal = 2500, proteinG = 140, carbG = 300, fatG = 70)

    @Test
    fun `normal mode says remaining, then over`() {
        assertEquals(KcalStatus.Remaining(500), KcalStatus.of(NutritionTotals(kcal = 2000), target, KcalRingMode.DEFICIT_OR_MAINTAIN))
        assertEquals(KcalStatus.Remaining(0), KcalStatus.of(NutritionTotals(kcal = 2500), target, KcalRingMode.DEFICIT_OR_MAINTAIN))
        assertEquals(KcalStatus.Over(300), KcalStatus.of(NutritionTotals(kcal = 2800), target, KcalRingMode.DEFICIT_OR_MAINTAIN))
    }

    @Test
    fun `surplus mode says still short, then reached`() {
        assertEquals(KcalStatus.Short(500), KcalStatus.of(NutritionTotals(kcal = 2000), target, KcalRingMode.SURPLUS))
        assertEquals(KcalStatus.Reached(0), KcalStatus.of(NutritionTotals(kcal = 2500), target, KcalRingMode.SURPLUS))
        assertEquals(KcalStatus.Reached(300), KcalStatus.of(NutritionTotals(kcal = 2800), target, KcalRingMode.SURPLUS))
    }
}
