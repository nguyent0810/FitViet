package com.fitviet.app.ui.nutrition

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.local.entity.FoodEntity
import com.fitviet.app.data.local.entity.MealEntity
import com.fitviet.app.data.repository.NutritionData
import com.fitviet.app.data.repository.NutritionRepository
import com.fitviet.app.data.repository.ProfileRepository
import com.fitviet.app.domain.BodyProfile
import com.fitviet.app.domain.BodyProfileForm
import com.fitviet.app.domain.DayLog
import com.fitviet.app.domain.FoodPortion
import com.fitviet.app.domain.FoodPortions
import com.fitviet.app.domain.FoodSearch
import com.fitviet.app.domain.MealEntryType
import com.fitviet.app.domain.MealSlot
import com.fitviet.app.domain.MealSlotGroup
import com.fitviet.app.domain.NutritionCalculator
import com.fitviet.app.domain.NutritionTargets
import com.fitviet.app.domain.NutritionTotals
import com.fitviet.app.domain.UserFoodValues
import com.fitviet.app.data.repository.dayTicker
import java.time.LocalDate
import java.time.ZoneId
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Entries the previous day had in one slot — powers the "Như hôm qua" shortcut. */
data class PreviousSlotSummary(val count: Int, val kcal: Int)

data class NutritionUiState(
    /** The day shown and logged into (epoch day). */
    val epochDay: Long = LocalDate.now().toEpochDay(),
    val todayEpochDay: Long = LocalDate.now().toEpochDay(),
    val groups: List<MealSlotGroup> = DayLog.group(emptyList()),
    val totals: NutritionTotals = NutritionTotals(),
    /** P0-4 — the day's targets: personalised from the body profile, or the default without one. */
    val targets: NutritionTargets = NutritionTargets.DEFAULT,
    val hasBodyProfile: Boolean = false,
    val previousDay: Map<MealSlot, PreviousSlotSummary> = emptyMap(),
    /** Serving unit ("tô", "chén") of each food that has one, to label FOOD entries. */
    val foodUnits: Map<Long, String> = emptyMap(),
    /** Non-null while the body-profile sheet is open, holding its starting values. */
    val bodyProfileForm: BodyProfileForm? = null,
    /** The open sheet is the automatic first-visit prompt (offers "Để sau"), not a manual edit. */
    val isFirstBodyProfilePrompt: Boolean = false,
    /** False until the day has been read once, so the empty state never flashes for a user with meals. */
    val isLoaded: Boolean = false,
    val loadFailed: Boolean = false,
) {
    val isToday: Boolean get() = epochDay == todayEpochDay
    val isEmpty: Boolean get() = groups.all { it.entries.isEmpty() }
}

enum class QuickAddTab { RECENT, FAVORITES, MINE }

data class QuickAddUiState(
    val query: String = "",
    val tab: QuickAddTab = QuickAddTab.RECENT,
    /** Ranked search results while [query] is not blank. */
    val results: List<FoodEntity> = emptyList(),
    val recent: List<FoodEntity> = emptyList(),
    val favorites: List<FoodEntity> = emptyList(),
    val mine: List<FoodEntity> = emptyList(),
    val isLoaded: Boolean = false,
)

/** An entry opened for editing; [food] is its catalog food when it is a FOOD entry still resolvable. */
data class EditEntryState(val meal: MealEntity, val food: FoodEntity?)

/** One-shot results the screen turns into snackbars (with undo where it makes sense). */
sealed interface NutritionEvent {
    data class Logged(val name: String, val kcal: Int, val mealId: Long) : NutritionEvent
    data class Deleted(val meal: MealEntity) : NutritionEvent
    data class Repeated(val count: Int, val mealIds: List<Long>) : NutritionEvent
    data object NothingToRepeat : NutritionEvent
    data object Updated : NutritionEvent
    data class FoodSaved(val food: FoodEntity) : NutritionEvent
    data object FoodDeleted : NutritionEvent
    data object Failed : NutritionEvent
}

private data class BodyProfileSheetState(val form: BodyProfileForm, val isFirstPrompt: Boolean)

