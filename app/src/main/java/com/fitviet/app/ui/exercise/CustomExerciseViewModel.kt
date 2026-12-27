package com.fitviet.app.ui.exercise

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.repository.CustomExerciseRepository
import com.fitviet.app.data.repository.CustomExerciseResult
import com.fitviet.app.domain.CustomExerciseError
import com.fitviet.app.domain.CustomExerciseInput
import com.fitviet.app.domain.CustomExerciseRules
import com.fitviet.app.domain.CustomMotion
import com.fitviet.app.domain.CustomMotionRules
import com.fitviet.app.data.local.entity.ExerciseEntity
import kotlinx.coroutines.CancellationException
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
    /** r2-motion-polish — "Kiểu chuyển động" (optional): drives the exercise's animation. */
    val motion: CustomMotion? = null,
    /** True while [motion] is the form's own suggestion (the user has not picked or cleared one). */
    val motionSuggested: Boolean = false,
    /** Likely movements for the chosen muscle group and equipment, best first (shown as quick picks). */
    val motionSuggestions: List<CustomMotion> = emptyList(),
    val errors: Set<CustomExerciseError> = emptySet(),
    /** Shown after a save attempt without a muscle group. */
    val missingMuscleGroup: Boolean = false,
    val isSaving: Boolean = false,
    val savedExerciseId: Long? = null,
    /** W3-A — editing an existing custom exercise (vs. creating one). */
    val isEditing: Boolean = false,
    /** Edit mode only: the exercise is still being read. */
    val isLoading: Boolean = false,
    /** Edit mode only: the exercise no longer exists (deleted elsewhere) or could not be read. */
    val notFound: Boolean = false,
    val isDeleting: Boolean = false,
    /** Set once the exercise was deleted; the screen then leaves. */
    val deleted: Boolean = false,
    /** A delete that failed (the row was already gone or the write threw). */
    val deleteFailed: Boolean = false,
)

/**
 * P1-7 — the "Tạo bài tập riêng" form; since W3-A also "Sửa bài tập riêng" ([editingId] set): the
 * form is prefilled from the stored row ([CustomExerciseRules.toInput]), saving goes through
 * [CustomExerciseRepository.updateCustom] and the exercise can be deleted (soft delete: logged
 * sessions keep showing its name).
 */
class CustomExerciseViewModel(
    private val repository: CustomExerciseRepository,
    private val editingId: Long? = null,
    private val load: suspend (Long) -> ExerciseEntity? = { null },
) : ViewModel() {
    private val _uiState = MutableStateFlow(CustomExerciseUiState(isEditing = editingId != null, isLoading = editingId != null))
    val uiState: StateFlow<CustomExerciseUiState> = _uiState.asStateFlow()

    /** The stored exercise as form input, so fields the form doesn't show (sets/reps range, rest,
     * difficulty, secondary muscles) survive an edit unchanged. */
    private var baseInput: CustomExerciseInput? = null

    /** While the user hasn't chosen a movement, the best suggestion pre-fills it. */
    private var motionAuto = editingId == null

    init {
        if (editingId != null) {
            viewModelScope.launch {
                val entity = try {
                    load(editingId)?.takeIf { it.isCustom && it.deletedAt == null }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    null
                }
                if (entity == null) {
                    _uiState.update { it.copy(isLoading = false, notFound = true) }
                } else {
                    val input = CustomExerciseRules.toInput(entity)
                    baseInput = input
                    // An exercise saved before the movement picker existed gets a suggestion (shown in the preview, stored on save).
                    motionAuto = input.motion == null
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            name = input.name,
                            muscleGroup = input.muscleGroup,
                            movementType = input.movementType,
                            equipment = input.equipment,
                            notes = input.notes,
                            motion = input.motion,
                        ).withSuggestions()
                    }
                }
            }
        }
    }

    fun updateName(value: String) = _uiState.update { it.copy(name = value, errors = it.errors - NAME_ERRORS) }
    fun selectMuscleGroup(group: MuscleGroup) = _uiState.update { it.copy(muscleGroup = group, missingMuscleGroup = false).withSuggestions() }
    fun selectMovementType(type: MovementType) = _uiState.update { it.copy(movementType = type).withSuggestions() }
    fun selectEquipment(value: String) = _uiState.update { it.copy(equipment = value).withSuggestions() }

    /** The user's own pick; suggestions stop overriding it. Picking the current one again clears it. */
    fun selectMotion(motion: CustomMotion) {
        motionAuto = false
        _uiState.update { if (it.motion == motion && !it.motionSuggested) it.copy(motion = null, motionSuggested = false) else it.copy(motion = motion, motionSuggested = false) }
    }

    /** "Không chọn": no movement, so no animation (the placeholder). */
    fun clearMotion() {
        motionAuto = false
        _uiState.update { it.copy(motion = null, motionSuggested = false) }
    }

    private fun CustomExerciseUiState.withSuggestions(): CustomExerciseUiState {
        val group = muscleGroup ?: return copy(motionSuggestions = emptyList())
        val list = CustomMotionRules.suggestions(group, equipment, movementType)
        return if (motionAuto) copy(motionSuggestions = list, motion = list.firstOrNull(), motionSuggested = list.isNotEmpty()) else copy(motionSuggestions = list)
    }
    fun updateNotes(value: String) = _uiState.update { it.copy(notes = value) }

    fun save() {
        val state = _uiState.value
        if (state.isSaving || state.savedExerciseId != null || state.isLoading || state.deleted) return
        val group = state.muscleGroup
        if (group == null) {
            _uiState.update { it.copy(missingMuscleGroup = true) }
            return
        }
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val input = baseInput?.copy(
                name = state.name,
                muscleGroup = group,
                movementType = state.movementType,
                equipment = state.equipment,
                notes = state.notes,
                motion = state.motion,
            ) ?: CustomExerciseInput(
                name = state.name,
                muscleGroup = group,
                movementType = state.movementType,
                equipment = state.equipment,
                notes = state.notes,
                motion = state.motion,
            )
            val result = if (editingId != null) repository.updateCustom(editingId, input) else repository.createCustom(input)
            when (result) {
                is CustomExerciseResult.Saved -> _uiState.update { it.copy(isSaving = false, savedExerciseId = result.exerciseId) }
                is CustomExerciseResult.Invalid -> _uiState.update { it.copy(isSaving = false, errors = result.errors) }
                CustomExerciseResult.NotFound -> _uiState.update { it.copy(isSaving = false, notFound = true) }
            }
        }
    }

    /** Edit mode only. Soft-deletes the exercise; the screen leaves once [CustomExerciseUiState.deleted]. */
    fun delete() {
        val id = editingId ?: return
        val state = _uiState.value
        if (state.isDeleting || state.deleted || state.isSaving) return
        _uiState.update { it.copy(isDeleting = true, deleteFailed = false) }
        viewModelScope.launch {
            val ok = try {
                repository.deleteCustom(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            }
            _uiState.update { it.copy(isDeleting = false, deleted = ok, deleteFailed = !ok) }
        }
    }

    fun consumeDeleteFailed() = _uiState.update { it.copy(deleteFailed = false) }

    class Factory(
        private val repository: CustomExerciseRepository,
        private val editingId: Long? = null,
        private val load: suspend (Long) -> ExerciseEntity? = { null },
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = CustomExerciseViewModel(repository, editingId, load) as T
    }

    private companion object {
        val NAME_ERRORS = setOf(CustomExerciseError.NAME_BLANK, CustomExerciseError.NAME_TAKEN, CustomExerciseError.NAME_TOO_LONG)
    }
}
