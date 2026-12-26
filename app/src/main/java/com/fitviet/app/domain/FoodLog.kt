package com.fitviet.app.domain

import com.fitviet.app.data.local.SyncIds
import com.fitviet.app.data.local.entity.FoodEntity
import com.fitviet.app.data.local.entity.MealEntity
import com.fitviet.app.util.VietnameseText
import kotlin.math.roundToInt

/**
 * P1-5 — the four meal slots of the daily log. [stored] is the value written to `meals.slot`; it is
 * the same Vietnamese vocabulary the recipe categories and meal plans already use, so older rows and
 * recipe logs group correctly without a migration.
 */
enum class MealSlot(val stored: String) {
    BREAKFAST("Bữa sáng"),
    LUNCH("Bữa trưa"),
    DINNER("Bữa tối"),
    SNACK("Bữa phụ");

    companion object {
        /** Unknown or legacy values fall into [SNACK] so no entry is ever hidden from the day view. */
        fun fromStored(value: String?): MealSlot {
            val key = value?.trim().orEmpty()
            return entries.firstOrNull { it.stored.equals(key, ignoreCase = true) } ?: SNACK
        }

        /** The slot a quick add opened from the main button lands in by default. */
        fun forHour(hour: Int): MealSlot = when (hour) {
            in 4..9 -> BREAKFAST
            in 10..13 -> LUNCH
            in 17..21 -> DINNER
            else -> SNACK
        }
    }
}

/** How much of a food was eaten: a weight, or a number of the food's own serving ("1 tô"). */
sealed interface FoodPortion {
    data class Grams(val grams: Double) : FoodPortion
    data class Servings(val servings: Double) : FoodPortion
}

/** Portion → grams → kcal/macro snapshot. Foods store their values per 100 g. */
object FoodPortions {
    /** The ½ / 1 / 1½ / 2 quick multipliers of the portion picker. */
    val QUICK_MULTIPLIERS = listOf(0.5, 1.0, 1.5, 2.0)

    /** Used when a food has no serving of its own, and as the step of the grams field. */
    const val DEFAULT_GRAMS = 100.0

    fun hasServing(food: FoodEntity): Boolean = (food.servingSizeG ?: 0.0) > 0.0

    private val LEADING_ONE = Regex("^1\\s+")

    /**
     * The unit of one serving without its count: `servingUnit` is stored as the label of a single
     * serving ("1 tô", "1 phần (6 cuốn)"), so "1 tô" -> "tô" and amounts read "1,5 tô".
     */
    fun unitName(servingUnit: String?): String? =
        servingUnit?.trim()?.replace(LEADING_ONE, "")?.takeIf { it.isNotBlank() }

    fun defaultPortion(food: FoodEntity): FoodPortion =
        if (hasServing(food)) FoodPortion.Servings(1.0) else FoodPortion.Grams(DEFAULT_GRAMS)

    fun grams(food: FoodEntity, portion: FoodPortion): Double = when (portion) {
        is FoodPortion.Grams -> portion.grams
        // A food without a serving size treats "1 serving" as 100 g, so the maths never divides by 0.
        is FoodPortion.Servings -> portion.servings * (food.servingSizeG?.takeIf { it > 0.0 } ?: DEFAULT_GRAMS)
    }

    fun totals(food: FoodEntity, portion: FoodPortion): NutritionTotals {
        val factor = grams(food, portion).coerceAtLeast(0.0) / 100.0
        return NutritionTotals(
            kcal = (food.kcalPer100g * factor).roundToInt(),
            proteinG = (food.proteinG * factor).roundToInt(),
            carbG = (food.carbG * factor).roundToInt(),
            fatG = (food.fatG * factor).roundToInt(),
        )
    }

    /** The portion an existing FOOD entry was logged with, for the edit sheet. */
    fun portionOf(meal: MealEntity): FoodPortion = when {
        meal.servings != null -> FoodPortion.Servings(meal.servings)
        meal.grams != null -> FoodPortion.Grams(meal.grams)
        else -> FoodPortion.Servings(1.0)
    }

