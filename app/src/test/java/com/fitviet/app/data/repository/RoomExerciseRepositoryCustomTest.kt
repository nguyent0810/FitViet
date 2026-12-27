package com.fitviet.app.data.repository

import com.fitviet.app.data.local.dao.ExerciseDao
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.data.local.seed.SeedData
import com.fitviet.app.domain.CustomExerciseError
import com.fitviet.app.domain.CustomExerciseInput
import com.fitviet.app.domain.CustomExerciseRules
import com.fitviet.app.domain.ExerciseDifficulty
import com.fitviet.app.domain.MovementType
import com.fitviet.app.domain.MuscleGroup
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** P1-7 — create/edit/delete custom exercises through [RoomExerciseRepository]. */
class RoomExerciseRepositoryCustomTest {

    /** In-memory [ExerciseDao] with the same filtering rules as the real queries. */
    private class FakeExerciseDao(seed: List<ExerciseEntity>) : ExerciseDao {
        val rows = MutableStateFlow(seed.mapIndexed { i, e -> e.copy(id = (i + 1).toLong()) })
        private fun live() = rows.value.filter { it.deletedAt == null }.sortedBy { it.id }
        override fun observeAll(): Flow<List<ExerciseEntity>> = rows.map { live() }
        override suspend fun getAllOnce(): List<ExerciseEntity> = live()
        override suspend fun getById(id: Long): ExerciseEntity? = rows.value.firstOrNull { it.id == id }
        override suspend fun count(): Int = rows.value.size
        override fun observeCustom(): Flow<List<ExerciseEntity>> = rows.map { live().filter { it.isCustom }.sortedByDescending { it.id } }
        override suspend fun insertAll(exercises: List<ExerciseEntity>) { exercises.forEach { insert(it) } }
        override suspend fun insert(exercise: ExerciseEntity): Long {
            val id = (rows.value.maxOfOrNull { it.id } ?: 0) + 1
            rows.value = rows.value + exercise.copy(id = id)
            return id
        }
        override suspend fun update(exercise: ExerciseEntity) {
            rows.value = rows.value.map { if (it.id == exercise.id) exercise else it }
        }
        override suspend fun updateAll(exercises: List<ExerciseEntity>) { exercises.forEach { update(it) } }
        override suspend fun softDeleteCustom(id: Long, nowMillis: Long) {
            rows.value = rows.value.map { if (it.id == id && it.isCustom && it.deletedAt == null) it.copy(deletedAt = nowMillis, updatedAt = nowMillis) else it }
        }
    }

    private val dao = FakeExerciseDao(SeedData.exercises.take(5))
    private val repository = RoomExerciseRepository(dao, clock = { 1_000L })

    private val hackSquat = CustomExerciseInput(
        name = "  Đạp đùi máy Hammer  ",
        muscleGroup = MuscleGroup.LEGS,
        movementType = MovementType.COMPOUND,
        difficulty = ExerciseDifficulty.INTERMEDIATE,
        equipment = "Máy tập",
        notes = "Ngồi sát lưng\n\n Đạp bằng gót ",
        secondaryMuscleGroups = listOf(MuscleGroup.GLUTEUS, MuscleGroup.LEGS),
        setsMin = 3, setsMax = 4, repsMin = 10, repsMax = 12, restSeconds = 120,
    )

    @Test
    fun `create stores a trimmed custom exercise and it shows up in the custom list`() = runTest {
        val result = repository.createCustom(hackSquat)
        val id = (result as CustomExerciseResult.Saved).exerciseId
        val saved = dao.getById(id)!!
        assertTrue(saved.isCustom)
        assertEquals("Đạp đùi máy Hammer", saved.nameVi)
        assertEquals("Đùi · chính", saved.primaryMuscle)
        assertEquals(listOf("Mông"), saved.secondaryMuscles)
        assertEquals(emptyList<Int>(), saved.involvementPercents)
        assertEquals(listOf("Ngồi sát lưng", "Đạp bằng gót"), saved.instructions)
        assertEquals(MuscleGroup.LEGS.name, saved.muscleGroupCode)
        assertEquals(120, saved.suggestedRestSeconds)
        assertEquals(listOf(id), repository.observeCustom().first().map { it.id })
    }

