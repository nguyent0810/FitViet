package com.fitviet.app.ui.programs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.local.entity.ProgramEntity
import com.fitviet.app.data.repository.ExerciseRepository
import com.fitviet.app.data.repository.ImportProgramResult
import com.fitviet.app.data.repository.ProgramRepository
import com.fitviet.app.domain.ProgramTransferData
import com.fitviet.app.util.ProgramFileReadResult
import com.fitviet.app.util.findDuplicateProgram
import com.fitviet.app.util.nextCopyTitle
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface ProgramImportUiState {
    data object Loading : ProgramImportUiState

    /** [reason] is never [ProgramFileReadResult.Ready]. */
    data class Failed(val reason: ProgramFileReadResult) : ProgramImportUiState

    data class Ready(
        val data: ProgramTransferData,
        /** Exercises in the file this device's library doesn't have; they are skipped on import. */
        val missingExerciseCount: Int,
        /** An existing program the file would duplicate: importing asks first. */
        val duplicate: ProgramEntity?,
        /** Title a deliberate duplicate gets ("Giáo án (2)"). */
        val copyTitle: String,
        val isImporting: Boolean = false,
    ) : ProgramImportUiState
}

/**
 * W2-I — the preview shown before a program file is imported, whether it came from the in-app picker
 * or from another app (Zalo, Files: see the manifest's intent filters). Nothing is written until the
 * user confirms; a file that duplicates an existing program asks first.
 */
class ProgramImportViewModel(
    private val readFile: suspend () -> ProgramFileReadResult,
    private val programRepository: ProgramRepository,
    private val exerciseRepository: ExerciseRepository,
    private val databaseReady: Deferred<Unit>,
) : ViewModel() {
    private val state = MutableStateFlow<ProgramImportUiState>(ProgramImportUiState.Loading)
    val uiState: StateFlow<ProgramImportUiState> = state.asStateFlow()

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            state.value = ProgramImportUiState.Loading
            val result = withContext(Dispatchers.IO) { readFile() }
            if (result !is ProgramFileReadResult.Ready) {
                state.value = ProgramImportUiState.Failed(result)
                return@launch
            }
            databaseReady.await()
            val library = exerciseRepository.getAll().mapTo(HashSet()) { it.nameVi }
            val existing = programRepository.observeAll().first()
            val missing = result.data.days.flatMap { it.exercises }.map { it.nameVi }.distinct().count { it !in library }
            state.value = ProgramImportUiState.Ready(
                data = result.data,
                missingExerciseCount = missing,
                duplicate = findDuplicateProgram(result.data, existing),
                copyTitle = nextCopyTitle(result.data.titleVi, existing.map { it.titleVi }),
            )
        }
    }

    /** Imports the previewed file; [asCopy] imports a duplicate under [ProgramImportUiState.Ready.copyTitle].
     * Null when nothing is ready or an import is already running. */
    suspend fun import(asCopy: Boolean): ImportProgramResult? {
        val ready = state.value as? ProgramImportUiState.Ready ?: return null
        if (ready.isImporting) return null
        state.update { (it as? ProgramImportUiState.Ready)?.copy(isImporting = true) ?: it }
        return try {
            programRepository.importProgram(ready.data, titleOverride = ready.copyTitle.takeIf { asCopy })
        } finally {
            state.update { (it as? ProgramImportUiState.Ready)?.copy(isImporting = false) ?: it }
        }
    }

    class Factory(
        private val readFile: suspend () -> ProgramFileReadResult,
        private val programRepository: ProgramRepository,
        private val exerciseRepository: ExerciseRepository,
        private val databaseReady: Deferred<Unit>,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ProgramImportViewModel(readFile, programRepository, exerciseRepository, databaseReady) as T
    }
}