    /** A new FOOD log row with its kcal/macro snapshot. */
    fun entry(food: FoodEntity, portion: FoodPortion, slot: MealSlot, epochDay: Long): MealEntity {
        val totals = totals(food, portion)
        return MealEntity(
            epochDay = epochDay,
            slot = slot.stored,
            nameVi = food.nameVi,
            kcal = totals.kcal,
            proteinG = totals.proteinG,
            carbG = totals.carbG,
            fatG = totals.fatG,
            entryType = MealEntryType.FOOD.name,
            foodId = food.id,
            grams = grams(food, portion),
            servings = (portion as? FoodPortion.Servings)?.servings,
        )
    }

    /** [meal] re-portioned: the snapshot is recomputed from the food, history of other rows untouched. */
    fun reportion(meal: MealEntity, food: FoodEntity, portion: FoodPortion): MealEntity {
        val totals = totals(food, portion)
        return meal.copy(
            kcal = totals.kcal,
            proteinG = totals.proteinG,
            carbG = totals.carbG,
            fatG = totals.fatG,
            grams = grams(food, portion),
            servings = (portion as? FoodPortion.Servings)?.servings,
        )
    }

    /** A RECIPE (or a FOOD whose food was deleted) entry scaled to [newServings] from its own snapshot. */
    fun rescale(meal: MealEntity, newServings: Double): MealEntity {
        val old = meal.servings?.takeIf { it > 0.0 } ?: 1.0
        val ratio = newServings.coerceAtLeast(0.0) / old
        return meal.copy(
            kcal = (meal.kcal * ratio).roundToInt(),
            proteinG = (meal.proteinG * ratio).roundToInt(),
            carbG = (meal.carbG * ratio).roundToInt(),
            fatG = (meal.fatG * ratio).roundToInt(),
            servings = newServings,
            grams = meal.grams?.let { it * ratio },
        )
    }
}

/**
 * W2-J — "Nhỏ / Vừa / Lớn" for bowl and plate dishes (phở, bún, cơm đĩa, cháo, canh, a bowl of
 * rice). The seed's serving is the medium size a Vietnamese eatery serves; the others are
 * multipliers on it, logged as servings so the entry still reads "tô" and the grams stay editable.
 * Factors: a small bowl is about three quarters of the standard, a large ("tô lớn"/"đặc biệt")
 * about a third more.
 */
enum class PortionSize(val factor: Double) {
    SMALL(0.75),
    MEDIUM(1.0),
    LARGE(1.3);

    companion object {
        /** Categories of the bundled dataset where the eatery size really varies. */
        private val SIZED_CATEGORIES = setOf("Phở, bún, mì", "Cơm", "Xôi & cháo", "Canh, súp & lẩu", "Tinh bột")

        /** Serving units that come in sizes: a bowl, a plate, a box. "1 phần (6 cuốn)" does not. */
        private val SIZED_UNITS = setOf("tô", "bát", "chén", "đĩa", "dĩa", "hộp")

        fun appliesTo(food: FoodEntity): Boolean =
            FoodPortions.hasServing(food) &&
                food.category in SIZED_CATEGORIES &&
                FoodPortions.unitName(food.servingUnit)?.lowercase() in SIZED_UNITS

        /** The size a servings amount matches exactly, if any (to highlight the chip). */
        fun of(servings: Double): PortionSize? = entries.firstOrNull { kotlin.math.abs(it.factor - servings) < 1e-6 }

        fun portion(size: PortionSize): FoodPortion = FoodPortion.Servings(size.factor)
    }
}

/**
 * Accent-insensitive food search with a stable ranking: exact name, then name prefix, then every
 * query word starting a word of the name, then plain substring, then an English-name match. Inside a
 * tier favourites come first, then the most recently logged, then shorter (more generic) names.
 */