    @Test
    fun `blank equipment defaults to bodyweight`() = runTest {
        val id = (repository.createCustom(hackSquat.copy(equipment = " ")) as CustomExerciseResult.Saved).exerciseId
        assertEquals(CustomExerciseRules.DEFAULT_EQUIPMENT, dao.getById(id)!!.equipment)
    }

    @Test
    fun `a name already used by a seed exercise is rejected, ignoring case and spaces but not accents`() = runTest {
        assertEquals("Đẩy ngực tạ đòn", SeedData.exercises.first().nameVi)
        val result = repository.createCustom(hackSquat.copy(name = "  ĐẨY NGỰC   tạ đòn "))
        assertEquals(setOf(CustomExerciseError.NAME_TAKEN), (result as CustomExerciseResult.Invalid).errors)
        // "tạ đơn" (dumbbell) is a different exercise from "tạ đòn" (barbell).
        assertTrue(repository.createCustom(hackSquat.copy(name = "Đẩy ngực tạ đơn biến thể")) is CustomExerciseResult.Saved)
    }

    @Test
    fun `invalid fields are all reported and nothing is inserted`() = runTest {
        val before = dao.count()
        val result = repository.createCustom(hackSquat.copy(name = "", setsMin = 5, setsMax = 2, repsMin = 0, restSeconds = -1))
        assertEquals(
            setOf(CustomExerciseError.NAME_BLANK, CustomExerciseError.SETS_INVALID, CustomExerciseError.REPS_INVALID, CustomExerciseError.REST_INVALID),
            (result as CustomExerciseResult.Invalid).errors,
        )
        assertEquals(CustomExerciseError.NAME_TOO_LONG in CustomExerciseRules.validate(hackSquat.copy(name = "x".repeat(61)), emptyList()), true)
        assertEquals(before, dao.count())
    }

    @Test
    fun `edit keeps id and uuid, may keep its own name, and round-trips through the form`() = runTest {
        val id = (repository.createCustom(hackSquat) as CustomExerciseResult.Saved).exerciseId
        val uuid = dao.getById(id)!!.uuid
        val input = CustomExerciseRules.toInput(dao.getById(id)!!)
        assertEquals("Đạp đùi máy Hammer", input.name)
        assertEquals(listOf(MuscleGroup.GLUTEUS), input.secondaryMuscleGroups)

        val result = repository.updateCustom(id, input.copy(repsMax = 15))
        assertEquals(CustomExerciseResult.Saved(id), result)
        val edited = dao.getById(id)!!
        assertEquals(uuid, edited.uuid)
        assertEquals(15, edited.suggestedRepsMax)
        assertTrue(edited.isCustom)
    }

    @Test
    fun `seed exercises cannot be edited or deleted`() = runTest {
        assertEquals(CustomExerciseResult.NotFound, repository.updateCustom(1, hackSquat))
        assertFalse(repository.deleteCustom(1))
        assertEquals(null, dao.getById(1)!!.deletedAt)
    }

    @Test
    fun `delete is soft, hides the exercise, frees its name and keeps the row for history`() = runTest {
        val id = (repository.createCustom(hackSquat) as CustomExerciseResult.Saved).exerciseId
        assertTrue(repository.deleteCustom(id))
        assertEquals(1_000L, dao.getById(id)!!.deletedAt)
        assertTrue(repository.observeCustom().first().isEmpty())
        assertTrue(repository.getAll().none { it.id == id })
        assertFalse(repository.deleteCustom(id))
        assertEquals(CustomExerciseResult.NotFound, repository.updateCustom(id, hackSquat))
        assertTrue(repository.createCustom(hackSquat) is CustomExerciseResult.Saved)
    }
}
