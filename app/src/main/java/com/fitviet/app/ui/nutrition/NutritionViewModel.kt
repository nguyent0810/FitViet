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
import com.fitviet.app.domain.KcalRingMode
import com.fitviet.app.domain.MealEntryType
import com.fitviet.app.domain.MealSlot
import com.fitviet.app.domain.MealSlotGroup
import com.fitviet.app.domain.NutritionCalculator
import com.fitviet.app.domain.NutritionTargets
import com.fitviet.app.domain.NutritionTotals
import com.fitviet.app.domain.NutritionWeek
import com.fitviet.app.domain.NutritionWeekSummary
import com.fitviet.app.domain.PortionSize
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
    /** W2-J — foods with "Nhỏ / Vừa / Lớn" sizes, so their entries read "tô nhỏ" instead of "0,75 tô". */
    val sizedFoods: Set<Long> = emptySet(),
    /** Non-null while the body-profile sheet is open, holding its starting values. */
    val bodyProfileForm: BodyProfileForm? = null,
    /** W2-J — the inline "Cá nhân hoá mục tiêu calo" card: no profile yet and not dismissed. It
     * replaces the sheet that used to open by itself and cover "Thêm nhanh" on the first visit. */
    val showProfilePrompt: Boolean = false,
    /** W2-J — "Tăng cân" reads the ring as a minimum to reach ("còn thiếu … để đạt"). */
    val ringMode: KcalRingMode = KcalRingMode.DEFICIT_OR_MAINTAIN,
    /** W2-J — the "Tuần này" card for the shown day's week (null until read). */
    val week: NutritionWeekSummary? = null,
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
    /** W2-J — a whole day copied; the screen has already moved to [targetDay]. */
    data class DayCopied(val count: Int, val mealIds: List<Long>, val sourceDay: Long, val targetDay: Long) : NutritionEvent
    data object NothingToRepeat : NutritionEvent
    data object NothingToCopy : NutritionEvent
    data object Updated : NutritionEvent
    data class FoodSaved(val food: FoodEntity) : NutritionEvent
    data object FoodDeleted : NutritionEvent
    data object Failed : NutritionEvent
}


/**
 * P1-5 — the daily food log: a day switcher over [NutritionRepository.observeDay], the "Thêm nhanh"
 * sheet's search/tabs, logging (food / manual / repeat yesterday), editing and soft delete with undo.
 * Also hosts the P0-4 body-profile sheet (on demand; the first visit shows an inline prompt card
 * instead of opening it by itself), the W2-J week card, whole-day copy and the surplus ring mode.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class NutritionViewModel(
    private val repository: NutritionRepository,
    private val profileRepository: ProfileRepository,
) : ViewModel() {
    private val sheet = MutableStateFlow<BodyProfileForm?>(null)
    /** W1-F flag, kept outside Room: re-read on resume and after the profile is saved. */
    private val weightGain = MutableStateFlow(false)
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
        refreshWeightGain()
    }

    private fun refreshWeightGain() {
        viewModelScope.launch {
            weightGain.value = runCatching { profileRepository.isWeightGainGoal() }.getOrDefault(false)
        }
    }

    private val retryKey = MutableStateFlow(0)
    private val selectedDay: Flow<Long> = combine(pickedDay, today) { picked, t -> picked ?: t }
    private fun currentDay(): Long = pickedDay.value ?: today.value

    private data class FoodLabels(val units: Map<Long, String> = emptyMap(), val sized: Set<Long> = emptySet())

    private val foodLabels: Flow<FoodLabels> = repository.observeFoods()
        .map { foods ->
            FoodLabels(
                units = foods.mapNotNull { f -> FoodPortions.unitName(f.servingUnit)?.let { f.id to it } }.toMap(),
                sized = foods.filter(PortionSize::appliesTo).map { it.id }.toSet(),
            )
        }
        .flowOn(Dispatchers.Default)

    private data class DaySnapshot(val day: Long, val today: Long, val data: NutritionData, val previous: List<MealEntity>)

    /** The shown day's Monday–Sunday week, re-read only when the week changes. */
    private val weekSummary: Flow<NutritionWeekSummary> = combine(selectedDay, today) { day, t -> NutritionWeek.weekStart(day) to t }
        .flatMapLatest { (start, t) -> repository.observeRange(start, start + 6).map { NutritionWeek.summarize(it, start, t) } }

    private data class Extras(val labels: FoodLabels, val sheet: BodyProfileForm?, val weightGain: Boolean, val week: NutritionWeekSummary?)

    private val extras: Flow<Extras> = combine(
        foodLabels.onStart { emit(FoodLabels()) },
        sheet,
        weightGain,
        weekSummary.map<NutritionWeekSummary, NutritionWeekSummary?> { it }.onStart { emit(null) },
    ) { labels, form, gain, week -> Extras(labels, form, gain, week) }

    private fun dayState(): Flow<NutritionUiState> = selectedDay.flatMapLatest { day ->
        combine(repository.observeDay(day), repository.observeMeals(day - 1), today) { data, previous, t ->
            DaySnapshot(day, t, data, previous)
        }
    }.combine(extras) { snap, extra ->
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
            bodyProfileForm = extra.sheet,
            showProfilePrompt = !data.hasBodyProfile && !data.bodyProfilePrompted,
            ringMode = if (extra.weightGain) KcalRingMode.SURPLUS else KcalRingMode.DEFICIT_OR_MAINTAIN,
            week = extra.week?.takeIf { it.contains(day) },
            foodUnits = extra.labels.units,
            sizedFoods = extra.labels.sized,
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
        refreshWeightGain()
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

    /** W2-J "Sao chép cả ngày": copies the shown day into [targetDay] (never a future day) and moves
     * there so the result is visible; the snackbar offers undo. */
    fun copyDayTo(targetDay: Long) = launchSafely {
        val from = currentDay()
        val to = targetDay.coerceAtMost(LocalDate.now().toEpochDay())
        if (to == from) return@launchSafely
        val ids = repository.copyDay(from, to)
        if (ids.isEmpty()) {
            _events.send(NutritionEvent.NothingToCopy)
        } else {
            selectDay(to)
            _events.send(NutritionEvent.DayCopied(ids.size, ids, from, to))
        }
    }

    /** Undo of [copyDayTo]: removes the copies and goes back to the day they came from. */
    fun undoCopy(ids: List<Long>, sourceDay: Long) = launchSafely {
        repository.removeMeals(ids)
        selectDay(sourceDay)
    }

    /**
     * W2-J — Home's "Ghi bữa ăn" asked for the quick-add sheet. Returns true once per request and
     * switches back to today, since that shortcut always means "log what I'm eating now".
     */
    fun consumeQuickAddRequest(): Boolean {
        if (!NutritionQuickAddRequest.consume()) return false
        selectDay(LocalDate.now().toEpochDay())
        return true
    }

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
        viewModelScope.launch { sheet.value = profileRepository.getBodyProfileForm() }
    }

    fun dismissBodyProfileSheet() {
        sheet.value = null
    }

    /** "Để sau" on the inline prompt card: it stays reachable from the targets row and Settings. */
    fun dismissProfilePrompt() {
        viewModelScope.launch { profileRepository.markBodyProfilePrompted() }
    }

    fun saveBodyProfile(profile: BodyProfile) {
        sheet.value = null
        viewModelScope.launch {
            profileRepository.saveBodyProfile(profile)
            weightGain.value = profileRepository.isWeightGainGoal()
        }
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
