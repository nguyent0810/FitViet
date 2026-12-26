package com.fitviet.app.domain

import com.fitviet.app.data.local.entity.FoodEntity
import com.fitviet.app.data.local.entity.MealEntity
import com.fitviet.app.data.local.seed.BundledFood
import com.fitviet.app.util.VietnameseText
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PortionSizeTest {

    private fun food(category: String, unit: String?, servingG: Double? = 450.0, kcal: Int = 100) = FoodEntity(
        id = 1,
        nameVi = "Phở bò",
        nameEn = "",
        category = category,
        descriptionVi = "",
        kcalPer100g = kcal,
        proteinG = 6.0,
        carbG = 12.0,
        fatG = 3.0,
        normalizedName = "pho bo",
        servingSizeG = servingG,
        servingUnit = unit,
    )

    @Test
    fun `sizes are three quarters, one and a third more of the standard serving`() {
        assertEquals(0.75, PortionSize.SMALL.factor, 0.0)
        assertEquals(1.0, PortionSize.MEDIUM.factor, 0.0)
        assertEquals(1.3, PortionSize.LARGE.factor, 0.0)
    }

    @Test
    fun `a size scales grams and kcal from the standard serving`() {
        val pho = food("Phở, bún, mì", "1 tô")
        val small = PortionSize.portion(PortionSize.SMALL)
        val large = PortionSize.portion(PortionSize.LARGE)
        assertEquals(337.5, FoodPortions.grams(pho, small), 1e-9)
        assertEquals(338, FoodPortions.totals(pho, small).kcal)
        assertEquals(585.0, FoodPortions.grams(pho, large), 1e-9)
        assertEquals(585, FoodPortions.totals(pho, large).kcal)
        assertEquals(450, FoodPortions.totals(pho, PortionSize.portion(PortionSize.MEDIUM)).kcal)
    }

    @Test
    fun `a sized entry stays a servings entry so the grams stay editable`() {
        val pho = food("Phở, bún, mì", "1 tô")
        val entry = FoodPortions.entry(pho, PortionSize.portion(PortionSize.LARGE), MealSlot.LUNCH, 10)
        assertEquals(1.3, entry.servings!!, 0.0)
        assertEquals(585.0, entry.grams!!, 1e-9)
        assertEquals(PortionSize.LARGE, PortionSize.of(entry.servings!!))
        // Editing the grams afterwards is a plain grams portion.
        val edited = FoodPortions.reportion(entry, pho, FoodPortion.Grams(500.0))
        assertNull(edited.servings)
        assertEquals(500, edited.kcal)
    }

    @Test
    fun `applies to bowl and plate dishes only`() {
        assertTrue(PortionSize.appliesTo(food("Phở, bún, mì", "1 tô")))
        assertTrue(PortionSize.appliesTo(food("Cơm", "1 đĩa")))
        assertTrue(PortionSize.appliesTo(food("Xôi & cháo", "1 bát")))
        assertTrue(PortionSize.appliesTo(food("Canh, súp & lẩu", "1 chén")))
        assertFalse(PortionSize.appliesTo(food("Phở, bún, mì", "1 phần (6 cuốn)")))
        assertFalse(PortionSize.appliesTo(food("Thịt", "1 phần")))
        assertFalse(PortionSize.appliesTo(food("Đồ uống", "1 ly")))
        assertFalse(PortionSize.appliesTo(food("Cơm", "1 đĩa", servingG = null)))
        assertFalse(PortionSize.appliesTo(food("Món của tôi", "1 tô")))
    }

    @Test
    fun `of matches exact factors only`() {
        assertEquals(PortionSize.SMALL, PortionSize.of(0.75))
        assertEquals(PortionSize.MEDIUM, PortionSize.of(1.0))
        assertNull(PortionSize.of(1.5))
        assertNull(PortionSize.of(0.5))
    }

    // ---- The bundled dataset ----

    private val bundled: List<FoodEntity> =
        BundledFood.parseAll(File("src/main/assets/foods/vn_foods.json").readText()).mapIndexed { i, f -> f.toEntity().copy(id = i + 1L) }

    @Test
    fun `phở, bún, cơm đĩa and cháo in the dataset get sizes`() {
        val sized = bundled.filter(PortionSize::appliesTo)
        assertTrue("only ${sized.size} sized foods", sized.size >= 60)
        listOf("pho bo tai", "com tam").forEach { key ->
            assertTrue(key, sized.any { VietnameseText.normalize(it.nameVi).startsWith(key) })
        }
        assertFalse(sized.any { it.category == "Đồ uống" || it.category == "Thịt" })
    }

    @Test
    fun `searching pho bo over the whole dataset is fast and finds Phở bò`() {
        assertTrue("dataset has ${bundled.size} foods", bundled.size >= 400)
        repeat(20) { FoodSearch.rank(bundled, "pho bo") } // JIT warm-up, as on a running device
        val runs = (1..10).map {
            val start = System.nanoTime()
            val result = FoodSearch.rank(bundled, "pho bo")
            val ms = (System.nanoTime() - start) / 1_000_000.0
            assertTrue(result.first().nameVi, VietnameseText.normalize(result.first().nameVi).startsWith("pho bo"))
            ms
        }
        val median = runs.sorted()[runs.size / 2]
        assertTrue("median search took $median ms", median < 100.0)
    }

    // ---- Copy a whole day ----

    @Test
    fun `copyDay keeps slots and portions with a new identity`() {
        val source = listOf(
            MealEntity(id = 1, epochDay = 5, slot = "Bữa sáng", nameVi = "Phở", kcal = 450, proteinG = 27, carbG = 54, fatG = 13, servings = 1.3),
            MealEntity(id = 2, epochDay = 5, slot = "Bữa tối", nameVi = "Cơm", kcal = 600, proteinG = 30, carbG = 80, fatG = 15),
            MealEntity(id = 3, epochDay = 5, slot = "Bữa tối", nameVi = "Xoá", kcal = 10, proteinG = 0, carbG = 0, fatG = 0, deletedAt = 9),
        )
        val copies = DayLog.copyDay(source, sourceDay = 5, targetDay = 8, nowMillis = 99)
        assertEquals(listOf("Phở", "Cơm"), copies.map { it.nameVi })
        assertEquals(listOf("Bữa sáng", "Bữa tối"), copies.map { it.slot })
        copies.forEach {
            assertEquals(0L, it.id)
            assertEquals(8L, it.epochDay)
            assertEquals(99L, it.updatedAt)
        }
        assertEquals(1.3, copies[0].servings!!, 0.0)
        copies.zip(source).forEach { (copy, original) -> assertNotEquals(original.uuid, copy.uuid) }
        assertTrue(DayLog.copyDay(source, 5, 5, 99).isEmpty())
    }
}
