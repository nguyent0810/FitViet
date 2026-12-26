package com.fitviet.app.ui.recap

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.highlights.HighlightsRepository
import com.fitviet.app.data.highlights.RecapIndex
import com.fitviet.app.domain.recap.Recap
import com.fitviet.app.domain.recap.RecapPeriod
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface RecapStoryUiState {
    data object Loading : RecapStoryUiState
    data object Failed : RecapStoryUiState
    data class Ready(val recap: Recap) : RecapStoryUiState
}

/** One recap's story. Opening it marks it opened, so Home stops promoting it. */
@OptIn(ExperimentalCoroutinesApi::class)
class RecapStoryViewModel(private val repository: HighlightsRepository, val period: RecapPeriod) : ViewModel() {
    private val attempt = MutableStateFlow(0)

    val uiState: StateFlow<RecapStoryUiState> = attempt.flatMapLatest {
        repository.observeRecap(period)
            .map<Recap, RecapStoryUiState> { RecapStoryUiState.Ready(it) }
            .catch { emit(RecapStoryUiState.Failed) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecapStoryUiState.Loading)

    init {
        repository.markRecapOpened(period)
    }

    fun retry() {
        attempt.value++
    }

    class Factory(private val repository: HighlightsRepository, private val period: RecapPeriod) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = RecapStoryViewModel(repository, period) as T
    }
}

sealed interface RecapHubUiState {
    data object Loading : RecapHubUiState
    data object Failed : RecapHubUiState
    data class Ready(val index: RecapIndex) : RecapHubUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class RecapHubViewModel(private val repository: HighlightsRepository) : ViewModel() {
    private val attempt = MutableStateFlow(0)

    val uiState: StateFlow<RecapHubUiState> = attempt.flatMapLatest {
        repository.observeRecapIndex()
            .map<RecapIndex, RecapHubUiState> { RecapHubUiState.Ready(it) }
            .catch { emit(RecapHubUiState.Failed) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecapHubUiState.Loading)

    fun retry() {
        attempt.value++
    }

    class Factory(private val repository: HighlightsRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = RecapHubViewModel(repository) as T
    }
}