object FoodSearch {
    fun rank(foods: List<FoodEntity>, query: String, limit: Int = 60): List<FoodEntity> {
        val q = VietnameseText.normalize(query)
        if (q.isEmpty()) return emptyList()
        val words = q.split(' ').filter { it.isNotEmpty() }
        return foods.asSequence()
            .mapNotNull { food -> tier(food, q, words)?.let { food to it } }
            .sortedWith(
                compareBy<Pair<FoodEntity, Int>> { it.second }
                    .thenByDescending { it.first.isFavorite }
                    .thenByDescending { it.first.lastUsedAt ?: 0L }
                    .thenBy { it.first.nameVi.length }
                    .thenBy { VietnameseText.normalize(it.first.nameVi) },
            )
            .take(limit)
            .map { it.first }
            .toList()
    }

    internal fun tier(food: FoodEntity, q: String, words: List<String>): Int? {
        val name = food.normalizedName.ifBlank { VietnameseText.normalize(food.nameVi) }
        val nameWords = name.split(' ')
        return when {
            name == q -> 0
            name.startsWith(q) -> 1
            words.all { w -> nameWords.any { it.startsWith(w) } } -> 2
            words.all { name.contains(it) } -> 3
            words.all { VietnameseText.normalize(food.nameEn).contains(it) } -> 4
            else -> null
        }
    }
}

/** Parses a number typed with either decimal separator; blank is null, garbage is NaN. */
internal fun parseAmount(text: String): Double? {
    val t = text.trim().replace(',', '.')
    if (t.isEmpty()) return null
    return t.toDoubleOrNull() ?: Double.NaN
}

/** [parseAmount] for UI fields: blank or unparsable is null. */
fun parseAmountOrNull(text: String): Double? = parseAmount(text)?.takeUnless { it.isNaN() }

enum class FoodFormError { NAME_REQUIRED, NAME_TOO_LONG, KCAL_REQUIRED, KCAL_OUT_OF_RANGE, MACRO_INVALID, SERVING_GRAMS_REQUIRED }

/** The "Nhập nhanh" form: only kcal is needed; it is computed from the macros when left blank. */
data class ManualEntryInput(
    val name: String = "",
    val kcal: String = "",
    val protein: String = "",
    val carb: String = "",
    val fat: String = "",
)

sealed interface ManualEntryResult {
    /** [name] is null when the user typed none; the caller supplies a localized default. */
    data class Valid(val name: String?, val totals: NutritionTotals) : ManualEntryResult
    data class Invalid(val errors: Set<FoodFormError>) : ManualEntryResult
}

object ManualEntryValidator {
    const val MAX_KCAL = 10_000
    const val MAX_MACRO_G = 1_000.0
    const val MAX_NAME = 80

    fun validate(input: ManualEntryInput): ManualEntryResult {
        val errors = mutableSetOf<FoodFormError>()
        val name = input.name.trim()
        if (name.length > MAX_NAME) errors += FoodFormError.NAME_TOO_LONG

        val macros = listOf(input.protein, input.carb, input.fat).map(::parseAmount)
        if (macros.any { it != null && (it.isNaN() || it < 0.0 || it > MAX_MACRO_G) }) errors += FoodFormError.MACRO_INVALID
        val (p, c, f) = macros.map { it?.takeUnless(Double::isNaN) ?: 0.0 }

        val typedKcal = parseAmount(input.kcal)
        val kcal: Double? = when {
            typedKcal != null -> typedKcal
            macros.any { it != null } && FoodFormError.MACRO_INVALID !in errors -> 4 * p + 4 * c + 9 * f
            else -> null
        }
        when {
            kcal == null -> errors += FoodFormError.KCAL_REQUIRED
            kcal.isNaN() || kcal.roundToInt() !in 1..MAX_KCAL -> errors += FoodFormError.KCAL_OUT_OF_RANGE
        }
        if (errors.isNotEmpty()) return ManualEntryResult.Invalid(errors)
        return ManualEntryResult.Valid(
            name = name.ifEmpty { null },
            totals = NutritionTotals(kcal!!.roundToInt(), p.roundToInt(), c.roundToInt(), f.roundToInt()),
        )
    }

