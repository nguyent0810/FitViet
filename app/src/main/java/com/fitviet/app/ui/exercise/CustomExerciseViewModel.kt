package com.fitviet.app.ui.exercise

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.repository.CustomExerciseRepository
import com.fitviet.app.data.repository.CustomExerciseResult
import com.fitviet.app.domain.CustomExerciseError
import com.fitviet.app.domain.CustomExerciseInput
import com.fitviet.app.domain.MovementType
import com.fitviet.app.domain.MuscleGroup
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Stored equipment values offered as chips (the Vietnamese literals [com.fitviet.app.domain.EquipmentProfiles]
 * matches against, so a custom "Tạ đơn" exercise shows up in home-dumbbell plans). */
val CUSTOM_EXERCISE_EQUIPMENT = listOf("Không thiết bị", "Tạ đơn", "Tạ đòn", "Máy tập", "Máy cáp", "Dây kháng lực", "Tạ ấm")

data class CustomExerciseUiState(
    val name: String = "",
    val muscleGroup: MuscleGroup? = null,
    val movementType: MovementType = MovementType.COMPOUND,
    val equipment: String = CUSTOM_EXERCISE_EQUIPMENT.first(),
    val notes: String = "",
    val errors: Set<CustomExerciseError> = emptySet(),
    /** Shown after a save attempt without a muscle group. */
    val missingMuscleGroup: Boolean = false,
    val isSaving: Boolean = false,
    val savedExerciseId: Long? = null,
)

/** P1-7 — the minimal "Tạo bài tập riêng" form (create only; editing reuses the repository API later). */
class CustomExerciseViewModel(private val repository: CustomExerciseRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(CustomExerciseUiState())
    val uiState: StateFlow<CustomExerciseUiState> = _uiState.asStateFlow()

    fun updateName(value: String) = _uiState.update { it.copy(name = value, errors = it.errors - NAME_ERRORS) }
    fun selectMuscleGroup(group: MuscleGroup) = _uiState.update { it.copy(muscleGroup = group, missingMuscleGroup = false) }
    fun selectMovementType(type: MovementType) = _uiState.update { it.copy(movementType = type) }
    fun selectEquipment(value: String) = _uiState.update { it.copy(equipment = value) }
    fun updateNotes(value: String) = _uiState.update { it.copy(notes = value) }

    fun save() {
        val state = _uiState.value
        if (state.isSaving || state.savedExerciseId != null) return
        val group = state.muscleGroup
        if (group == null) {
            _uiState.update { it.copy(missingMuscleGroup = true) }
            return
        }
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val input = CustomExerciseInput(
                name = state.name,
                muscleGroup = group,
                movementType = state.movementType,
                equipment = state.equipment,
                notes = state.notes,
            )
            when (val result = repository.createCustom(input)) {
                is CustomExerciseResult.Saved -> _uiState.update { it.copy(isSaving = false, savedExerciseId = result.exerciseId) }
                is CustomExerciseResult.Invalid -> _uiState.update { it.copy(isSaving = false, errors = result.errors) }
                CustomExerciseResult.NotFound -> _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    class Factory(private val repository: CustomExerciseRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = CustomExerciseViewModel(repository) as T
    }

    private companion object {
        val NAME_ERRORS = setOf(CustomExerciseError.NAME_BLANK, CustomExerciseError.NAME_TAKEN, CustomExerciseError.NAME_TOO_LONG)
    }
}
