package com.fitviet.app.data.local.seed

import com.fitviet.app.data.local.entity.FoodEntity
import com.fitviet.app.domain.FoodSource
import com.fitviet.app.util.VietnameseText
import org.json.JSONObject

/**
 * P1-6 — the bundled Vietnamese food dataset (`assets/foods/vn_foods.json`): about 460 basic foods
 * and Vietnamese dishes. Nutrients come from USDA FoodData Central (public domain) and dish
 * recipes were written for FitViet; the generator and its method live in `tools/food-data/`.
 */
data class BundledFood(
    val slug: String,
    val nameVi: String,
    val nameEn: String,
    val category: String,
    val descriptionVi: String,
    val servingName: String,
    val servingGrams: Double,
    val kcalPer100g: Int,
    val proteinG: Double,
    val carbG: Double,
    val fatG: Double,
    val fiberG: Double,
    val alcoholG: Double,
    val tags: List<String>,
) {
    val normalizedName: String get() = VietnameseText.normalize(nameVi)

    fun toEntity(): FoodEntity = FoodEntity(
        nameVi = nameVi,
        nameEn = nameEn,
        category = category,
        descriptionVi = descriptionVi,
        kcalPer100g = kcalPer100g,
        proteinG = proteinG,
        carbG = carbG,
        fatG = fatG,
        normalizedName = normalizedName,
        servingSizeG = servingGrams,
        servingUnit = servingName,
        fiberG = fiberG,
        tags = tags,
        source = FoodSource.SEED.name,
    )

    companion object {
        const val ASSET_PATH = "foods/vn_foods.json"

        fun parseAll(json: String): List<BundledFood> {
            val foods = JSONObject(json).getJSONArray("foods")
            return (0 until foods.length()).map { index ->
                val food = foods.getJSONObject(index)
                val per100g = food.getJSONObject("per100g")
                val tags = food.optJSONArray("tags")
                BundledFood(
                    slug = food.getString("id"),
                    nameVi = food.getString("nameVi"),
                    nameEn = food.getString("nameEn"),
                    category = food.getString("category"),
                    descriptionVi = food.optString("descriptionVi", ""),
                    servingName = food.getString("servingName"),
                    servingGrams = food.getDouble("servingGrams"),
                    kcalPer100g = per100g.getInt("kcal"),
                    proteinG = per100g.getDouble("protein"),
                    carbG = per100g.getDouble("carb"),
                    fatG = per100g.getDouble("fat"),
                    fiberG = per100g.optDouble("fiber", 0.0),
                    alcoholG = per100g.optDouble("alcohol", 0.0),
                    tags = if (tags == null) emptyList() else (0 until tags.length()).map { tags.getString(it) },
                )
            }
        }
    }
}

/**
 * Decides how the bundled dataset reaches the `foods` table. Pure, so it is unit tested without a
 * database. Seed rows are matched by accent-insensitive name, never by id:
 *  - a bundled food whose name matches an existing SEED row updates that row in place (same id, so
 *    recipe ingredients and logged meals keep pointing at it; favourite/recent flags and the
 *    hand-written description are kept). The row is only rewritten when a value actually changed,
 *    so a normal launch writes nothing;
 *  - any other bundled food is inserted as a new SEED row;
 *  - USER (and BARCODE) foods are never read or touched, even when a name collides.
 */
object BundledFoodMerge {

    data class Plan(val inserts: List<FoodEntity>, val updates: List<FoodEntity>) {
        val isEmpty: Boolean get() = inserts.isEmpty() && updates.isEmpty()
    }

    fun plan(existing: List<FoodEntity>, bundled: List<BundledFood>): Plan {
        val seedByName = existing
            .filter { it.source == FoodSource.SEED.name && it.deletedAt == null }
            .groupBy { VietnameseText.normalize(it.nameVi) }
            .mapValues { (_, rows) -> rows.minBy { it.id } }

        val inserts = mutableListOf<FoodEntity>()
        val updates = mutableListOf<FoodEntity>()
        val handled = HashSet<String>()
        for (food in bundled) {
            val key = food.normalizedName
            if (!handled.add(key)) continue // the dataset itself is checked for duplicates; stay safe anyway
            val current = seedByName[key]
            if (current == null) {
                inserts += food.toEntity()
                continue
            }
            val refreshed = current.copy(
                nameEn = food.nameEn,
                category = food.category,
                descriptionVi = current.descriptionVi.ifBlank { food.descriptionVi },
                kcalPer100g = food.kcalPer100g,
                proteinG = food.proteinG,
                carbG = food.carbG,
                fatG = food.fatG,
                normalizedName = key,
                servingSizeG = food.servingGrams,
                servingUnit = food.servingName,
                fiberG = food.fiberG,
                tags = food.tags,
            )
            if (refreshed != current) updates += refreshed
        }
        return Plan(inserts, updates)
    }
}
