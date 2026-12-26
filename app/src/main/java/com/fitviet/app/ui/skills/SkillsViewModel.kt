package com.fitviet.app.ui.skills

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.repository.AddExerciseToTodayResult
import com.fitviet.app.data.repository.MonthlyPlanRepository
import com.fitviet.app.data.skills.SkillsRepository
import com.fitviet.app.data.skills.SkillsSnapshot
import com.fitviet.app.domain.skills.SkillBoard
import com.fitviet.app.domain.skills.SkillTreeId
import com.fitviet.app.domain.skills.StepProgress
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** One celebration: the newest step mastered since the last visit, plus how many others came with it. */
data class SkillCelebration(
    val step: StepProgress,
    val treeId: SkillTreeId,
    /** The step that opened next in that tree (null when the tree is now complete). */
    val next: StepProgress?,
    val treeSize: Int,
    val others: Int,
) {
    val treeComplete: Boolean get() = next == null
}

data class SkillsUiState(
    val isLoaded: Boolean = false,
    val loadFailed: Boolean = false,
    val snapshot: SkillsSnapshot? = null,
    val celebration: SkillCelebration? = null,
    /** Exercise id being added to today's workout, so the button can't be tapped twice. */
    val addingExerciseId: Long? = null,
)

/** Results of "Thêm vào buổi hôm nay", shown once by the screen (snackbar + haptic). */
enum class AddResult { ADDED, ALREADY, NO_DAY, DAY_LOCKED, FAILED }

/**
 * Backs both the skill overview and a single tree. Progress comes straight from the log through
 * [SkillsRepository]; the only write besides adding to today is marking celebrated steps.
 */
class SkillsViewModel(
    private val repository: SkillsRepository,
    private val monthlyPlanRepository: MonthlyPlanRepository,
) : ViewModel() {

    private val attempt = MutableStateFlow(0)
    private val celebration = MutableStateFlow<SkillCelebration?>(null)
    private val adding = MutableStateFlow<Long?>(null)
    private val results = Channel<AddResult>(Channel.BUFFERED)

    val addResults: Flow<AddResult> = results.receiveAsFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val snapshots: Flow<SkillsUiState> = attempt.flatMapLatest {
        repository.observe()
            .onEach(::celebrateIfNew)
            .map { SkillsUiState(isLoaded = true, snapshot = it) }
            .catch { emit(SkillsUiState(isLoaded = true, loadFailed = true)) }
    }

    val uiState: StateFlow<SkillsUiState> = combine(snapshots, celebration, adding) { state, party, addingId ->
        state.copy(celebration = party, addingExerciseId = addingId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SkillsUiState())

    /** Shows the newest unseen mastered step once and marks every done step as celebrated right away,
     * so leaving the screen mid-celebration never replays it. */
    private fun celebrateIfNew(snapshot: SkillsSnapshot) {
        val fresh = snapshot.newlyMastered
        if (fresh.isEmpty() || celebration.value != null) return
        val top = fresh.first()
        val tree = SkillBoard.treeOf(top.step.id, snapshot.trees) ?: return
        celebration.value = SkillCelebration(
            step = top,
            treeId = tree.tree.id,
            next = tree.current,
            treeSize = tree.steps.size,
            others = fresh.size - 1,
        )
        repository.acknowledge(snapshot.trees)
    }

    fun dismissCelebration() {
        celebration.value = null
    }

    fun retry() {
        attempt.value++
    }

    fun addToToday(exerciseId: Long) {
        if (adding.value != null) return
        adding.value = exerciseId
        viewModelScope.launch {
            val result = try {
                when (monthlyPlanRepository.addExerciseToToday(exerciseId, LocalDate.now())) {
                    is AddExerciseToTodayResult.Added -> AddResult.ADDED
                    AddExerciseToTodayResult.AlreadyInSession -> AddResult.ALREADY
                    AddExerciseToTodayResult.NoTrainableDay -> AddResult.NO_DAY
                    AddExerciseToTodayResult.DayLocked -> AddResult.DAY_LOCKED
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AddResult.FAILED
            }
            adding.update { null }
            results.send(result)
        }
    }

    class Factory(
        private val repository: SkillsRepository,
        private val monthlyPlanRepository: MonthlyPlanRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = SkillsViewModel(repository, monthlyPlanRepository) as T
    }
}
