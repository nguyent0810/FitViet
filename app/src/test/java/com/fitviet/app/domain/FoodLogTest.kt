package com.fitviet.app.domain

import com.fitviet.app.data.local.entity.FoodEntity
import com.fitviet.app.data.local.entity.MealEntity
import com.fitviet.app.util.VietnameseText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodLogTest {

    private fun food(
        id: Long,
        name: String,
        kcal: Int = 100,
        p: Double = 10.0,
        c: Double = 10.0,
        f: Double = 2.0,
        servingG: Double? = null,
        unit: String? = null,
        favorite: Boolean = false,
        lastUsed: Long? = null,
        nameEn: String = "",
    ) = FoodEntity(
        id = id,
        nameVi = name,
        nameEn = nameEn,
        category = "",
        descriptionVi = "",
        kcalPer100g = kcal,
        proteinG = p,
        carbG = c,
        fatG = f,
        normalizedName = VietnameseText.normalize(name),
        servingSizeG = servingG,
        servingUnit = unit,
        isFavorite = favorite,
        lastUsedAt = lastUsed,
    )

    private fun meal(slot: String, name: String = "x", kcal: Int = 100, day: Long = 10, foodId: Long? = null) =
        MealEntity(epochDay = day, slot = slot, nameVi = name, kcal = kcal, proteinG = 5, carbG = 10, fatG = 2, foodId = foodId)

    // ---- Search ----

    @Test
    fun `accent-free query finds the accented name`() {
        val foods = listOf(food(1, "Phở bò"), food(2, "Bánh mì"), food(3, "Cơm tấm sườn"))
        assertEquals(listOf("Phở bò"), FoodSearch.rank(foods, "pho bo").map { it.nameVi })
        assertEquals(listOf("Cơm tấm sườn"), FoodSearch.rank(foods, "com tam").map { it.nameVi })
        assertEquals(listOf("Phở bò"), FoodSearch.rank(foods, "PHỞ").map { it.nameVi })
    }

    @Test
    fun `đ is matched by d`() {
        val foods = listOf(food(1, "Đậu hũ chiên"))
        assertEquals(1, FoodSearch.rank(foods, "dau hu").size)
    }

    @Test
    fun `exact beats prefix beats word prefix beats substring`() {
        val foods = listOf(
            food(1, "Bún gà"), // substring "ga" only inside a word? no: word prefix of "gà"
            food(2, "Gà luộc"), // name prefix
            food(3, "Gà"), // exact
            food(4, "Trứng gàu"), // word prefix too ("gàu" starts with "ga")
            food(5, "Rau má"), // contains? no
            food(6, "Mì gói hảo hảo"), // no
            food(7, "Sữa đậu nành gạo"), // word prefix "gao"
            food(8, "Bánh xèo"), // no
            food(9, "Rượu nếp cẩm"), // no
            food(10, "Nagasaki cake"), // substring only ("naga" contains "ga")
        )
        val ranked = FoodSearch.rank(foods, "ga").map { it.id }
        assertEquals(3L, ranked[0])
        assertEquals(2L, ranked[1])
        assertEquals(10L, ranked.last())
        assertTrue(ranked.containsAll(listOf(1L, 4L, 7L)))
        assertTrue(5L !in ranked && 8L !in ranked)
    }

    @Test
    fun `within a tier favourites then recent come first`() {
        val foods = listOf(
            food(1, "Cơm trắng"),
            food(2, "Cơm chiên", lastUsed = 500),
            food(3, "Cơm gà", favorite = true),
            food(4, "Cơm tấm", lastUsed = 900),
        )
        assertEquals(listOf(3L, 4L, 2L, 1L), FoodSearch.rank(foods, "com").map { it.id })
    }

    @Test
    fun `words match in any order and English names match last`() {
        val foods = listOf(food(1, "Ức gà luộc", nameEn = "Boiled chicken breast"), food(2, "Thịt bò", nameEn = "Beef"))
        assertEquals(listOf(1L), FoodSearch.rank(foods, "ga uc").map { it.id })
        assertEquals(listOf(1L), FoodSearch.rank(foods, "chicken").map { it.id })
    }

    @Test
    fun `blank query returns nothing`() {
        assertTrue(FoodSearch.rank(listOf(food(1, "Phở")), "   ").isEmpty())
    }

    // ---- Portions ----

    @Test
    fun `grams portion scales per-100g values`() {
        val rice = food(1, "Cơm", kcal = 130, p = 2.7, c = 28.0, f = 0.3)
        val t = FoodPortions.totals(rice, FoodPortion.Grams(250.0))
        assertEquals(NutritionTotals(325, 7, 70, 1), t)
    }

    @Test
    fun `servings use the food's serving size`() {
        val pho = food(1, "Phở bò", kcal = 100, p = 6.0, c = 12.0, f = 3.0, servingG = 450.0, unit = "tô")
        assertEquals(450.0, FoodPortions.grams(pho, FoodPortion.Servings(1.0)), 0.0001)
        assertEquals(NutritionTotals(675, 41, 81, 20), FoodPortions.totals(pho, FoodPortion.Servings(1.5)))
        assertEquals(FoodPortion.Servings(1.0), FoodPortions.defaultPortion(pho))
    }

    @Test
    fun `servings of a food without a serving size count as 100 g`() {
        val f = food(1, "Ức gà", kcal = 165)
        assertEquals(FoodPortion.Grams(100.0), FoodPortions.defaultPortion(f))
        assertEquals(330, FoodPortions.totals(f, FoodPortion.Servings(2.0)).kcal)
    }

    @Test
    fun `entry stores type, food, grams and servings with the snapshot`() {
        val pho = food(7, "Phở bò", kcal = 100, servingG = 450.0, unit = "tô")
        val e = FoodPortions.entry(pho, FoodPortion.Servings(2.0), MealSlot.BREAKFAST, epochDay = 42)
        assertEquals(MealEntryType.FOOD.name, e.entryType)
        assertEquals(7L, e.foodId)
        assertEquals(900.0, e.grams!!, 0.0001)
        assertEquals(2.0, e.servings!!, 0.0001)
        assertEquals(900, e.kcal)
        assertEquals("Bữa sáng", e.slot)
        assertEquals(42L, e.epochDay)

        val g = FoodPortions.entry(pho, FoodPortion.Grams(150.0), MealSlot.LUNCH, 42)
        assertNull(g.servings)
        assertEquals(150, g.kcal)
    }

    @Test
    fun `reportion recomputes from the food and portionOf round-trips`() {
        val pho = food(7, "Phở bò", kcal = 100, servingG = 450.0, unit = "tô")
        val e = FoodPortions.entry(pho, FoodPortion.Servings(1.0), MealSlot.LUNCH, 1)
        assertEquals(FoodPortion.Servings(1.0), FoodPortions.portionOf(e))
        val half = FoodPortions.reportion(e, pho, FoodPortion.Servings(0.5))
        assertEquals(225, half.kcal)
        assertEquals(e.uuid, half.uuid)
        val grams = FoodPortions.reportion(e, pho, FoodPortion.Grams(200.0))
        assertEquals(FoodPortion.Grams(200.0), FoodPortions.portionOf(grams))
    }

    @Test
    fun `rescale scales a recipe snapshot by servings`() {
        val recipe = meal("Bữa trưa", kcal = 500).copy(entryType = MealEntryType.RECIPE.name, recipeId = 3, servings = 1.0, proteinG = 30)
        val doubled = FoodPortions.rescale(recipe, 2.0)
        assertEquals(1000, doubled.kcal)
        assertEquals(60, doubled.proteinG)
        assertEquals(2.0, doubled.servings!!, 0.0)
        assertEquals(1500, FoodPortions.rescale(doubled, 3.0).kcal)
        assertEquals(250, FoodPortions.rescale(recipe, 0.5).kcal)
    }

    // ---- Manual entry ----

    @Test
    fun `manual entry needs kcal or macros`() {
        val r = ManualEntryValidator.validate(ManualEntryInput())
        assertEquals(ManualEntryResult.Invalid(setOf(FoodFormError.KCAL_REQUIRED)), r)
    }

    @Test
    fun `manual entry computes kcal from macros when blank`() {
        val r = ManualEntryValidator.validate(ManualEntryInput(protein = "20", carb = "30,5", fat = "10")) as ManualEntryResult.Valid
        assertEquals(4 * 20 + 4 * 30.5 + 9 * 10, r.totals.kcal.toDouble(), 1.0)
        assertNull(r.name)
    }

    @Test
    fun `manual entry keeps typed kcal and trims the name`() {
        val r = ManualEntryValidator.validate(ManualEntryInput(name = "  Bánh cuốn ", kcal = "350")) as ManualEntryResult.Valid
        assertEquals("Bánh cuốn", r.name)
        assertEquals(NutritionTotals(350, 0, 0, 0), r.totals)
    }

    @Test
    fun `manual entry rejects bad numbers`() {
        assertEquals(
            ManualEntryResult.Invalid(setOf(FoodFormError.KCAL_OUT_OF_RANGE)),
            ManualEntryValidator.validate(ManualEntryInput(kcal = "0")),
        )
        assertEquals(
            ManualEntryResult.Invalid(setOf(FoodFormError.KCAL_OUT_OF_RANGE)),
            ManualEntryValidator.validate(ManualEntryInput(kcal = "abc")),
        )
        val bad = ManualEntryValidator.validate(ManualEntryInput(kcal = "200", protein = "-1")) as ManualEntryResult.Invalid
        assertTrue(FoodFormError.MACRO_INVALID in bad.errors)
        val long = ManualEntryValidator.validate(ManualEntryInput(name = "x".repeat(81), kcal = "10")) as ManualEntryResult.Invalid
        assertTrue(FoodFormError.NAME_TOO_LONG in long.errors)
    }

    // ---- User foods ----

    @Test
    fun `per-serving user food is stored per 100 g`() {
        val r = UserFoodValidator.validate(
            UserFoodInput(name = "Canh chua", basis = FoodValueBasis.PER_SERVING, servingUnit = "tô", servingGrams = "400", kcal = "200", protein = "16", carb = "20", fat = "6"),
            defaultUnit = "phần",
        ) as UserFoodResult.Valid
        assertEquals(50, r.values.kcalPer100g)
        assertEquals(4.0, r.values.proteinG, 0.001)
        assertEquals(5.0, r.values.carbG, 0.001)
        assertEquals(1.5, r.values.fatG, 0.001)
        assertEquals(400.0, r.values.servingSizeG!!, 0.0)
        assertEquals("1 tô", r.values.servingUnit)
    }

    @Test
    fun `per-100g user food keeps values and an optional serving with a default unit`() {
        val r = UserFoodValidator.validate(
            UserFoodInput(name = "Bánh đa", basis = FoodValueBasis.PER_100G, servingGrams = "60", kcal = "350", carb = "80"),
            defaultUnit = "phần",
        ) as UserFoodResult.Valid
        assertEquals(350, r.values.kcalPer100g)
        assertEquals(60.0, r.values.servingSizeG!!, 0.0)
        assertEquals("1 phần", r.values.servingUnit)

        val noServing = UserFoodValidator.validate(UserFoodInput(name = "X", basis = FoodValueBasis.PER_100G, kcal = "100"), "phần") as UserFoodResult.Valid
        assertNull(noServing.values.servingSizeG)
        assertNull(noServing.values.servingUnit)
    }

    @Test
    fun `user food validation errors`() {
        val r = UserFoodValidator.validate(UserFoodInput(basis = FoodValueBasis.PER_SERVING), "phần") as UserFoodResult.Invalid
        assertEquals(setOf(FoodFormError.NAME_REQUIRED, FoodFormError.SERVING_GRAMS_REQUIRED, FoodFormError.KCAL_REQUIRED), r.errors)
        // 60 g protein + 60 g carbs in 100 g is impossible.
        val m = UserFoodValidator.validate(UserFoodInput(name = "X", basis = FoodValueBasis.PER_100G, kcal = "500", protein = "60", carb = "60"), "phần") as UserFoodResult.Invalid
        assertEquals(setOf(FoodFormError.MACRO_INVALID), m.errors)
    }

    @Test
    fun `inputOf round-trips a stored user food`() {
        val values = (UserFoodValidator.validate(
            UserFoodInput(name = "Canh chua", servingUnit = "tô", servingGrams = "400", kcal = "200", protein = "16", carb = "20", fat = "6"),
            "phần",
        ) as UserFoodResult.Valid).values
        val stored = food(1, values.nameVi, values.kcalPer100g, values.proteinG, values.carbG, values.fatG, values.servingSizeG, values.servingUnit)
        val input = UserFoodValidator.inputOf(stored)
        assertEquals("200", input.kcal)
        assertEquals("16", input.protein)
        assertEquals("400", input.servingGrams)
        assertEquals(FoodValueBasis.PER_SERVING, input.basis)
        assertEquals("tô", input.servingUnit)
    }

    @Test
    fun `unit name drops the leading one of a stored serving label`() {
        assertEquals("tô", FoodPortions.unitName("1 tô"))
        assertEquals("phần (6 cuốn)", FoodPortions.unitName(" 1 phần (6 cuốn) "))
        assertEquals("quả", FoodPortions.unitName("quả"))
        assertEquals("10 viên", FoodPortions.unitName("10 viên"))
        assertNull(FoodPortions.unitName("  "))
        assertNull(FoodPortions.unitName(null))
    }

    // ---- Day log ----

    @Test
    fun `slots map stored strings and unknown values fall into snack`() {
        assertEquals(MealSlot.LUNCH, MealSlot.fromStored("Bữa trưa"))
        assertEquals(MealSlot.SNACK, MealSlot.fromStored("Ăn khuya"))
        assertEquals(MealSlot.SNACK, MealSlot.fromStored(null))
        assertEquals(MealSlot.BREAKFAST, MealSlot.forHour(7))
        assertEquals(MealSlot.DINNER, MealSlot.forHour(19))
        assertEquals(MealSlot.SNACK, MealSlot.forHour(23))
    }

    @Test
    fun `group returns all four slots in order with subtotals`() {
        val groups = DayLog.group(listOf(meal("Bữa tối", kcal = 300), meal("Bữa sáng", kcal = 200), meal("Bữa tối", kcal = 100)))
        assertEquals(MealSlot.entries.toList(), groups.map { it.slot })
        assertEquals(200, groups[0].totals.kcal)
        assertEquals(0, groups[1].entries.size)
        assertEquals(400, groups[2].totals.kcal)
    }

    @Test
    fun `copySlot copies only that slot with a new identity`() {
        val source = listOf(
            meal("Bữa trưa", "Cơm tấm", 600, day = 9, foodId = 4).copy(id = 11, grams = 350.0),
            meal("Bữa trưa", "Trà đá", 0, day = 9).copy(id = 12),
            meal("Bữa sáng", "Phở", 450, day = 9).copy(id = 13),
            meal("Bữa trưa", "Đã xoá", 100, day = 9).copy(id = 14, deletedAt = 5),
        )
        val copies = DayLog.copySlot(source, MealSlot.LUNCH, targetDay = 10, nowMillis = 77)
        assertEquals(listOf("Cơm tấm", "Trà đá"), copies.map { it.nameVi })
        copies.forEachIndexed { i, c ->
            assertEquals(0L, c.id)
            assertEquals(10L, c.epochDay)
            assertEquals(77L, c.updatedAt)
            assertNotEquals(source[i].uuid, c.uuid)
        }
        assertEquals(4L, copies[0].foodId)
        assertEquals(350.0, copies[0].grams!!, 0.0)
        assertEquals(600, copies[0].kcal)
    }

    @Test
    fun `remaining kcal goes negative when over target`() {
        val targets = NutritionTargets(kcal = 2000, proteinG = 100, carbG = 200, fatG = 60)
        assertEquals(500, NutritionTotals(kcal = 1500).remainingKcal(targets))
        assertEquals(-200, NutritionTotals(kcal = 2200).remainingKcal(targets))
        assertEquals(100, NutritionTotals(kcal = 2200).kcalPercent(targets))
    }
}
