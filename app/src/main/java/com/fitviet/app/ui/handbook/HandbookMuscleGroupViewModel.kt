package com.fitviet.app.ui.handbook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.repository.HandbookRepository
import com.fitviet.app.domain.ExerciseLibraryQuery
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.ui.exercise.ExerciseLibraryStateHolder
import kotlinx.coroutines.flow.map

/** Gate E5 — one muscle group's exercises. W3: backed by the same library state holder as the
 * Handbook's Exercises tab, with [group] fixed, so search, equipment/difficulty filters and sorting
 * work here too. */
class HandbookMuscleGroupViewModel(val group: MuscleGroup, repository: HandbookRepository) : ViewModel() {
    val library = ExerciseLibraryStateHolder(
        exercises = repository.observe().map { data -> data.exercises.filter { it.muscleGroupCode == group.name } },
        scope = viewModelScope,
        initialQuery = ExerciseLibraryQuery(muscleGroups = setOf(group)),
    )

    class Factory(private val group: MuscleGroup, private val repository: HandbookRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = HandbookMuscleGroupViewModel(group, repository) as T
    }
}
