package com.fitviet.app.ui.handbook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.repository.HandbookRepository
import com.fitviet.app.domain.ExerciseBrowse
import com.fitviet.app.domain.MuscleGroupTile
import com.fitviet.app.ui.exercise.ExerciseLibraryStateHolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** The library landing: muscle-group tiles (null while loading) and the total count. */
data class ExerciseBrowseUiState(
    val tiles: List<MuscleGroupTile>? = null,
    val totalCount: Int = 0,
)

/**
 * r2-browse-groups — the exercise library ("Thư viện bài tập", route `handbook`). The Foods tab that
 * used to live here moved to Dinh dưỡng › Thực phẩm & món Việt, so this is exercises only: the
 * muscle-group landing ([browse]) plus the searchable, filterable list ([library]) it switches to
 * when the user types or opens "Tất cả bài tập".
 */
class HandbookViewModel(repository: HandbookRepository) : ViewModel() {
    private val exercises = repository.observe().map { it.exercises }

    val library = ExerciseLibraryStateHolder(exercises, viewModelScope)

    val browse: StateFlow<ExerciseBrowseUiState> = exercises
        .map { list -> ExerciseBrowseUiState(tiles = ExerciseBrowse.tiles(list), totalCount = list.size) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExerciseBrowseUiState())

    class Factory(private val repository: HandbookRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = HandbookViewModel(repository) as T
    }
}
