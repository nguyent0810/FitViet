package com.fitviet.app.domain

import com.fitviet.app.data.local.entity.FoodEntity
import com.fitviet.app.util.VietnameseText

/** Which section of the food library a group sits in. */
enum class FoodGroupKind {
    /** Cooked Vietnamese dishes and drinks (multi-ingredient entries of the bundled dataset). */
    DISH,

    /** Basic foods: meat, fish, vegetables, fruit, staples… */
    INGREDIENT,

    /** Foods the user created ("Món của tôi"). */
    MINE,
}

/**
 * The food groups of the bundled dataset (`assets/foods/vn_foods.json`, 22 categories) plus the
 * user's own foods. [category] is the stored [FoodEntity.category] text, the stable key; display
 * names are string resources (see `ui/nutrition/foods/FoodGroupVisuals.kt`). Declaration order is
 * the browse order inside each [kind]: everyday meals first (rice, noodles, soups, mains…), then
 * the in-between things.
 */
enum class FoodGroup(val category: String, val kind: FoodGroupKind) {
    RICE("Cơm", FoodGroupKind.DISH),
    NOODLES("Phở, bún, mì", FoodGroupKind.DISH),
    SOUPS("Canh, súp & lẩu", FoodGroupKind.DISH),
    MAINS("Món mặn", FoodGroupKind.DISH),
    VEG_DISHES("Rau xào & luộc", FoodGroupKind.DISH),
    ROLLS("Cuốn & gỏi", FoodGroupKind.DISH),
    STICKY_RICE("Xôi & cháo", FoodGroupKind.DISH),
    BREAD("Bánh mì & bánh", FoodGroupKind.DISH),
    SNACKS("Ăn vặt", FoodGroupKind.DISH),
    DESSERTS("Chè & tráng miệng", FoodGroupKind.DISH),
    DRINKS("Đồ uống", FoodGroupKind.DISH),

    MEAT("Thịt", FoodGroupKind.INGREDIENT),
    SEAFOOD("Cá & hải sản", FoodGroupKind.INGREDIENT),
    EGGS("Trứng", FoodGroupKind.INGREDIENT),
    DAIRY("Sữa", FoodGroupKind.INGREDIENT),
    LEGUMES("Đậu & đạm thực vật", FoodGroupKind.INGREDIENT),
    VEGETABLES("Rau củ", FoodGroupKind.INGREDIENT),
    FRUIT("Trái cây", FoodGroupKind.INGREDIENT),
    STAPLES("Tinh bột", FoodGroupKind.INGREDIENT),
    NUTS("Hạt & quả hạch", FoodGroupKind.INGREDIENT),
    OILS("Dầu & mỡ", FoodGroupKind.INGREDIENT),
    SEASONINGS("Gia vị", FoodGroupKind.INGREDIENT),

    /** Same text as `NutritionRepository.USER_FOOD_CATEGORY`. */
    MINE("Món của tôi", FoodGroupKind.MINE),
    ;

    companion object {
        fun of(category: String): FoodGroup? = entries.firstOrNull { it.category == category }
    }
}

/**
 * What a group is like, from its median nutrients per 100 g (see [FoodGroups.trait]). The value is
 * the median the trait is about: grams for the macro traits, kcal for the energy ones.
 */
enum class FoodTraitKind { RICH_FAT, RICH_PROTEIN, ENERGY_DENSE, RICH_CARB, LIGHT, TYPICAL }

data class FoodTrait(val kind: FoodTraitKind, val value: Int)

/** Median nutrients per 100 g of the foods in a group. */
data class FoodMedians(val kcal: Double, val proteinG: Double, val carbG: Double, val fatG: Double)

/**
 * One tile of the food library. [category] is the stored text (unknown future categories keep
 * their raw text and get a null [group]); [count] is how many foods it holds.
 */
data class FoodGroupSummary(
    val category: String,
    val group: FoodGroup?,
    val count: Int,
    val medians: FoodMedians,
    val trait: FoodTrait,
) {
    val kind: FoodGroupKind get() = group?.kind ?: FoodGroupKind.INGREDIENT
}

/** Orders inside a food group screen. */
enum class FoodSort { NAME, KCAL_ASC, PROTEIN_DESC }

/**
 * Pure grouping, characterisation and sorting for the food library (Dinh dưỡng › Thực phẩm). No
 * Android dependency; unit-tested in `FoodGroupsTest`.
 */
object FoodGroups {

