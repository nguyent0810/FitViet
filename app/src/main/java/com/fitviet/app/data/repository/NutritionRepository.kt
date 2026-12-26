package com.fitviet.app.data.repository

import com.fitviet.app.data.local.dao.FoodDao
import com.fitviet.app.data.local.dao.MealDao
import com.fitviet.app.data.local.dao.SettingsDao
import com.fitviet.app.data.local.entity.FoodEntity
import com.fitviet.app.data.local.entity.MealEntity
import com.fitviet.app.data.local.entity.SettingsEntity
import com.fitviet.app.domain.DayLog
import com.fitviet.app.domain.FoodPortion
import com.fitviet.app.domain.FoodPortions
import com.fitviet.app.domain.FoodSource
import com.fitviet.app.domain.MealEntryType
import com.fitviet.app.domain.MealSlot
import com.fitviet.app.domain.NutritionCalculator
import com.fitviet.app.domain.NutritionTargets
import com.fitviet.app.domain.NutritionTotals
import com.fitviet.app.domain.RecipeWithNutrition
import com.fitviet.app.domain.UserFoodValues
import com.fitviet.app.util.VietnameseText
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

data class NutritionData(
    val meals: List<MealEntity>,
    val totals: NutritionTotals,
    /** The user's daily targets (P0-4) — personalised once a body profile exists, otherwise
     * [NutritionTargets.DEFAULT]. */
    val targets: NutritionTargets = NutritionTargets.DEFAULT,
    /** True once the user has filled in the body profile the targets are computed from. */
    val hasBodyProfile: Boolean = false,
    /** True once the body-profile sheet has been offered (saved or skipped). */
    val bodyProfilePrompted: Boolean = false,
)

/** The stored personalised targets, or the default when the profile was never filled in. */
fun SettingsEntity.nutritionTargets(): NutritionTargets {
    val kcal = targetKcal ?: return NutritionTargets.DEFAULT
    return NutritionTargets(
        kcal = kcal,
        proteinG = targetProteinG ?: NutritionTargets.DEFAULT.proteinG,
        carbG = targetCarbG ?: NutritionTargets.DEFAULT.carbG,
        fatG = targetFatG ?: NutritionTargets.DEFAULT.fatG,
    )
}

/**
 * The daily food log (P1-5): reading a day, logging foods/recipes/manual entries, editing and
 * soft-deleting entries (with undo), repeating yesterday's meal, and the user's own foods.
 *
 * Every write takes an explicit epoch day so the day switcher can log into a past day.
 */
