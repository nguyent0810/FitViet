package com.fitviet.app.ui.exercise

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.data.repository.AddExerciseToTodayResult
import com.fitviet.app.data.repository.ExerciseRepository
import com.fitviet.app.data.repository.MonthlyPlanRepository
import com.fitviet.app.data.repository.WorkoutRepository
import com.fitviet.app.data.repository.dayTicker
import com.fitviet.app.domain.ExerciseHistoryEntry
import com.fitviet.app.domain.ExerciseLibrary
import com.fitviet.app.domain.ExerciseProgressSummary
import com.fitviet.app.domain.TodayMonthlyPlanCard
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The one-line inline feedback shown above the "Thêm vào buổi hôm nay" button after a tap —
 * mapped to localized copy by the screen. */
enum class AddToTodayMessage { ADDED, ALREADY_IN_SESSION, DAY_LOCKED, NO_TRAINABLE_DAY, FAILED }

data class ExerciseDetailUiState(
    val exercise: ExerciseEntity? = null,
    val isLoading: Boolean = true,
    /**
     * Whether "Thêm vào buổi hôm nay" is offered at all: true only while TODAY resolves to a real
     * training session in the active monthly plan ([TodayMonthlyPlanCard.Training]). With no plan,
     * a finished plan, a rest day, an exercise-less day or an already-completed session there is
     * nothing to add to, and the screen hides the button entirely rather than showing one that
     * can only fail.
     */
    val canAddToToday: Boolean = false,
    /** This exercise is already one of today's session rows — the button shows its "added" state
     * and is disabled (there is deliberately no remove-from-here action). Live: flips the moment
     * the add below lands, or if the plan changes elsewhere. */
    val isInTodaySession: Boolean = false,
    /** Today's session already has a linked workout session (started/abandoned), so its exercise
     * list is frozen — same lock rule as regenerate/swap. The button is shown disabled with an
     * explanation instead of letting the tap fail. */
    val isTodayLocked: Boolean = false,
    /** True from tap until the write returns — disables the button so a double-tap can't add twice. */
    val isAdding: Boolean = false,
    val addMessage: AddToTodayMessage? = null,
    /** Feature #10 (Gate 46) — backs the "Tiến bộ" tab, newest first. */
    val history: List<ExerciseHistoryEntry> = emptyList(),
    /** W3 — chart/PR summary derived from [history]. */
    val progress: ExerciseProgressSummary = ExerciseProgressSummary.from(emptyList()),
    /** W3 — "Bài thay thế": same muscle group, ranked by [ExerciseLibrary.alternatives]. */
    val alternatives: List<ExerciseEntity> = emptyList(),
    /** R2 — the exercise's variant family (itself included, base first); empty when standalone. */
    val variants: List<ExerciseEntity> = emptyList(),
)

/**
 * "Thêm vào buổi hôm nay" is a REAL action as of this revision: [addToToday] appends this exercise
 * to today's session in the active monthly plan via
 * [MonthlyPlanRepository.addExerciseToToday]. It replaced a `toggleAdded()` that only flipped a
 * local boolean — the button looked like it did something and wrote nothing.
 */