    /** The form pre-filled from an existing MANUAL entry, for editing. */
    fun inputOf(meal: MealEntity, defaultName: String): ManualEntryInput = ManualEntryInput(
        name = meal.nameVi.takeUnless { it == defaultName }.orEmpty(),
        kcal = meal.kcal.toString(),
        protein = meal.proteinG.takeIf { it > 0 }?.toString().orEmpty(),
        carb = meal.carbG.takeIf { it > 0 }?.toString().orEmpty(),
        fat = meal.fatG.takeIf { it > 0 }?.toString().orEmpty(),
    )
}

/** What the values of a "Món của tôi" form refer to. */
enum class FoodValueBasis { PER_100G, PER_SERVING }

data class UserFoodInput(
    val name: String = "",
    val basis: FoodValueBasis = FoodValueBasis.PER_SERVING,
    val servingUnit: String = "",
    val servingGrams: String = "",
    val kcal: String = "",
    val protein: String = "",
    val carb: String = "",
    val fat: String = "",
)

/** Validated values of a user food, already converted to the table's per-100 g basis. */
data class UserFoodValues(
    val nameVi: String,
    val kcalPer100g: Int,
    val proteinG: Double,
    val carbG: Double,
    val fatG: Double,
    val servingSizeG: Double?,
    val servingUnit: String?,
)

sealed interface UserFoodResult {
    data class Valid(val values: UserFoodValues) : UserFoodResult
    data class Invalid(val errors: Set<FoodFormError>) : UserFoodResult
}

object UserFoodValidator {
    const val MAX_KCAL_PER_100G = 1_000
    const val MAX_SERVING_G = 5_000.0

    fun validate(input: UserFoodInput, defaultUnit: String): UserFoodResult {
        val errors = mutableSetOf<FoodFormError>()
        val name = input.name.trim()
        if (name.isEmpty()) errors += FoodFormError.NAME_REQUIRED
        if (name.length > ManualEntryValidator.MAX_NAME) errors += FoodFormError.NAME_TOO_LONG

        val servingG = parseAmount(input.servingGrams)
        val validServing = servingG?.takeIf { !it.isNaN() && it > 0.0 && it <= MAX_SERVING_G }
        if (input.basis == FoodValueBasis.PER_SERVING && validServing == null) errors += FoodFormError.SERVING_GRAMS_REQUIRED
        if (input.basis == FoodValueBasis.PER_100G && servingG != null && validServing == null) errors += FoodFormError.SERVING_GRAMS_REQUIRED

        // Per-serving values are converted to per 100 g; without a valid serving we can't convert.
        val toPer100 = when (input.basis) {
            FoodValueBasis.PER_100G -> 1.0
            FoodValueBasis.PER_SERVING -> validServing?.let { 100.0 / it }
        }

        val macros = listOf(input.protein, input.carb, input.fat).map(::parseAmount)
        if (macros.any { it != null && (it.isNaN() || it < 0.0 || it > ManualEntryValidator.MAX_MACRO_G) }) errors += FoodFormError.MACRO_INVALID
        val (p, c, f) = macros.map { (it?.takeUnless(Double::isNaN) ?: 0.0) * (toPer100 ?: 1.0) }
        // More than 100 g of macros in 100 g of food is a typo, not a food.
        if (toPer100 != null && p + c + f > 100.5) errors += FoodFormError.MACRO_INVALID

        val kcal = parseAmount(input.kcal)
        when {
            kcal == null -> errors += FoodFormError.KCAL_REQUIRED
            kcal.isNaN() || kcal < 0.0 -> errors += FoodFormError.KCAL_OUT_OF_RANGE
            toPer100 != null && (kcal * toPer100).roundToInt() > MAX_KCAL_PER_100G -> errors += FoodFormError.KCAL_OUT_OF_RANGE
        }
        if (errors.isNotEmpty() || toPer100 == null || kcal == null) return UserFoodResult.Invalid(errors)

        val unit = input.servingUnit.trim().take(20)
        return UserFoodResult.Valid(
            UserFoodValues(
                nameVi = name,
                kcalPer100g = (kcal * toPer100).roundToInt(),
                proteinG = round1(p),
                carbG = round1(c),
                fatG = round1(f),
                servingSizeG = validServing,
                // Stored like the seed data: the label of one serving ("1 tô").
                servingUnit = validServing?.let { "1 " + (FoodPortions.unitName(unit) ?: defaultUnit) },
            ),
        )
    }

