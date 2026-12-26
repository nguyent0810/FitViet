package com.fitviet.app.data.local.seed

import com.fitviet.app.data.local.entity.FoodEntity
import com.fitviet.app.domain.FoodSource
import com.fitviet.app.domain.RecipeIngredientWithFood
import com.fitviet.app.domain.RecipeNutritionCalculator
import com.fitviet.app.util.VietnameseText
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** P1-6 — the bundled food dataset (`assets/foods/vn_foods.json`) and how it is merged into `foods`. */
class BundledFoodsTest {

    private val json: String = File("src/main/assets/foods/vn_foods.json").readText()
    private val bundled: List<BundledFood> = BundledFood.parseAll(json)

    @Test
    fun `the asset parses into 300 to 500 foods`() {
        assertTrue("got ${bundled.size}", bundled.size in 300..500)
        bundled.forEach {
            assertTrue(it.slug, it.nameVi.isNotBlank() && it.nameEn.isNotBlank() && it.category.isNotBlank())
            assertTrue(it.slug, it.servingName.isNotBlank())
        }
    }

    @Test
    fun `every entry has a positive serving and non-negative nutrients`() {
        bundled.forEach {
            assertTrue("${it.slug} serving ${it.servingGrams}", it.servingGrams > 0)
            assertTrue(it.slug, it.kcalPer100g >= 0 && it.proteinG >= 0 && it.carbG >= 0 && it.fatG >= 0 && it.fiberG >= 0)
        }
    }

    @Test
    fun `kcal matches 4P + 4C + 9F within 15 percent`() {
        // Alcohol (7 kcal/g) is added so beer passes; an 8 kcal floor covers near-zero foods such as
        // herbs, coffee and leafy greens, where a percentage of almost nothing is meaningless.
        val off = bundled.filter {
            val atwater = 4 * it.proteinG + 4 * it.carbG + 9 * it.fatG + 7 * it.alcoholG
            abs(it.kcalPer100g - atwater) > max(0.15 * atwater, 8.0)
        }.map { it.slug }
        assertTrue("kcal inconsistent with macros: $off", off.isEmpty())
    }

    @Test
    fun `slugs and accent-insensitive names are unique`() {
        val dupSlugs = bundled.groupBy { it.slug }.filterValues { it.size > 1 }.keys
        val dupNames = bundled.groupBy { it.normalizedName }.filterValues { it.size > 1 }.keys
        assertTrue("duplicate slugs $dupSlugs", dupSlugs.isEmpty())
        assertTrue("duplicate names $dupNames", dupNames.isEmpty())
    }

    @Test
    fun `every ingredient carries a USDA FDC id`() {
        val foods = JSONObject(json).getJSONArray("foods")
        for (i in 0 until foods.length()) {
            val food = foods.getJSONObject(i)
            val ingredients = food.getJSONArray("ingredients")
            assertTrue(food.getString("id"), ingredients.length() > 0)
            for (j in 0 until ingredients.length()) {
                val ingredient = ingredients.getJSONObject(j)
                assertTrue(food.getString("id"), ingredient.getInt("fdcId") > 0 && ingredient.getDouble("grams") > 0)
            }
        }
    }

    @Test
    fun `searching pho without accents finds Pho bo`() {
        val hits = bundled.filter { VietnameseText.matches(it.normalizedName, "pho") }.map { it.nameVi }
        assertTrue("hits: $hits", hits.any { it.startsWith("Phở bò") })
        assertTrue(bundled.any { VietnameseText.matches(it.normalizedName, "pho bo tai") && it.nameVi == "Phở bò tái" })
    }

    @Test
    fun `the dataset covers every original seed food so recipes keep resolving`() {
        val names = bundled.map { it.nameVi }.toSet()
        val missing = SeedData.foods.map { it.nameVi }.filterNot { it in names }
        assertTrue("seed foods missing from the dataset: $missing", missing.isEmpty())
    }