class ExerciseDetailViewModel(
    private val exerciseId: Long,
    repository: ExerciseRepository,
    workoutRepository: WorkoutRepository,
    private val monthlyPlanRepository: MonthlyPlanRepository,
) : ViewModel() {

    private data class TodaySessionInfo(
        val isTrainable: Boolean = false,
        val containsExercise: Boolean = false,
        val isLocked: Boolean = false,
    )

    private data class AddState(val isAdding: Boolean = false, val message: AddToTodayMessage? = null)

    private val addState = MutableStateFlow(AddState())

    /** Today's session, as it concerns this exercise. Re-resolved at local midnight ([dayTicker])
     * and whenever the plan/day/exercise rows change. A failure reading the plan degrades to "no
     * trainable day" (button hidden) instead of taking the whole screen's state flow down. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val todaySession: Flow<TodaySessionInfo> = dayTicker(ZoneId.systemDefault())
        .flatMapLatest { today -> monthlyPlanRepository.observeTodaySession(today) }
        .flatMapLatest { card ->
            if (card is TodayMonthlyPlanCard.Training) {
                combine(
                    monthlyPlanRepository.observeExercisesForDay(card.dayId),
                    monthlyPlanRepository.observeIsDayLocked(card.dayId),
                ) { rows, isLocked ->
                    TodaySessionInfo(
                        isTrainable = true,
                        containsExercise = rows.any { it.exerciseId == exerciseId },
                        isLocked = isLocked,
                    )
                }
            } else {
                flowOf(TodaySessionInfo())
            }
        }
        .catch { emit(TodaySessionInfo()) }

    // The exercise fetch is a genuine one-shot (it never changes), wrapped in `flow {}` rather
    // than a separate `viewModelScope.launch` so it composes into the same combine/stateIn shape
    // every other ViewModel in this codebase uses — `combine` tolerates this source completing
    // after its single emission, it just keeps using that last value for later combinations.
    private data class ExerciseWithAlternatives(
        val exercise: ExerciseEntity?,
        val alternatives: List<ExerciseEntity>,
        val variants: List<ExerciseEntity> = emptyList(),
    )

    /** One-shot: the exercise plus its ranked swaps (the whole library is read once, off the main
     * thread; a failure reading the library only drops the alternatives). */
    private val exerciseAndAlternatives: Flow<ExerciseWithAlternatives> = flow {
        val exercise = repository.getById(exerciseId)
        emit(ExerciseWithAlternatives(exercise, emptyList()))
        if (exercise != null) {
            val related = try {
                withContext(Dispatchers.Default) {
                    val all = repository.getAll()
                    ExerciseWithAlternatives(
                        exercise = exercise,
                        alternatives = ExerciseLibrary.alternatives(exercise, ExerciseLibrary.index(all)),
                        variants = ExerciseLibrary.variantsOf(exercise, all),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            if (related != null && (related.alternatives.isNotEmpty() || related.variants.isNotEmpty())) emit(related)
        }
    }

    val uiState: StateFlow<ExerciseDetailUiState> = combine(
        exerciseAndAlternatives,
        workoutRepository.observeHistoryForExercise(exerciseId),
        todaySession,
        addState,
    ) { loaded, history, today, add ->
        ExerciseDetailUiState(
            exercise = loaded.exercise,
            alternatives = loaded.alternatives,
            variants = loaded.variants,
            progress = ExerciseProgressSummary.from(history),
            isLoading = false,
            canAddToToday = today.isTrainable,
            isInTodaySession = today.containsExercise,
            isTodayLocked = today.isLocked,
            isAdding = add.isAdding,
            addMessage = add.message,
            history = history,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExerciseDetailUiState())

    /**
     * Appends this exercise to today's session. No-ops while a previous tap is still writing, and
     * when the UI state already says the action can't apply (not trainable / already in the
     * session / locked) — the repository re-checks all of that itself inside its transaction, so
     * these guards only save a pointless round trip. [isAdding][ExerciseDetailUiState.isAdding]
     * flips synchronously, before the suspending write, so a fast double-tap can't add twice.
     * The "added" button state itself is not set here: it comes from observing today's rows.
     */
    fun addToToday() {
        val state = uiState.value
        if (addState.value.isAdding) return
        if (!state.canAddToToday || state.isInTodaySession || state.isTodayLocked) return
        addState.value = AddState(isAdding = true, message = null)
        viewModelScope.launch {
            val message = try {
                when (monthlyPlanRepository.addExerciseToToday(exerciseId, LocalDate.now())) {
                    is AddExerciseToTodayResult.Added -> AddToTodayMessage.ADDED
                    AddExerciseToTodayResult.AlreadyInSession -> AddToTodayMessage.ALREADY_IN_SESSION
                    AddExerciseToTodayResult.DayLocked -> AddToTodayMessage.DAY_LOCKED
                    AddExerciseToTodayResult.NoTrainableDay -> AddToTodayMessage.NO_TRAINABLE_DAY
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AddToTodayMessage.FAILED
            }
            addState.update { it.copy(isAdding = false, message = message) }
        }
    }

    class Factory(
        private val exerciseId: Long,
        private val repository: ExerciseRepository,
        private val workoutRepository: WorkoutRepository,
        private val monthlyPlanRepository: MonthlyPlanRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ExerciseDetailViewModel(exerciseId, repository, workoutRepository, monthlyPlanRepository) as T
    }
}