    /** The form pre-filled from a stored user food (per serving when it has one). */
    fun inputOf(food: FoodEntity): UserFoodInput {
        val serving = food.servingSizeG?.takeIf { it > 0.0 }
        val factor = serving?.let { it / 100.0 } ?: 1.0
        return UserFoodInput(
            name = food.nameVi,
            basis = if (serving != null) FoodValueBasis.PER_SERVING else FoodValueBasis.PER_100G,
            servingUnit = FoodPortions.unitName(food.servingUnit).orEmpty(),
            servingGrams = serving?.let(::formatAmount).orEmpty(),
            kcal = (food.kcalPer100g * factor).roundToInt().toString(),
            protein = formatAmount(food.proteinG * factor),
            carb = formatAmount(food.carbG * factor),
            fat = formatAmount(food.fatG * factor),
        )
    }

    private fun round1(v: Double) = (v * 10).roundToInt() / 10.0
}

/** "12" for whole numbers, "12.5" otherwise — for pre-filling number fields. */
fun formatAmount(value: Double): String {
    val rounded = (value * 10).roundToInt() / 10.0
    return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
}

/** One slot of a day's log. */
data class MealSlotGroup(val slot: MealSlot, val entries: List<MealEntity>, val totals: NutritionTotals)

object DayLog {
    /** All four slots in order (empty ones included), each with its entries and subtotal. */
    fun group(meals: List<MealEntity>): List<MealSlotGroup> {
        val bySlot = meals.groupBy { MealSlot.fromStored(it.slot) }
        return MealSlot.entries.map { slot ->
            val entries = bySlot[slot].orEmpty()
            MealSlotGroup(slot, entries, NutritionCalculator.compute(entries))
        }
    }

    /**
     * Copies of [source]'s entries in [slot] for [targetDay] ("Lặp lại bữa hôm qua"): new identity
     * (id 0, fresh uuid), same food/portion/snapshot.
     */
    fun copySlot(source: List<MealEntity>, slot: MealSlot, targetDay: Long, nowMillis: Long): List<MealEntity> =
        source.filter { it.deletedAt == null && MealSlot.fromStored(it.slot) == slot }
            .map {
                it.copy(
                    id = 0,
                    epochDay = targetDay,
                    slot = slot.stored,
                    uuid = SyncIds.newUuid(),
                    updatedAt = nowMillis,
                    deletedAt = null,
                )
            }

    /**
     * W2-J "Sao chép cả ngày": copies of every live entry of [source] for [targetDay], each kept in
     * its own slot, with a new identity. Empty when the source day has nothing or is the target.
     */
    fun copyDay(source: List<MealEntity>, sourceDay: Long, targetDay: Long, nowMillis: Long): List<MealEntity> {
        if (sourceDay == targetDay) return emptyList()
        return source.filter { it.deletedAt == null && it.epochDay == sourceDay }
            .map {
                it.copy(
                    id = 0,
                    epochDay = targetDay,
                    uuid = SyncIds.newUuid(),
                    updatedAt = nowMillis,
                    deletedAt = null,
                )
            }
    }
}

/** kcal left for the day; negative when over the target. */
fun NutritionTotals.remainingKcal(targets: NutritionTargets): Int = targets.kcal - kcal
