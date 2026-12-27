package com.fitviet.app.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MuscleMapTest {
    private val today = LocalDate.of(2026, 12, 23)

    @Test
    fun `every seed muscle label maps to at least one region`() {
        val labels = listOf(
            "Đùi trước · chính", "Ngực · chính", "Vai · chính", "Tay sau · chính", "Bụng · chính", "Tay trước · chính",
            "Mông · chính", "Cẳng tay · chính", "Đùi sau · chính", "Xô · chính", "Lưng giữa · chính", "Lưng dưới · chính",
            "Bắp chân · chính", "Cầu vai · chính", "Vai trước · chính", "Vai giữa · chính", "Háng · chính",
            "Đùi sau", "Mông", "Vai", "Bắp chân", "Tay sau", "Lưng dưới", "Tay trước", "Cẳng tay", "Ngực", "Lưng giữa",
            "Đùi trước", "Bụng", "Xô", "Cầu vai", "Vai trước", "Vai giữa", "Háng",
        )
        labels.forEach { assertTrue("unmapped: $it", MuscleRegion.fromLabel(it).isNotEmpty()) }
        assertEquals(setOf(MuscleRegion.QUADS), MuscleRegion.fromLabel("Đùi trước · chính"))
        assertEquals(setOf(MuscleRegion.FRONT_DELTS, MuscleRegion.SIDE_DELTS, MuscleRegion.REAR_DELTS), MuscleRegion.fromLabel("Vai"))
        assertTrue(MuscleRegion.fromLabel("Toàn thân · chính").isEmpty())
        // R2 fix: labels without a shape of their own land on the nearest region.
        assertEquals(setOf(MuscleRegion.CALVES), MuscleRegion.fromLabel("Cơ chày trước · chính"))
        assertEquals(setOf(MuscleRegion.CHEST), MuscleRegion.fromLabel("Cơ răng cưa trước · chính"))
        assertEquals(setOf(MuscleRegion.REAR_DELTS), MuscleRegion.fromLabel("Cơ chóp xoay"))
    }

    @Test
    fun `primary regions fall back to the exercise group`() {
        assertEquals(setOf(MuscleRegion.HAMSTRINGS), MuscleRegion.primaryOf("Đùi sau · chính", "LEGS"))
        assertEquals(MuscleRegion.ofGroup(MuscleGroup.LEGS), MuscleRegion.primaryOf("Toàn thân · chính", "LEGS"))
        assertTrue(MuscleRegion.primaryOf("", "CARDIO").isEmpty())
        assertTrue(MuscleRegion.primaryOf("", "NOT_A_GROUP").isEmpty())
    }

    @Test
    fun `every region belongs to a body muscle group`() {
        val bodyGroups = MuscleRegion.entries.map { it.group }.toSet()
        assertTrue(MuscleGroup.CARDIO !in bodyGroups && MuscleGroup.STRETCHING !in bodyGroups && MuscleGroup.FUNCTIONAL !in bodyGroups)
        assertEquals(9, bodyGroups.size)
    }

    @Test
    fun `build counts sets per region and lists exercises by sets`() {
        val bench = setOf(MuscleRegion.CHEST)
        val sets = List(3) { MuscleMapSet(1, "Đẩy ngực", today.minusDays(2), bench) } +
            List(5) { MuscleMapSet(2, "Đẩy ngực dốc", today, bench) } +
            List(2) { MuscleMapSet(3, "Nhún vai", today.minusDays(10), setOf(MuscleRegion.TRAPS)) }
        val data = MuscleMapCalculator.build(sets, today)
        val chest = data.load(MuscleRegion.CHEST)
        assertEquals(8, chest.sets)
        assertEquals(today, chest.lastTrained)
        assertEquals(listOf(2L, 1L), chest.exercises.map { it.exerciseId })
        assertEquals(8, data.maxSets)
        assertEquals(listOf(MuscleRegion.CHEST, MuscleRegion.TRAPS), data.ranked.map { it.region })
        assertEquals(MuscleRegion.entries.size - 2, data.untrained.size)
        assertEquals(4, data.level(MuscleRegion.CHEST, MuscleMapMode.SETS))
        assertEquals(1, data.level(MuscleRegion.TRAPS, MuscleMapMode.SETS)) // 2 of 8 = 25 %
        assertEquals(1, data.level(MuscleRegion.TRAPS, MuscleMapMode.RECENCY)) // 10 days ago
        assertEquals(4, data.level(MuscleRegion.CHEST, MuscleMapMode.RECENCY))
        assertEquals(0, data.level(MuscleRegion.CALVES, MuscleMapMode.RECENCY))
    }

    @Test
    fun `sets level buckets by share of the busiest region`() {
        assertEquals(0, MuscleMapCalculator.setsLevel(0, 10))
        assertEquals(0, MuscleMapCalculator.setsLevel(3, 0))
        assertEquals(1, MuscleMapCalculator.setsLevel(1, 10))
        assertEquals(1, MuscleMapCalculator.setsLevel(25, 100))
        assertEquals(2, MuscleMapCalculator.setsLevel(26, 100))
        assertEquals(2, MuscleMapCalculator.setsLevel(50, 100))
        assertEquals(3, MuscleMapCalculator.setsLevel(75, 100))
        assertEquals(4, MuscleMapCalculator.setsLevel(76, 100))
        assertEquals(4, MuscleMapCalculator.setsLevel(10, 10))
    }

    @Test
    fun `recency buckets and their levels`() {
        assertEquals(Recency.TODAY_OR_YESTERDAY, MuscleMapCalculator.recency(today, today))
        assertEquals(Recency.TODAY_OR_YESTERDAY, MuscleMapCalculator.recency(today.minusDays(1), today))
        assertEquals(Recency.TWO_TO_THREE_DAYS, MuscleMapCalculator.recency(today.minusDays(3), today))
        assertEquals(Recency.FOUR_TO_SEVEN_DAYS, MuscleMapCalculator.recency(today.minusDays(7), today))
        assertEquals(Recency.OVER_A_WEEK, MuscleMapCalculator.recency(today.minusDays(8), today))
        assertEquals(Recency.NOT_IN_RANGE, MuscleMapCalculator.recency(null, today))
        assertEquals(listOf(4, 3, 2, 1, 0), Recency.entries.map { MuscleMapCalculator.recencyLevel(it) })
    }

    @Test
    fun `exercise regions split primary and secondary without overlap`() {
        val (primary, secondary) = MuscleMapCalculator.exerciseRegions("Ngực · chính", listOf("Vai trước", "Tay sau", "Ngực"), "CHEST")
        assertEquals(setOf(MuscleRegion.CHEST), primary)
        assertEquals(setOf(MuscleRegion.FRONT_DELTS, MuscleRegion.TRICEPS), secondary)
    }
}
