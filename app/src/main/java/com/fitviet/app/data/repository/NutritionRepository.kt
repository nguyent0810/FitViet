package com.fitviet.app.data.repository

import com.fitviet.app.data.local.dao.MealDao
import com.fitviet.app.data.local.entity.MealEntity
import com.fitviet.app.domain.NutritionCalculator
import com.fitviet.app.domain.NutritionTotals
import com.fitviet.app.domain.RecipeWithNutrition
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

private const val ADDED_MEAL_SLOT = "Bữa phụ"

data class NutritionData(
    val meals: List<MealEntity>,
    val totals: NutritionTotals,
)

class NutritionRepository(private val mealDao: MealDao) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(): Flow<NutritionData> {
        val zone = ZoneId.systemDefault()

        // Re-subscribes to today's meals on midnight rollover — same pattern as DashboardRepository.
        return dayTicker(zone).flatMapLatest { today ->
            mealDao.observeForDay(today.toEpochDay()).map { meals ->
                NutritionData(meals = meals, totals = NutritionCalculator.compute(meals))
            }
        }
    }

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

    suspend fun removeMeal(meal: MealEntity) = mealDao.delete(meal)
}
