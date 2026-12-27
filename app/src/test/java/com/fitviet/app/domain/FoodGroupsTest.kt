package com.fitviet.app.domain

import com.fitviet.app.data.local.entity.FoodEntity
import com.fitviet.app.data.local.seed.BundledFood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FoodGroupsTest {

    private fun food(
        id: Long,
        name: String,
        category: String,
        kcal: Int = 100,
        protein: Double = 0.0,
        carb: Double = 0.0,
        fat: Double = 0.0,
        nameEn: String = "",
    ) = FoodEntity(
        id = id,
        nameVi = name,
        nameEn = nameEn,
        category = category,
        descriptionVi = "",
        kcalPer100g = kcal,
        proteinG = protein,
        carbG = carb,
        fatG = fat,
    )

    @Test
    fun `every bundled category maps to a group and back`() {
        FoodGroup.entries.forEach { assertEquals(it, FoodGroup.of(it.category)) }
        assertNull(FoodGroup.of("Không có nhóm này"))
    }

    @Test
    fun `the bundled dataset uses only known groups, and every dataset group is non-empty`() {
        val bundled = BundledFood.parseAll(File("src/main/assets/foods/vn_foods.json").readText())
        val unknown = bundled.map { it.category }.toSet().filter { FoodGroup.of(it) == null }
        assertEquals(emptyList<String>(), unknown)
        val groups = FoodGroups.summarize(bundled.map { it.toEntity() })
        assertEquals(FoodGroup.entries.size - 1, groups.size) // every group but "Món của tôi"
        assertTrue(groups.all { it.count > 0 })
        // Spot checks against the real data, so a dataset change that flips a label is noticed.
        val byGroup = groups.associateBy { it.group }
        assertEquals(FoodTraitKind.RICH_PROTEIN, byGroup.getValue(FoodGroup.MEAT).trait.kind)
        assertEquals(FoodTraitKind.RICH_FAT, byGroup.getValue(FoodGroup.NUTS).trait.kind)
        assertEquals(FoodTraitKind.LIGHT, byGroup.getValue(FoodGroup.VEGETABLES).trait.kind)
        assertEquals(FoodTraitKind.RICH_CARB, byGroup.getValue(FoodGroup.STAPLES).trait.kind)
    }

    @Test
    fun `summaries count foods and follow the group order, unknown categories last`() {
        val foods = listOf(
            food(1, "Ức gà", "Thịt"),
            food(2, "Thịt bò", "Thịt"),
            food(3, "Cơm tấm", "Cơm"),
            food(4, "Lạ", "Zeta mới"),
            food(5, "Lạ 2", "Alpha mới"),
            food(6, "Món nhà", "Món của tôi"),
        )
        val groups = FoodGroups.summarize(foods)
        assertEquals(listOf("Cơm", "Thịt", "Món của tôi", "Alpha mới", "Zeta mới"), groups.map { it.category })
        assertEquals(listOf(1, 2, 1, 1, 1), groups.map { it.count })
        assertEquals(FoodGroupKind.DISH, groups[0].kind)
        assertEquals(FoodGroupKind.INGREDIENT, groups[1].kind)
        assertEquals(FoodGroupKind.MINE, groups[2].kind)
        // Unknown categories browse with the ingredients.
        assertEquals(FoodGroupKind.INGREDIENT, groups[3].kind)
    }

    @Test
    fun `median handles odd, even and empty lists`() {
        assertEquals(2.0, FoodGroups.median(listOf(3.0, 1.0, 2.0)), 0.0)
        assertEquals(2.5, FoodGroups.median(listOf(4.0, 1.0, 2.0, 3.0)), 0.0)
        assertEquals(0.0, FoodGroups.median(emptyList()), 0.0)
    }

    @Test
    fun `traits follow the rules in order`() {
        fun trait(kcal: Double, p: Double, c: Double, f: Double) = FoodGroups.trait(FoodMedians(kcal, p, c, f))
        // Nuts: protein-rich on paper, but fat dominates.
        assertEquals(FoodTrait(FoodTraitKind.RICH_FAT, 50), trait(584.0, 20.8, 21.6, 49.9))
        // Meat.
        assertEquals(FoodTrait(FoodTraitKind.RICH_PROTEIN, 23), trait(215.0, 23.4, 0.0, 10.9))
        // Beans: under 15 g protein, but protein carries ~29 % of the energy.
        assertEquals(FoodTrait(FoodTraitKind.RICH_PROTEIN, 9), trait(124.0, 8.9, 19.6, 1.15))
        // Bread: 9 g protein is only 17 % of the energy -> not protein-rich; carbs win.
        assertEquals(FoodTrait(FoodTraitKind.RICH_CARB, 23), trait(218.0, 9.4, 23.1, 8.2))
        // Snacks.
        assertEquals(FoodTrait(FoodTraitKind.ENERGY_DENSE, 250), trait(250.0, 9.65, 19.05, 13.45))
        // Soups.
        assertEquals(FoodTrait(FoodTraitKind.LIGHT, 34), trait(34.0, 3.25, 1.65, 1.8))
        // Vegetables: protein share is high, but 1.6 g is not "giàu đạm".
        assertEquals(FoodTrait(FoodTraitKind.LIGHT, 23), trait(22.5, 1.55, 4.5, 0.2))
        // Noodle soups: nothing stands out.
        assertEquals(FoodTrait(FoodTraitKind.TYPICAL, 81), trait(80.5, 5.15, 9.5, 2.55))
    }

    @Test
    fun `a summary's trait comes from the group's medians`() {
        val meat = listOf(
            food(1, "A", "Thịt", kcal = 165, protein = 31.0, fat = 3.6),
            food(2, "B", "Thịt", kcal = 250, protein = 26.0, fat = 17.0),
            food(3, "C", "Thịt", kcal = 143, protein = 21.0, fat = 5.7),
        )
        val summary = FoodGroups.summarize(meat).single()
        assertEquals(FoodMedians(165.0, 26.0, 0.0, 5.7), summary.medians)
        assertEquals(FoodTrait(FoodTraitKind.RICH_PROTEIN, 26), summary.trait)
    }

    @Test
    fun `sorting by name, kcal and protein`() {
        val a = food(1, "Đậu phụ", "x", kcal = 76, protein = 8.0)
        val b = food(2, "Ức gà", "x", kcal = 165, protein = 31.0)
        val c = food(3, "Bánh mì", "x", kcal = 265, protein = 9.0)
        val list = listOf(b, c, a)
        // Accent-insensitive name order: Bánh mì, Đậu phụ, Ức gà.
        assertEquals(listOf(c, a, b), FoodGroups.sort(list, FoodSort.NAME))
        assertEquals(listOf(a, b, c), FoodGroups.sort(list, FoodSort.KCAL_ASC))
        assertEquals(listOf(b, c, a), FoodGroups.sort(list, FoodSort.PROTEIN_DESC))
    }

    @Test
    fun `search is accent-insensitive, matches English names and puts prefix matches first`() {
        val pho = food(1, "Phở bò", "Phở, bún, mì", nameEn = "Beef pho")
        val bun = food(2, "Bún bò Huế", "Phở, bún, mì", nameEn = "Hue beef noodle soup")
        val bo = food(3, "Bò lúc lắc", "Món mặn", nameEn = "Shaking beef")
        val list = listOf(pho, bun, bo)
        assertEquals(listOf(bo, bun, pho), FoodGroups.search(list, "bo"))
        assertEquals(listOf(pho), FoodGroups.search(list, "pho"))
        assertEquals(listOf(bo), FoodGroups.search(list, "shaking"))
        assertEquals(emptyList<FoodEntity>(), FoodGroups.search(list, "  "))
    }
}
