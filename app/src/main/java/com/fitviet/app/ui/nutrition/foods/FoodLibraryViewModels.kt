package com.fitviet.app.ui.nutrition.foods

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.local.entity.FoodEntity
import com.fitviet.app.data.repository.NutritionRepository
import com.fitviet.app.domain.FoodGroupSummary
import com.fitviet.app.domain.FoodGroups
import com.fitviet.app.domain.FoodPortion
import com.fitviet.app.domain.FoodPortions
import com.fitviet.app.domain.FoodSort
import com.fitviet.app.domain.MealSlot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/** What happened after a "+" from the food library. */
sealed interface FoodLibraryEvent {
    data class Logged(val name: String, val kcal: Int, val mealId: Long, val slot: MealSlot) : FoodLibraryEvent
    data object Failed : FoodLibraryEvent
}

/**
 * Logging from the food library (both screens): the portion sheet's "Thêm" writes to today's log in
 * the chosen meal, with undo. Same repository calls as the Dinh dưỡng tab's quick add.
 */
class FoodLibraryLogger(private val repository: NutritionRepository, private val scope: CoroutineScope) {
    private val channel = Channel<FoodLibraryEvent>(Channel.BUFFERED)
    val events: Flow<FoodLibraryEvent> = channel.receiveAsFlow()

    fun log(food: FoodEntity, portion: FoodPortion, slot: MealSlot) = launchSafely {
        val id = repository.logFood(food, portion, slot, LocalDate.now().toEpochDay())
        channel.send(FoodLibraryEvent.Logged(food.nameVi, FoodPortions.totals(food, portion).kcal, id, slot))
    }

    fun undo(mealId: Long) = launchSafely { repository.removeMealById(mealId) }

    /** [food] as it was before the tap: its flag says which way the star turns. */
    fun toggleFavorite(food: FoodEntity) = launchSafely { repository.setFavorite(food, !food.isFavorite) }

    private fun launchSafely(block: suspend () -> Unit) {
        scope.launch {
            try {
                block()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Food library action failed", e)
                channel.send(FoodLibraryEvent.Failed)
            }
        }
    }

    private companion object {
        const val TAG = "FoodLibrary"
    }
}

data class FoodLibraryUiState(
    /** Null while loading. */
    val groups: List<FoodGroupSummary>? = null,
    val totalCount: Int = 0,
    val query: String = "",
    val results: List<FoodEntity> = emptyList(),
) {
    val isSearching: Boolean get() = query.isNotBlank()
}

/** r2-browse-groups — Dinh dưỡng › "Thực phẩm & món Việt": food-group tiles and name search. */
class FoodLibraryViewModel(repository: NutritionRepository) : ViewModel() {
    private val query = MutableStateFlow("")
    private val foods = repository.observeFoods()
    private val groups = foods.map { list -> list to FoodGroups.summarize(list) }.flowOn(Dispatchers.Default)

    val logger = FoodLibraryLogger(repository, viewModelScope)

    val uiState: StateFlow<FoodLibraryUiState> = combine(groups, query) { (list, summaries), q ->
        FoodLibraryUiState(groups = summaries, totalCount = list.size, query = q, results = FoodGroups.search(list, q))
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FoodLibraryUiState())

    fun setQuery(value: String) {
        query.value = value.take(MAX_QUERY)
    }

    class Factory(private val repository: NutritionRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = FoodLibraryViewModel(repository) as T
    }

    companion object {
        const val MAX_QUERY = 60
    }
}

data class FoodGroupUiState(
    val category: String,
    /** Null while loading or when the group is empty. */
    val summary: FoodGroupSummary? = null,
    val foods: List<FoodEntity> = emptyList(),
    val sort: FoodSort = FoodSort.NAME,
    val isLoading: Boolean = true,
)

/** One food group: its foods, sortable by name, kcal or protein. */
class FoodGroupViewModel(val category: String, repository: NutritionRepository) : ViewModel() {
    private val sort = MutableStateFlow(FoodSort.NAME)

    val logger = FoodLibraryLogger(repository, viewModelScope)

    val uiState: StateFlow<FoodGroupUiState> = combine(repository.observeFoods(), sort) { all, s ->
        val members = all.filter { it.category == category }
        FoodGroupUiState(
            category = category,
            summary = FoodGroups.summarize(members).firstOrNull(),
            foods = FoodGroups.sort(members, s),
            sort = s,
            isLoading = false,
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FoodGroupUiState(category))

    fun setSort(value: FoodSort) {
        sort.value = value
    }

    class Factory(private val category: String, private val repository: NutritionRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = FoodGroupViewModel(category, repository) as T
    }
}