    // Thresholds for [trait], per 100 g of the group's median food. Chosen against the bundled
    // dataset so each group reads the way a Vietnamese eater would describe it (nuts and oils are
    // "giàu chất béo", meat/fish/eggs/tofu are "giàu đạm", leafy vegetables and soups "ít calo"),
    // and never claim more than the data says: everything else just states its typical kcal.
    const val RICH_FAT_G = 25.0
    const val RICH_PROTEIN_G = 8.0
    /** Protein must also carry at least this share of the energy (4 kcal/g), so starchy foods
     * with a few grams of protein are not called protein-rich. */
    const val RICH_PROTEIN_ENERGY_SHARE = 0.28
    const val ENERGY_DENSE_KCAL = 250.0
    const val RICH_CARB_G = 15.0
    const val LIGHT_KCAL = 40.0

    /** Every non-empty group, in browse order: known groups by [FoodGroup] order, then unknown
     * categories alphabetically (accent-insensitive), so nothing from a future dataset vanishes. */
    fun summarize(foods: List<FoodEntity>): List<FoodGroupSummary> =
        foods.groupBy { it.category }
            .map { (category, items) ->
                val medians = medians(items)
                FoodGroupSummary(category, FoodGroup.of(category), items.size, medians, trait(medians))
            }
            .sortedWith(
                compareBy<FoodGroupSummary>({ it.group?.ordinal ?: Int.MAX_VALUE }, { VietnameseText.normalize(it.category) }),
            )

    fun medians(foods: List<FoodEntity>): FoodMedians = FoodMedians(
        kcal = median(foods.map { it.kcalPer100g.toDouble() }),
        proteinG = median(foods.map { it.proteinG }),
        carbG = median(foods.map { it.carbG }),
        fatG = median(foods.map { it.fatG }),
    )

    /** First rule that matches wins: fat, protein, energy density, carbs, lightness, else kcal. */
    fun trait(m: FoodMedians): FoodTrait = when {
        m.fatG >= RICH_FAT_G -> FoodTrait(FoodTraitKind.RICH_FAT, m.fatG.roundHalfUp())
        m.proteinG >= RICH_PROTEIN_G && m.proteinG * 4 >= RICH_PROTEIN_ENERGY_SHARE * m.kcal ->
            FoodTrait(FoodTraitKind.RICH_PROTEIN, m.proteinG.roundHalfUp())
        m.kcal >= ENERGY_DENSE_KCAL -> FoodTrait(FoodTraitKind.ENERGY_DENSE, m.kcal.roundHalfUp())
        m.carbG >= RICH_CARB_G -> FoodTrait(FoodTraitKind.RICH_CARB, m.carbG.roundHalfUp())
        m.kcal <= LIGHT_KCAL -> FoodTrait(FoodTraitKind.LIGHT, m.kcal.roundHalfUp())
        else -> FoodTrait(FoodTraitKind.TYPICAL, m.kcal.roundHalfUp())
    }

    fun sort(foods: List<FoodEntity>, sort: FoodSort): List<FoodEntity> {
        val byName = compareBy<FoodEntity>({ VietnameseText.normalize(it.nameVi) }, { it.nameVi }, { it.id })
        return when (sort) {
            FoodSort.NAME -> foods.sortedWith(byName)
            FoodSort.KCAL_ASC -> foods.sortedWith(compareBy<FoodEntity> { it.kcalPer100g }.then(byName))
            FoodSort.PROTEIN_DESC -> foods.sortedWith(compareByDescending<FoodEntity> { it.proteinG }.then(byName))
        }
    }

    /** Accent-insensitive name search over every food (the library's flat results). */
    fun search(foods: List<FoodEntity>, text: String): List<FoodEntity> {
        val q = VietnameseText.normalize(text)
        if (q.isEmpty()) return emptyList()
        val hits = foods.filter { food ->
            val key = food.normalizedName.ifEmpty { VietnameseText.normalize(food.nameVi) }
            VietnameseText.matches(key, q) || VietnameseText.normalize(food.nameEn).contains(q)
        }
        // Names that start with the query first, then the rest by name.
        return hits.sortedWith(
            compareBy<FoodEntity> { if (VietnameseText.normalize(it.nameVi).startsWith(q)) 0 else 1 }
                .thenBy { VietnameseText.normalize(it.nameVi) }
                .thenBy { it.id },
        )
    }

    fun median(values: List<Double>): Double {
        if (values.isEmpty()) return 0.0
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2
    }

    private fun Double.roundHalfUp(): Int = kotlin.math.floor(this + 0.5).toInt()
}
