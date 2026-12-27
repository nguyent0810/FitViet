package com.fitviet.app.ui.handbook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.repository.HandbookRepository
import com.fitviet.app.domain.EquipmentType
import com.fitviet.app.domain.ExerciseBrowse
import com.fitviet.app.domain.ExerciseLibrary
import com.fitviet.app.domain.ExerciseLibraryQuery
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.domain.MuscleRegion
import com.fitviet.app.domain.RegionCount
import com.fitviet.app.ui.exercise.ExerciseLibraryStateHolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** The group screen's header: the hero map, the muscle sub-filter and the equipment chips. */
data class MuscleGroupHeaderState(
    val totalInGroup: Int = 0,
    /** Map colours for the hero: the group's tile levels, or the selected muscle lit over a dimmed group. */
    val levels: Map<MuscleRegion, Int> = emptyMap(),
    /** Muscles of the group to narrow by (empty when there is nothing to choose). */
    val regions: List<RegionCount> = emptyList(),
    val selectedRegion: MuscleRegion? = null,
    /** Regions the hero names: the selected one, else the group's own or (whole-body) its lit ones. */
    val namedRegions: List<MuscleRegion> = emptyList(),
    /** R2 — concrete main implements that occur in this group, most exercises first, for the quick chips. */
    val equipment: List<EquipmentType> = emptyList(),
)

/**
 * One muscle group's exercises (r2-browse-groups upgrade of Gate E5). The list is the shared library
 * state holder (equipment / difficulty filters, sorting) over the group's exercises, narrowed further
 * by an optional muscle ([selectRegion], e.g. Xô inside Lưng).
 */
class HandbookMuscleGroupViewModel(val group: MuscleGroup, repository: HandbookRepository) : ViewModel() {
    private val members = repository.observe().map { data -> data.exercises.filter { it.muscleGroupCode == group.name } }
    private val region = MutableStateFlow<MuscleRegion?>(null)

    val library = ExerciseLibraryStateHolder(
        exercises = combine(members, region) { list, r -> ExerciseBrowse.filterByRegion(list, r) },
        scope = viewModelScope,
        initialQuery = ExerciseLibraryQuery(muscleGroups = setOf(group)),
    )

    val header: StateFlow<MuscleGroupHeaderState> = combine(members, region) { list, selected ->
        val tileLevels = ExerciseBrowse.levels(group, list)
        val regions = ExerciseBrowse.regionsOf(group, list)
        val chosen = selected?.takeIf { s -> regions.any { it.region == s } }
        MuscleGroupHeaderState(
            totalInGroup = list.size,
            levels = if (chosen == null) tileLevels else tileLevels.mapValues { DIMMED_LEVEL } + (chosen to FULL_LEVEL),
            regions = regions,
            selectedRegion = chosen,
            namedRegions = when {
                chosen != null -> listOf(chosen)
                ExerciseBrowse.isWholeBody(group) -> tileLevels.filterValues { it >= NAMED_LEVEL }.keys.sortedBy { it.ordinal }
                else -> MuscleRegion.ofGroup(group).toList()
            },
            equipment = ExerciseLibrary.availableEquipment(ExerciseLibrary.index(list)),
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MuscleGroupHeaderState())

    fun selectRegion(value: MuscleRegion?) {
        region.value = value
    }

    class Factory(private val group: MuscleGroup, private val repository: HandbookRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = HandbookMuscleGroupViewModel(group, repository) as T
    }

    private companion object {
        const val FULL_LEVEL = 4
        const val DIMMED_LEVEL = 1
        /** A whole-body group names the muscles its exercises work most (levels 3–4). */
        const val NAMED_LEVEL = 3
    }
}
