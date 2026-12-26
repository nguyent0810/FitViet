package com.fitviet.app.ui.settings

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.importer.ExerciseChoice
import com.fitviet.app.data.importer.ImportPlanner
import com.fitviet.app.data.importer.ImportPreview
import com.fitviet.app.data.importer.ImportReadResult
import com.fitviet.app.data.importer.ImportResult
import com.fitviet.app.data.importer.WeightUnit
import com.fitviet.app.data.importer.WorkoutImporter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ImportFailure { UnknownFormat, NoWorkouts, TooLarge, IoError }

sealed interface ImportUiState {
    data object PickFile : ImportUiState

    data object Reading : ImportUiState

    data class Failed(val reason: ImportFailure) : ImportUiState

    data class Review(
        val preview: ImportPreview,
        val choices: Map<String, ExerciseChoice>,
        /** KG or LB: what the file's numbers mean (the user can override an unknown unit). */
        val unit: WeightUnit,
        val unitFromFile: Boolean,
        val importing: Boolean = false,
    ) : ImportUiState {
        /** Sets that will be written with the current choices. */
        val setsToImport: Int get() = preview.setsToImport(choices)
    }

    data class Done(val result: ImportResult) : ImportUiState
}

/** W3-G — drives `ImportScreen`: pick → read → review → import → done. */
class ImportViewModel(private val importer: WorkoutImporter) : ViewModel() {
    private val _state = MutableStateFlow<ImportUiState>(ImportUiState.PickFile)
    val state: StateFlow<ImportUiState> = _state.asStateFlow()

    private val _importFailed = MutableStateFlow(false)

    /** True once after a failed write; the screen shows an error and clears it. */
    val importFailed: StateFlow<Boolean> = _importFailed.asStateFlow()

    fun onFilePicked(uri: Uri) {
        if (_state.value is ImportUiState.Reading) return
        _state.value = ImportUiState.Reading
        viewModelScope.launch {
            _state.value = when (val result = importer.read(uri)) {
                is ImportReadResult.Ready -> {
                    val fileUnit = result.preview.parsed.unit
                    ImportUiState.Review(
                        preview = result.preview,
                        choices = result.preview.items.associate { it.name to ImportPlanner.defaultChoice(it.match) },
                        unit = if (fileUnit == WeightUnit.LB) WeightUnit.LB else WeightUnit.KG,
                        unitFromFile = fileUnit != WeightUnit.UNKNOWN,
                    )
                }
                ImportReadResult.UnknownFormat -> ImportUiState.Failed(ImportFailure.UnknownFormat)
                ImportReadResult.NoWorkouts -> ImportUiState.Failed(ImportFailure.NoWorkouts)
                ImportReadResult.TooLarge -> ImportUiState.Failed(ImportFailure.TooLarge)
                ImportReadResult.IoError -> ImportUiState.Failed(ImportFailure.IoError)
            }
        }
    }

    fun setChoice(name: String, choice: ExerciseChoice) = updateReview { it.copy(choices = it.choices + (name to choice)) }

    fun setUnit(unit: WeightUnit) = updateReview { it.copy(unit = unit) }

    fun startOver() {
        _state.value = ImportUiState.PickFile
    }

    fun consumeImportFailed() {
        _importFailed.value = false
    }

    fun import(defaultTitle: String) {
        val review = _state.value as? ImportUiState.Review ?: return
        if (review.importing) return
        _state.value = review.copy(importing = true)
        viewModelScope.launch {
            try {
                val result = importer.import(review.preview, review.choices, review.unit, defaultTitle)
                _state.value = ImportUiState.Done(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Import failed", e)
                _state.value = review.copy(importing = false)
                _importFailed.value = true
            }
        }
    }

    private fun updateReview(transform: (ImportUiState.Review) -> ImportUiState.Review) {
        _state.update { current -> if (current is ImportUiState.Review && !current.importing) transform(current) else current }
    }

    class Factory(private val importer: WorkoutImporter) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ImportViewModel(importer) as T
    }

    private companion object {
        const val TAG = "ImportViewModel"
    }
}
