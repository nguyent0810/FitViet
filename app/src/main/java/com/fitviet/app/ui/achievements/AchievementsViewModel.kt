package com.fitviet.app.ui.achievements

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.highlights.HighlightsRepository
import com.fitviet.app.domain.achievements.AchievementBoard
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class AchievementsUiState(
    val isLoaded: Boolean = false,
    val loadFailed: Boolean = false,
    val board: AchievementBoard? = null,
    /** Badges that were new when the screen opened. They keep their "Mới" mark for this visit even
     * though they are marked seen right away. */
    val newOnOpen: Set<String> = emptySet(),
)

class AchievementsViewModel(private val repository: HighlightsRepository) : ViewModel() {
    private var newSnapshot: Set<String>? = null

    private val attempt = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<AchievementsUiState> = attempt.flatMapLatest {
        repository.observeBoard()
            .map { board ->
                val snapshot = newSnapshot ?: board.newItems.map { it.achievement.id }.toSet().also { ids ->
                    newSnapshot = ids
                    if (ids.isNotEmpty()) repository.markSeen(ids)
                }
                AchievementsUiState(isLoaded = true, board = board, newOnOpen = snapshot)
            }
            .catch { emit(AchievementsUiState(isLoaded = true, loadFailed = true)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AchievementsUiState())

    fun retry() {
        attempt.value++
    }

    class Factory(private val repository: HighlightsRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AchievementsViewModel(repository) as T
    }
}
