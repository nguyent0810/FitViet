package com.fitviet.app.ui.exercise

import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.data.repository.CustomExerciseRepository
import com.fitviet.app.data.repository.CustomExerciseResult
import com.fitviet.app.domain.CustomExerciseError
import com.fitviet.app.domain.CustomExerciseInput
import com.fitviet.app.domain.CustomExerciseRules
import com.fitviet.app.domain.CustomMotion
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

    // r2-motion-polish — the "Kiểu chuyển động" picker.

    @Test
    fun aMovementIsSuggestedFromMuscleAndEquipmentUntilTheUserPicks() = runTest(dispatcher) {
        val repo = FakeRepository()
        val vm = CustomExerciseViewModel(repo)
        assertNull("no suggestion before a muscle group", vm.uiState.value.motion)
        vm.selectMuscleGroup(MuscleGroup.CHEST)
        vm.selectEquipment("Tạ đòn")
        assertEquals(CustomMotion.BENCH_PRESS, vm.uiState.value.motion)
        assertTrue(vm.uiState.value.motionSuggested)
        vm.selectEquipment("Máy cáp")
        assertEquals("follows the equipment while it is a suggestion", CustomMotion.CHEST_FLY, vm.uiState.value.motion)
        vm.selectMotion(CustomMotion.PUSH_UP)
        vm.selectEquipment("Tạ đơn")
        assertEquals("the user's pick sticks", CustomMotion.PUSH_UP, vm.uiState.value.motion)
        assertFalse(vm.uiState.value.motionSuggested)
        assertEquals(CustomMotion.BENCH_PRESS, vm.uiState.value.motionSuggestions.first())
        vm.updateName("Đẩy ngực của tôi")
        vm.save()
        advanceUntilIdle()
        assertEquals(CustomMotion.PUSH_UP, repo.created.single().motion)
    }

    @Test
    fun theMovementCanBeCleared() = runTest(dispatcher) {
        val repo = FakeRepository()
        val vm = CustomExerciseViewModel(repo)
        vm.selectMuscleGroup(MuscleGroup.BACK)
        vm.clearMotion()
        vm.selectEquipment("Máy cáp")
        assertNull(vm.uiState.value.motion)
        vm.updateName("Kéo lạ")
        vm.save()
        advanceUntilIdle()
        assertNull(repo.created.single().motion)
    }

    @Test
    fun editingAnOldCustomExerciseSuggestsAMovementAndAStoredOneIsKept() = runTest(dispatcher) {
        val old = CustomExerciseViewModel(FakeRepository(), editingId = 42, load = { stored })
        advanceUntilIdle()
        assertEquals(CustomMotion.LATERAL_RAISE, old.uiState.value.motion)
        assertTrue(old.uiState.value.motionSuggested)

        val withMotion = CustomExerciseRules.toEntity(CustomExerciseRules.toInput(stored).copy(motion = CustomMotion.REAR_DELT_FLY)).copy(id = 42)
        val vm = CustomExerciseViewModel(FakeRepository(), editingId = 42, load = { withMotion })
        advanceUntilIdle()
        assertEquals(CustomMotion.REAR_DELT_FLY, vm.uiState.value.motion)
        assertFalse(vm.uiState.value.motionSuggested)
        vm.selectEquipment("Tạ đơn")
        assertEquals(CustomMotion.REAR_DELT_FLY, vm.uiState.value.motion)
    }
}
