package com.fitviet.app.data.repository

import com.fitviet.app.data.local.dao.MealDao
import com.fitviet.app.data.local.dao.SettingsDao
import com.fitviet.app.data.local.entity.MealEntity
import com.fitviet.app.data.local.entity.SettingsEntity
import com.fitviet.app.domain.NutritionCalculator
import com.fitviet.app.domain.NutritionTargets
import com.fitviet.app.domain.NutritionTotals
import com.fitviet.app.domain.RecipeWithNutrition
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

private const val ADDED_MEAL_SLOT = "Bữa phụ"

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

class NutritionRepository(
    private val mealDao: MealDao,
    private val settingsDao: SettingsDao,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(): Flow<NutritionData> {
        val zone = ZoneId.systemDefault()

        // Re-subscribes to today's meals on midnight rollover — same pattern as DashboardRepository.
        val settingsFlow = settingsDao.observe()
            .map { it ?: SettingsEntity() }
            .map { Triple(it.nutritionTargets(), it.targetKcal != null, it.bodyProfilePrompted) }
            .distinctUntilChanged()
        return dayTicker(zone).flatMapLatest { today ->
            combine(mealDao.observeForDay(today.toEpochDay()), settingsFlow) { meals, (targets, hasProfile, prompted) ->
                NutritionData(
                    meals = meals,
                    totals = NutritionCalculator.compute(meals),
                    targets = targets,
                    hasBodyProfile = hasProfile,
                    bodyProfilePrompted = prompted,
                )
            }
        }
    }

    /** The user's daily targets (P0-4), live. */
    fun observeTargets(): Flow<NutritionTargets> =
        settingsDao.observe().map { (it ?: SettingsEntity()).nutritionTargets() }.distinctUntilChanged()

    // Gate 5b-i — a real recipe logged from the "Món & thực đơn" library. This (and the overload
    // below) is the ONLY way a meal gets logged: the old "+ Thêm món" preset rotation, which
    // silently inserted the next item of a hardcoded list the user never chose from, is gone —
    // that button now opens the library instead.
    // Defaults to [ADDED_MEAL_SLOT]; takes an explicit [slot]
    // so the Recipe Detail screen's slot-aware CTAs ("Bữa phụ" / "+ Thêm vào bữa trưa") can reuse
    // this same method rather than duplicating it. Delegates to the [NutritionTotals] overload
    // below using [RecipeWithNutrition.standardTotals] — the library row's own unscaled totals,
    // correct for that call site since the library never lets the user adjust servings/variant.
    suspend fun addMeal(recipe: RecipeWithNutrition, slot: String = ADDED_MEAL_SLOT) {
        addMeal(recipe.nameVi, recipe.standardTotals, slot)
    }

    // Gate 5c — Recipe Detail's own add-to-meal action takes already-scaled [NutritionTotals]
    // (servings stepper + variant pill applied) rather than [RecipeWithNutrition.standardTotals]
    // directly, since that field is always the recipe's base/STANDARD numbers regardless of what
    // the user picked on that screen.
    suspend fun addMeal(nameVi: String, totals: NutritionTotals, slot: String) {
        mealDao.insert(
            MealEntity(
                epochDay = LocalDate.now().toEpochDay(),
                slot = slot,
                nameVi = nameVi,
                kcal = totals.kcal,
                proteinG = totals.proteinG,
                carbG = totals.carbG,
                fatG = totals.fatG,
            ),
        )
    }

    suspend fun removeMeal(meal: MealEntity) = mealDao.softDelete(meal.id, System.currentTimeMillis())
}
