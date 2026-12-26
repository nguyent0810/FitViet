package com.fitviet.app.ui.nutrition

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.local.entity.MealEntity
import com.fitviet.app.data.repository.NutritionRepository
import com.fitviet.app.data.repository.ProfileRepository
import com.fitviet.app.domain.BodyProfile
import com.fitviet.app.domain.BodyProfileForm
import com.fitviet.app.domain.NutritionTargets
import com.fitviet.app.domain.NutritionTotals
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NutritionUiState(
    val meals: List<MealEntity> = emptyList(),
    val totals: NutritionTotals = NutritionTotals(),
    /** P0-4 — the day's targets: personalised from the body profile, or the default without one. */
    val targets: NutritionTargets = NutritionTargets.DEFAULT,
    val hasBodyProfile: Boolean = false,
    /** Non-null while the body-profile sheet is open, holding its starting values. */
    val bodyProfileForm: BodyProfileForm? = null,
    /** The open sheet is the automatic first-visit prompt (offers "Để sau"), not a manual edit. */
    val isFirstBodyProfilePrompt: Boolean = false,
    /** False only for the placeholder state before today's meals have been read once — lets the
     * screen tell "nothing logged today" (show the empty state) apart from "not loaded yet" (show
     * nothing), so a user who HAS meals never sees the empty hint flash on open. */
    val isLoaded: Boolean = false,
)

private data class BodyProfileSheetState(val form: BodyProfileForm, val isFirstPrompt: Boolean)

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
 * recipe the user actually chooses.
 *
 * P0-4 — also hosts the body-profile sheet: offered once automatically, the first time this tab
 * opens without a profile, and on demand from the summary card's "Sửa"/"Cá nhân hoá" link. */
class NutritionViewModel(
    private val repository: NutritionRepository,
    private val profileRepository: ProfileRepository,
) : ViewModel() {
    private val sheet = MutableStateFlow<BodyProfileSheetState?>(null)

    init {
        viewModelScope.launch {
            val data = repository.observe().first()
            if (!data.hasBodyProfile && !data.bodyProfilePrompted) {
                sheet.value = BodyProfileSheetState(profileRepository.getBodyProfileForm(), isFirstPrompt = true)
            }
        }
    }

    val uiState: StateFlow<NutritionUiState> = combine(repository.observe(), sheet) { data, sheetState ->
        NutritionUiState(
            meals = data.meals,
            totals = data.totals,
            targets = data.targets,
            hasBodyProfile = data.hasBodyProfile,
            bodyProfileForm = sheetState?.form,
            isFirstBodyProfilePrompt = sheetState?.isFirstPrompt == true,
            isLoaded = true,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NutritionUiState())

    fun removeMeal(meal: MealEntity) {
        viewModelScope.launch { repository.removeMeal(meal) }
    }

    fun openBodyProfileSheet() {
        viewModelScope.launch { sheet.value = BodyProfileSheetState(profileRepository.getBodyProfileForm(), isFirstPrompt = false) }
    }

    /** Closing the sheet without saving — after the first prompt it is not offered again. */
    fun dismissBodyProfileSheet() {
        val wasFirstPrompt = sheet.value?.isFirstPrompt == true
        sheet.value = null
        if (wasFirstPrompt) viewModelScope.launch { profileRepository.markBodyProfilePrompted() }
    }

    fun saveBodyProfile(profile: BodyProfile) {
        sheet.value = null
        viewModelScope.launch { profileRepository.saveBodyProfile(profile) }
    }

    class Factory(
        private val repository: NutritionRepository,
        private val profileRepository: ProfileRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = NutritionViewModel(repository, profileRepository) as T
    }
}
