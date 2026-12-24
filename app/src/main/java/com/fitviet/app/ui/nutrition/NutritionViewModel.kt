package com.fitviet.app.ui.nutrition

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.local.entity.MealEntity
import com.fitviet.app.data.repository.NutritionRepository
import com.fitviet.app.domain.NutritionTotals
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NutritionUiState(
    val meals: List<MealEntity> = emptyList(),
    val totals: NutritionTotals = NutritionTotals(),
    /** False only for the placeholder state before today's meals have been read once — lets the
     * screen tell "nothing logged today" (show the empty state) apart from "not loaded yet" (show
     * nothing), so a user who HAS meals never sees the empty hint flash on open. */
    val isLoaded: Boolean = false,
)

/** Redesign Gate 5b-ii — [com.fitviet.app.data.local.entity.MealPlanMealEntity]-derived state
 * (`hasActivePlan`, `plannedMeals`) removed: the whole `PlannedMealsSection` it fed was a Gate 5a
 * continuity carry-over, explicitly documented there as retired once the Kế hoạch tuần tab
 * (`NutritionLibraryScreen`/`NutritionLibraryViewModel`) shipped its own `nutrition/plan` entry
 * point — which it now has. `mealPlanRepository`/`recipeRepository` dropped from the constructor
 * since nothing else here used them.
 *
 * Adding a meal is no longer this ViewModel's job at all: "+ Thêm món" used to call an
 * `addNextPreset()` here that silently logged the next item of a hardcoded rotation (the user never
 * picked anything). The button now opens the searchable library, whose own ViewModel logs the
 * recipe the user actually chooses. */
class NutritionViewModel(private val repository: NutritionRepository) : ViewModel() {
    val uiState: StateFlow<NutritionUiState> = repository.observe()
        .map { data -> NutritionUiState(meals = data.meals, totals = data.totals, isLoaded = true) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NutritionUiState())

    fun removeMeal(meal: MealEntity) {
        viewModelScope.launch { repository.removeMeal(meal) }
    }

    class Factory(private val repository: NutritionRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = NutritionViewModel(repository) as T
    }
}
