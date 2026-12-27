package com.fitviet.app.ui.exercise

import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.domain.EquipmentCategory
import com.fitviet.app.domain.EquipmentType
import com.fitviet.app.domain.ExerciseDifficulty
import com.fitviet.app.domain.ExerciseLibrary
import com.fitviet.app.domain.ExerciseLibraryQuery
import com.fitviet.app.domain.ExerciseSort
import com.fitviet.app.domain.IndexedExercise
import com.fitviet.app.domain.MovementPattern
import com.fitviet.app.domain.MuscleGroup
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class ExerciseLibraryUiState(
    val isLoading: Boolean = true,
    val query: ExerciseLibraryQuery = ExerciseLibraryQuery(),
    val results: List<ExerciseEntity> = emptyList(),
    val totalCount: Int = 0,
    /** Muscle groups that have at least one exercise, in [MuscleGroup] order — the quick chips. */
    val availableGroups: List<MuscleGroup> = emptyList(),
    /** R2 — movement patterns present in the library, for the filter sheet. */
    val availablePatterns: List<MovementPattern> = emptyList(),
    /** R2 — main implements present in the library, most exercises first. */
    val availableEquipment: List<EquipmentType> = emptyList(),
)

/**
 * Search / filter / sort state for the exercise library, shared by the Handbook's "Bài tập" tab
 * and the per-muscle-group screen (which starts with its group pre-selected). A plain holder owned
 * by a ViewModel (it takes the ViewModel's scope), so both screens keep their existing ViewModel
 * factories. The search index is rebuilt only when the exercise list changes; filtering runs on
 * [Dispatchers.Default].
 */
class ExerciseLibraryStateHolder(
    exercises: Flow<List<ExerciseEntity>>,
    scope: CoroutineScope,
    initialQuery: ExerciseLibraryQuery = ExerciseLibraryQuery(),
) {
    private val query = MutableStateFlow(initialQuery)

    private class Index(
        val items: List<IndexedExercise>,
        val groups: List<MuscleGroup>,
        val patterns: List<MovementPattern>,
        val equipment: List<EquipmentType>,
    )

    private val index = exercises.map { list ->
        val items = ExerciseLibrary.index(list)
        Index(
            items = items,
            groups = MuscleGroup.entries.filter { group -> list.any { it.muscleGroupCode == group.name } },
            patterns = ExerciseLibrary.availablePatterns(items),
            equipment = ExerciseLibrary.availableEquipment(items),
        )
    }.flowOn(Dispatchers.Default)

    val state: StateFlow<ExerciseLibraryUiState> = combine(index, query) { idx, q ->
        ExerciseLibraryUiState(
            isLoading = false,
            query = q,
            results = ExerciseLibrary.apply(idx.items, q),
            totalCount = idx.items.size,
            availableGroups = idx.groups,
            availablePatterns = idx.patterns,
            availableEquipment = idx.equipment,
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), ExerciseLibraryUiState(query = initialQuery))

    fun setText(text: String) = query.update { it.copy(text = text.take(MAX_QUERY_LENGTH)) }
    fun toggleGroup(group: MuscleGroup) = query.update { it.copy(muscleGroups = it.muscleGroups.toggle(group)) }
    fun selectOnlyGroup(group: MuscleGroup?) = query.update { it.copy(muscleGroups = setOfNotNull(group)) }
    fun toggleEquipment(category: EquipmentCategory) = query.update { it.copy(equipment = it.equipment.toggle(category)) }
    fun togglePattern(pattern: MovementPattern) = query.update { it.copy(patterns = it.patterns.toggle(pattern)) }
    fun toggleEquipmentType(type: EquipmentType) = query.update { it.copy(equipmentTypes = it.equipmentTypes.toggle(type)) }
    fun toggleDifficulty(difficulty: ExerciseDifficulty) = query.update { it.copy(difficulties = it.difficulties.toggle(difficulty)) }
    fun setSort(sort: ExerciseSort) = query.update { it.copy(sort = sort) }

    /** Clears filters and text, keeping [keepGroups] (the per-group screen keeps its group). */
    fun clear(keepGroups: Set<MuscleGroup> = emptySet()) = query.update { ExerciseLibraryQuery(muscleGroups = keepGroups) }

    private fun <T> Set<T>.toggle(item: T): Set<T> = if (item in this) this - item else this + item

    companion object {
        const val MAX_QUERY_LENGTH = 60
    }
}
