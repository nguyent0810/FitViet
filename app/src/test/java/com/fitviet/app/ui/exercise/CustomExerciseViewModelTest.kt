package com.fitviet.app.ui.exercise

import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.data.repository.CustomExerciseRepository
import com.fitviet.app.data.repository.CustomExerciseResult
import com.fitviet.app.domain.CustomExerciseError
import com.fitviet.app.domain.CustomExerciseInput
import com.fitviet.app.domain.CustomExerciseRules
import com.fitviet.app.domain.MovementType
import com.fitviet.app.domain.MuscleGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** W3-A — the custom exercise form in edit mode: prefill, update (not create), delete. */
@OptIn(ExperimentalCoroutinesApi::class)
class CustomExerciseViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    private class FakeRepository(var deleteResult: Boolean = true) : CustomExerciseRepository {
        val created = mutableListOf<CustomExerciseInput>()
        val updated = mutableListOf<Pair<Long, CustomExerciseInput>>()
        val deleted = mutableListOf<Long>()
        override fun observeCustom(): Flow<List<ExerciseEntity>> = flowOf(emptyList())
        override suspend fun createCustom(input: CustomExerciseInput): CustomExerciseResult {
            created += input
            return CustomExerciseResult.Saved(100)
        }
        override suspend fun updateCustom(id: Long, input: CustomExerciseInput): CustomExerciseResult {
            if (input.name.isBlank()) return CustomExerciseResult.Invalid(setOf(CustomExerciseError.NAME_BLANK))
            updated += id to input
            return CustomExerciseResult.Saved(id)
        }
        override suspend fun deleteCustom(id: Long): Boolean {
            deleted += id
            return deleteResult
        }
    }

    private val stored: ExerciseEntity = CustomExerciseRules.toEntity(
        CustomExerciseInput(
            name = "Kéo cáp mặt",
            muscleGroup = MuscleGroup.DELTOIDS,
            movementType = MovementType.ISOLATION,
            equipment = "Máy cáp",
            notes = "Khuỷu cao",
            setsMin = 2,
            setsMax = 4,
            repsMin = 12,
            repsMax = 20,
            restSeconds = 45,
        ),
    ).copy(id = 42)

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun createModeStillCreates() = runTest(dispatcher) {
        val repo = FakeRepository()
        val vm = CustomExerciseViewModel(repo)
        assertFalse(vm.uiState.value.isEditing)
        vm.updateName("Đẩy vai máy")
        vm.selectMuscleGroup(MuscleGroup.DELTOIDS)
        vm.save()
        advanceUntilIdle()
        assertEquals(1, repo.created.size)
        assertEquals(100L, vm.uiState.value.savedExerciseId)
    }

    @Test
    fun editModePrefillsFromTheStoredExercise() = runTest(dispatcher) {
        val vm = CustomExerciseViewModel(FakeRepository(), editingId = 42, load = { if (it == 42L) stored else null })
        assertTrue(vm.uiState.value.isLoading)
        advanceUntilIdle()
        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.isEditing)
        assertEquals("Kéo cáp mặt", state.name)
        assertEquals(MuscleGroup.DELTOIDS, state.muscleGroup)
        assertEquals(MovementType.ISOLATION, state.movementType)
        assertEquals("Máy cáp", state.equipment)
        assertEquals("Khuỷu cao", state.notes)
    }

    @Test
    fun savingInEditModeUpdatesAndKeepsFieldsTheFormDoesNotShow() = runTest(dispatcher) {
        val repo = FakeRepository()
        val vm = CustomExerciseViewModel(repo, editingId = 42, load = { stored })
        advanceUntilIdle()
        vm.updateName("Kéo cáp ngang mặt")
        vm.save()
        advanceUntilIdle()
        assertTrue(repo.created.isEmpty())
        val (id, input) = repo.updated.single()
        assertEquals(42L, id)
        assertEquals("Kéo cáp ngang mặt", input.name)
        assertEquals(12, input.repsMin)
        assertEquals(20, input.repsMax)
        assertEquals(45, input.restSeconds)
        assertEquals(42L, vm.uiState.value.savedExerciseId)
    }

    @Test
    fun aMissingOrDeletedExerciseShowsNotFound() = runTest(dispatcher) {
        val vm = CustomExerciseViewModel(FakeRepository(), editingId = 42, load = { stored.copy(deletedAt = 1L) })
        advanceUntilIdle()
        assertTrue(vm.uiState.value.notFound)
        vm.save()
        advanceUntilIdle()
        assertNull(vm.uiState.value.savedExerciseId)
    }

    @Test
    fun deleteSoftDeletesAndReportsDone() = runTest(dispatcher) {
        val repo = FakeRepository()
        val vm = CustomExerciseViewModel(repo, editingId = 42, load = { stored })
        advanceUntilIdle()
        vm.delete()
        advanceUntilIdle()
        assertEquals(listOf(42L), repo.deleted)
        assertTrue(vm.uiState.value.deleted)
        assertFalse(vm.uiState.value.deleteFailed)
    }

    @Test
    fun aFailedDeleteIsReportedAndCanBeRetried() = runTest(dispatcher) {
        val repo = FakeRepository(deleteResult = false)
        val vm = CustomExerciseViewModel(repo, editingId = 42, load = { stored })
        advanceUntilIdle()
        vm.delete()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.deleteFailed)
        assertFalse(vm.uiState.value.deleted)
        vm.consumeDeleteFailed()
        repo.deleteResult = true
        vm.delete()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.deleted)
    }

    @Test
    fun deleteDoesNothingInCreateMode() = runTest(dispatcher) {
        val repo = FakeRepository()
        val vm = CustomExerciseViewModel(repo)
        vm.delete()
        advanceUntilIdle()
        assertTrue(repo.deleted.isEmpty())
    }
}