/**
 * P1-5 — the daily food log: a day switcher over [NutritionRepository.observeDay], the "Thêm nhanh"
 * sheet's search/tabs, logging (food / manual / repeat yesterday), editing and soft delete with undo.
 * Also hosts the P0-4 body-profile sheet, offered once automatically and on demand.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class NutritionViewModel(
    private val repository: NutritionRepository,
    private val profileRepository: ProfileRepository,
) : ViewModel() {
    private val sheet = MutableStateFlow<BodyProfileSheetState?>(null)
    private val today = MutableStateFlow(LocalDate.now().toEpochDay())
    /** Null follows today (so the screen rolls over at midnight); set by the day switcher. */
    private val pickedDay = MutableStateFlow<Long?>(null)
    private val query = MutableStateFlow("")
    private val tab = MutableStateFlow(QuickAddTab.RECENT)
    private val _editing = MutableStateFlow<EditEntryState?>(null)
    val editing: StateFlow<EditEntryState?> = _editing

    private val _events = Channel<NutritionEvent>(Channel.BUFFERED)
    val events: Flow<NutritionEvent> = _events.receiveAsFlow()

    init {
        // Keeps "today" right when the tab stays open across midnight.
        viewModelScope.launch { dayTicker(ZoneId.systemDefault()).collect { today.value = it.toEpochDay() } }
        viewModelScope.launch {
            val data = repository.observe().first()
            if (!data.hasBodyProfile && !data.bodyProfilePrompted) {
                sheet.value = BodyProfileSheetState(profileRepository.getBodyProfileForm(), isFirstPrompt = true)
            }
        }
    }

    private val retryKey = MutableStateFlow(0)
    private val selectedDay: Flow<Long> = combine(pickedDay, today) { picked, t -> picked ?: t }
    private fun currentDay(): Long = pickedDay.value ?: today.value

    private val foodUnits: Flow<Map<Long, String>> = repository.observeFoods()
        .map { foods -> foods.mapNotNull { f -> FoodPortions.unitName(f.servingUnit)?.let { f.id to it } }.toMap() }
        .flowOn(Dispatchers.Default)

    private data class DaySnapshot(val day: Long, val today: Long, val data: NutritionData, val previous: List<MealEntity>)

    private fun dayState(): Flow<NutritionUiState> = selectedDay.flatMapLatest { day ->
        combine(repository.observeDay(day), repository.observeMeals(day - 1), today) { data, previous, t ->
            DaySnapshot(day, t, data, previous)
        }
    }.combine(sheet) { snap, sheetState -> snap to sheetState }
        .combine(foodUnits.onStart { emit(emptyMap()) }) { (snap, sheetState), units ->
        val (day, t, data, previous) = snap
        NutritionUiState(
            epochDay = day,
            todayEpochDay = t,
            groups = DayLog.group(data.meals),
            totals = data.totals,
            targets = data.targets,
            hasBodyProfile = data.hasBodyProfile,
            previousDay = previous.groupBy { MealSlot.fromStored(it.slot) }
                .mapValues { (_, entries) -> PreviousSlotSummary(entries.size, NutritionCalculator.compute(entries).kcal) },
            bodyProfileForm = sheetState?.form,
            isFirstBodyProfilePrompt = sheetState?.isFirstPrompt == true,
            foodUnits = units,
            isLoaded = true,
        )
    }

    /** [retry] re-subscribes after a read failure (shown as an error state with "Thử lại"). */
    val uiState: StateFlow<NutritionUiState> = retryKey.flatMapLatest {
        dayState().catch { e ->
            Log.e(TAG, "Could not read the food log", e)
            emit(NutritionUiState(isLoaded = true, loadFailed = true))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NutritionUiState())

    fun retry() {
        retryKey.value++
    }

    private val searchResults: Flow<List<FoodEntity>> = combine(repository.observeFoods(), query) { foods, q ->
        FoodSearch.rank(foods, q)
    }.flowOn(Dispatchers.Default)

    val quickAdd: StateFlow<QuickAddUiState> = combine(
        combine(query, tab, searchResults) { q, t, r -> Triple(q, t, r) },
        repository.observeRecentFoods(),
        repository.observeFavoriteFoods(),
        repository.observeUserFoods(),
    ) { (q, t, results), recent, favorites, mine ->
        QuickAddUiState(q, t, if (q.isBlank()) emptyList() else results, recent, favorites, mine, isLoaded = true)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), QuickAddUiState())

    /** Called when the screen resumes, so a tab left open overnight shows the new day. */
    fun refreshToday() {
        today.value = LocalDate.now().toEpochDay()
    }

    // ---- Day switcher ----

    fun selectDay(epochDay: Long) {
        val t = LocalDate.now().toEpochDay()
        today.value = t
        pickedDay.value = epochDay.coerceAtMost(t).takeUnless { it == t }
    }

    fun shiftDay(delta: Int) = selectDay(currentDay() + delta)

    /** Where the main "Thêm nhanh" button logs by default: the slot matching the time of day. */
    fun defaultSlot(): MealSlot = MealSlot.forHour(LocalTime.now().hour)

    // ---- Quick add ----

    fun setQuery(value: String) {
        query.value = value.take(MAX_QUERY)
    }

    fun selectTab(value: QuickAddTab) {
        tab.value = value
    }

    fun resetQuickAdd() {
        query.value = ""
    }

    fun logFood(food: FoodEntity, portion: FoodPortion, slot: MealSlot) = launchSafely {
        val day = currentDay()
        val id = repository.logFood(food, portion, slot, day)
        val kcal = FoodPortions.totals(food, portion).kcal
        _events.send(NutritionEvent.Logged(food.nameVi, kcal, id))
    }

    fun logManual(name: String, totals: NutritionTotals, slot: MealSlot) = launchSafely {
        val id = repository.logManual(name, totals, slot, currentDay())
        _events.send(NutritionEvent.Logged(name, totals.kcal, id))
    }

    fun undoLog(mealId: Long) = launchSafely { repository.removeMealById(mealId) }

    fun repeatPreviousDay(slot: MealSlot) = launchSafely {
        val ids = repository.repeatPreviousDay(slot, currentDay())
        _events.send(if (ids.isEmpty()) NutritionEvent.NothingToRepeat else NutritionEvent.Repeated(ids.size, ids))
    }

    fun undoRepeat(ids: List<Long>) = launchSafely { repository.removeMeals(ids) }

    fun toggleFavorite(food: FoodEntity) = launchSafely { repository.setFavorite(food, !food.isFavorite) }

    /** Creates or edits a "Món của tôi" food; [onSaved] receives the stored food (e.g. to log it next). */
    fun saveUserFood(existing: FoodEntity?, values: UserFoodValues, onSaved: (FoodEntity) -> Unit = {}) = launchSafely {
        val saved = if (existing == null) repository.createUserFood(values) else repository.updateUserFood(existing, values)
        if (saved != null) {
            _events.send(NutritionEvent.FoodSaved(saved))
            onSaved(saved)
        }
    }

    fun deleteUserFood(food: FoodEntity) = launchSafely {
        repository.deleteUserFood(food)
        _events.send(NutritionEvent.FoodDeleted)
    }

    // ---- Editing entries ----

    fun openEntry(meal: MealEntity) = launchSafely {
        val food = if (meal.entryType == MealEntryType.FOOD.name) meal.foodId?.let { repository.getFood(it) } else null
        _editing.value = EditEntryState(meal, food)
    }

    fun closeEntry() {
        _editing.value = null
    }

    fun saveEntry(updated: MealEntity) = launchSafely {
        _editing.value = null
        repository.updateMeal(updated)
        _events.send(NutritionEvent.Updated)
    }

    fun removeMeal(meal: MealEntity) = launchSafely {
        _editing.value = null
        repository.removeMeal(meal)
        _events.send(NutritionEvent.Deleted(meal))
    }

    fun restoreMeal(meal: MealEntity) = launchSafely { repository.restoreMeal(meal) }

    // ---- Body profile (P0-4) ----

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

    private fun launchSafely(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Nutrition action failed", e)
                _events.send(NutritionEvent.Failed)
            }
        }
    }

    class Factory(
        private val repository: NutritionRepository,
        private val profileRepository: ProfileRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = NutritionViewModel(repository, profileRepository) as T
    }

    private companion object {
        const val TAG = "NutritionViewModel"
        const val MAX_QUERY = 60
    }
}