    @Test
    fun `seed recipes stay plausible with the dataset's values`() {
        val db = applied(seededDb(), BundledFoodMerge.plan(seededDb(), bundled))
        val byName = db.associateBy { it.nameVi }
        SeedData.recipes.forEach { recipe ->
            val ingredients = recipe.ingredients.map { RecipeIngredientWithFood(grams = it.grams, food = byName.getValue(it.foodName)) }
            val perServing = RecipeNutritionCalculator.computePerServing(
                RecipeNutritionCalculator.computeBaseTotals(ingredients), recipe.baseServings, null, servings = 1.0,
            )
            assertTrue("${recipe.nameVi}: ${perServing.kcal} kcal", perServing.kcal in 50..1200)
        }
    }

    // ---- merge -----------------------------------------------------------------------------

    @Test
    fun `fresh database gets every bundled food`() {
        val plan = BundledFoodMerge.plan(emptyList(), bundled)
        assertEquals(bundled.size, plan.inserts.size)
        assertTrue(plan.updates.isEmpty())
        plan.inserts.forEach {
            assertEquals(FoodSource.SEED.name, it.source)
            assertEquals(VietnameseText.normalize(it.nameVi), it.normalizedName)
            assertNotNull(it.servingSizeG)
        }
    }

    @Test
    fun `seeding twice yields the same rows`() {
        val once = applied(seededDb(), BundledFoodMerge.plan(seededDb(), bundled))
        val secondPlan = BundledFoodMerge.plan(once, bundled)
        assertTrue("second run should write nothing: $secondPlan", secondPlan.isEmpty)
        assertEquals(once, applied(once, secondPlan))
    }

    @Test
    fun `existing seed rows are updated in place, not duplicated`() {
        val before = seededDb()
        val plan = BundledFoodMerge.plan(before, bundled)
        val after = applied(before, plan)
        // Every original seed row is still there under the same id, and nothing is duplicated.
        before.forEach { old -> assertEquals(old.nameVi, after.single { it.id == old.id }.nameVi) }
        assertEquals(bundled.size, after.size)
        assertEquals(after.size, after.map { VietnameseText.normalize(it.nameVi) }.toSet().size)
        // Values come from the dataset; the hand-written description and the user's flags stay.
        val chicken = after.single { it.nameVi == "Ức gà" }
        val bundledChicken = bundled.single { it.nameVi == "Ức gà" }
        assertEquals(bundledChicken.kcalPer100g, chicken.kcalPer100g)
        assertEquals(bundledChicken.servingGrams, chicken.servingSizeG!!, 0.0)
        assertEquals(before.single { it.nameVi == "Ức gà" }.descriptionVi, chicken.descriptionVi)
        assertTrue(chicken.isFavorite)
    }

    @Test
    fun `user foods are never touched, even with a clashing name`() {
        val userFood = FoodEntity(
            id = 9_999, nameVi = "Phở bò tái", nameEn = "My pho", category = "Mine", descriptionVi = "",
            kcalPer100g = 1, proteinG = 0.0, carbG = 0.0, fatG = 0.0, source = FoodSource.USER.name,
        )
        val plan = BundledFoodMerge.plan(seededDb() + userFood, bundled)
        assertTrue(plan.updates.none { it.id == userFood.id })
        assertTrue("the seed version is still added", plan.inserts.any { it.nameVi == "Phở bò tái" })
    }

    /** The 37 built-in seed foods as an older install has them, with ids and one favourite. */
    private fun seededDb(): List<FoodEntity> = SeedData.foods.mapIndexed { index, food ->
        food.copy(id = index + 1L, uuid = "seed-$index", updatedAt = 0L, isFavorite = food.nameVi == "Ức gà")
    }

    /** Applies a plan the way the DAO would: updates replace by id, inserts get fresh ids. */
    private fun applied(rows: List<FoodEntity>, plan: BundledFoodMerge.Plan): List<FoodEntity> {
        val updates = plan.updates.associateBy { it.id }
        var nextId = (rows.maxOfOrNull { it.id } ?: 0L) + 1
        val inserted = plan.inserts.map { it.copy(id = nextId++, uuid = "new-$nextId", updatedAt = 0L) }
        return rows.map { updates[it.id] ?: it } + inserted
    }
}