class NutritionRepository(
    private val mealDao: MealDao,
    private val settingsDao: SettingsDao,
    private val foodDao: FoodDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val settingsFlow
        get() = settingsDao.observe()
            .map { it ?: SettingsEntity() }
            .map { Triple(it.nutritionTargets(), it.targetKcal != null, it.bodyProfilePrompted) }
            .distinctUntilChanged()

    /** Today's log, re-subscribing at midnight — same pattern as DashboardRepository. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(): Flow<NutritionData> =
        dayTicker(ZoneId.systemDefault()).flatMapLatest { today -> observeDay(today.toEpochDay()) }

    /** Any day's log with the (live) targets. */
    fun observeDay(epochDay: Long): Flow<NutritionData> =
        combine(mealDao.observeForDay(epochDay), settingsFlow) { meals, (targets, hasProfile, prompted) ->
            NutritionData(
                meals = meals,
                totals = NutritionCalculator.compute(meals),
                targets = targets,
                hasBodyProfile = hasProfile,
                bodyProfilePrompted = prompted,
            )
        }

    /** Just the entries of a day, e.g. yesterday's for the "như hôm qua" hints. */
    fun observeMeals(epochDay: Long): Flow<List<MealEntity>> = mealDao.observeForDay(epochDay)

    /** The user's daily targets (P0-4), live. */
    fun observeTargets(): Flow<NutritionTargets> =
        settingsDao.observe().map { (it ?: SettingsEntity()).nutritionTargets() }.distinctUntilChanged()

    // ---- Foods ----

    fun observeFoods(): Flow<List<FoodEntity>> = foodDao.observeAll()
    fun observeRecentFoods(limit: Int = RECENT_LIMIT): Flow<List<FoodEntity>> = foodDao.observeRecent(limit)
    fun observeFavoriteFoods(): Flow<List<FoodEntity>> = foodDao.observeFavorites()
    fun observeUserFoods(): Flow<List<FoodEntity>> = foodDao.observeUserFoods()
    suspend fun getFood(id: Long): FoodEntity? = foodDao.getById(id)

    suspend fun setFavorite(food: FoodEntity, favorite: Boolean) = foodDao.setFavorite(food.id, favorite)

    /** Creates a "Món của tôi" food and returns it with its id. */
    suspend fun createUserFood(values: UserFoodValues): FoodEntity {
        val food = FoodEntity(
            nameVi = values.nameVi,
            nameEn = values.nameVi,
            category = USER_FOOD_CATEGORY,
            descriptionVi = "",
            kcalPer100g = values.kcalPer100g,
            proteinG = values.proteinG,
            carbG = values.carbG,
            fatG = values.fatG,
            normalizedName = VietnameseText.normalize(values.nameVi),
            servingSizeG = values.servingSizeG,
            servingUnit = values.servingUnit,
            source = FoodSource.USER.name,
        )
        return food.copy(id = foodDao.insert(food))
    }

    /** Edits a user food. Seed foods are read-only; logged entries keep their snapshot. */
    suspend fun updateUserFood(food: FoodEntity, values: UserFoodValues): FoodEntity? {
        if (food.source != FoodSource.USER.name) return null
        val updated = food.copy(
            nameVi = values.nameVi,
            nameEn = values.nameVi,
            kcalPer100g = values.kcalPer100g,
            proteinG = values.proteinG,
            carbG = values.carbG,
            fatG = values.fatG,
            normalizedName = VietnameseText.normalize(values.nameVi),
            servingSizeG = values.servingSizeG,
            servingUnit = values.servingUnit,
        )
        foodDao.update(updated)
        return updated
    }

    suspend fun deleteUserFood(food: FoodEntity) = foodDao.softDeleteUserFood(food.id, clock())

    // ---- Logging ----

    /** Logs [portion] of [food] and marks it used (for "Gần đây"). Returns the new entry's id. */
    suspend fun logFood(food: FoodEntity, portion: FoodPortion, slot: MealSlot, epochDay: Long): Long {
        val id = mealDao.insert(FoodPortions.entry(food, portion, slot, epochDay))
        foodDao.markUsed(food.id, clock())
        return id
    }

    /** Logs typed kcal/macros (entryType MANUAL). */
    suspend fun logManual(name: String, totals: NutritionTotals, slot: MealSlot, epochDay: Long): Long =
        mealDao.insert(
            MealEntity(
                epochDay = epochDay,
                slot = slot.stored,
                nameVi = name,
                kcal = totals.kcal,
                proteinG = totals.proteinG,
                carbG = totals.carbG,
                fatG = totals.fatG,
                entryType = MealEntryType.MANUAL.name,
            ),
        )

    // Gate 5b-i — "+ Thêm" on a library recipe row: one standard serving, logged today as a snack.
    suspend fun addMeal(recipe: RecipeWithNutrition, slot: String = MealSlot.SNACK.stored) {
        addMeal(recipe.nameVi, recipe.standardTotals, slot, recipeId = recipe.recipeId, servings = 1.0)
    }

    // Gate 5c — Recipe Detail logs already-scaled totals (servings stepper + variant applied).
    // Stored as a RECIPE entry so the day view can re-portion it by servings later.
    suspend fun addMeal(
        nameVi: String,
        totals: NutritionTotals,
        slot: String,
        recipeId: Long? = null,
        servings: Double? = null,
        epochDay: Long = LocalDate.now().toEpochDay(),
    ) {
        mealDao.insert(
            MealEntity(
                epochDay = epochDay,
                slot = slot,
                nameVi = nameVi,
                kcal = totals.kcal,
                proteinG = totals.proteinG,
                carbG = totals.carbG,
                fatG = totals.fatG,
                entryType = if (recipeId != null) MealEntryType.RECIPE.name else MealEntryType.MANUAL.name,
                recipeId = recipeId,
                servings = if (recipeId != null) servings ?: 1.0 else null,
            ),
        )
    }

    /** Saves an edited entry (new portion, values or slot). */
    suspend fun updateMeal(meal: MealEntity) = mealDao.update(meal)

    /** Soft delete; pass the same entry to [restoreMeal] to undo. */
    suspend fun removeMeal(meal: MealEntity) = mealDao.softDelete(meal.id, clock())

    suspend fun restoreMeal(meal: MealEntity) = mealDao.restore(meal.id, clock())

    /** Undo of a fresh log: the row is soft-deleted like any other removal. */
    suspend fun removeMealById(id: Long) = mealDao.softDelete(id, clock())

    /** Entries the previous day had in [slot] — what [repeatPreviousDay] would copy. */
    suspend fun previousDayEntries(slot: MealSlot, epochDay: Long): List<MealEntity> =
        mealDao.getForDay(epochDay - 1).filter { MealSlot.fromStored(it.slot) == slot }

    /** "Lặp lại bữa hôm qua": copies the previous day's [slot] entries into [epochDay]. Returns the
     * new rows' ids (empty when the previous day had nothing in that slot), for undo. */
    suspend fun repeatPreviousDay(slot: MealSlot, epochDay: Long): List<Long> {
        val copies = DayLog.copySlot(mealDao.getForDay(epochDay - 1), slot, epochDay, clock())
        if (copies.isEmpty()) return emptyList()
        val ids = copies.map { mealDao.insert(it) }
        copies.mapNotNull { it.foodId }.distinct().forEach { foodDao.markUsed(it, clock()) }
        return ids
    }

    /** W2-J — entries of [fromEpochDay]..[toEpochDay] (inclusive), for the "Tuần này" card. */
    fun observeRange(fromEpochDay: Long, toEpochDay: Long): Flow<List<MealEntity>> =
        mealDao.observeForRange(fromEpochDay, toEpochDay)

    /** W2-J "Sao chép cả ngày": copies every entry of [fromDay] into [toDay]. Returns the new rows'
     * ids (empty when [fromDay] has nothing), for undo. */
    suspend fun copyDay(fromDay: Long, toDay: Long): List<Long> {
        val copies = DayLog.copyDay(mealDao.getForDay(fromDay), fromDay, toDay, clock())
        if (copies.isEmpty()) return emptyList()
        val ids = copies.map { mealDao.insert(it) }
        copies.mapNotNull { it.foodId }.distinct().forEach { foodDao.markUsed(it, clock()) }
        return ids
    }

    /** Undo of [repeatPreviousDay]/bulk adds: soft-deletes the given entries. */
    suspend fun removeMeals(ids: List<Long>) {
        val now = clock()
        ids.forEach { mealDao.softDelete(it, now) }
    }

    companion object {
        const val RECENT_LIMIT = 30
        const val USER_FOOD_CATEGORY = "Món của tôi"
    }
}
