package com.fitviet.app.data.repository

import com.fitviet.app.data.local.dao.ExerciseDao
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.domain.CustomExerciseError
import com.fitviet.app.domain.CustomExerciseInput
import com.fitviet.app.domain.CustomExerciseRules
import kotlinx.coroutines.flow.Flow

/** Result of creating or editing a custom exercise (P1-7). */
sealed interface CustomExerciseResult {
    data class Saved(val exerciseId: Long) : CustomExerciseResult
    data class Invalid(val errors: Set<CustomExerciseError>) : CustomExerciseResult
    /** The id is not a live custom exercise (a seed exercise, deleted, or unknown). */
    data object NotFound : CustomExerciseResult
}

interface ExerciseRepository {
    suspend fun getAll(): List<ExerciseEntity>
    suspend fun getById(id: Long): ExerciseEntity?
}

/** P1-7 — the user's own exercises. Separate from [ExerciseRepository] so read-only callers (and
 * their test fakes) don't depend on the write API. */
interface CustomExerciseRepository {
    /** Newest first. */
    fun observeCustom(): Flow<List<ExerciseEntity>>

    /** Validates [input] (see [CustomExerciseRules.validate]) and inserts it as a custom exercise. */
    suspend fun createCustom(input: CustomExerciseInput): CustomExerciseResult

    /** Same validation as [createCustom]; only custom exercises can be edited. Plans and logged
     * sets keep pointing at the same row, so they show the new name. */
    suspend fun updateCustom(id: Long, input: CustomExerciseInput): CustomExerciseResult

    /** Soft delete; false if [id] is not a live custom exercise. History keeps showing its name
     * ([ExerciseDao.getById] does not filter deleted rows). */
    suspend fun deleteCustom(id: Long): Boolean
}

class RoomExerciseRepository(
    private val exerciseDao: ExerciseDao,
    private val clock: () -> Long = System::currentTimeMillis,
) : ExerciseRepository, CustomExerciseRepository {
    override suspend fun getAll(): List<ExerciseEntity> = exerciseDao.getAllOnce()
    override suspend fun getById(id: Long): ExerciseEntity? = exerciseDao.getById(id)

    override fun observeCustom(): Flow<List<ExerciseEntity>> = exerciseDao.observeCustom()

    override suspend fun createCustom(input: CustomExerciseInput): CustomExerciseResult {
        val errors = CustomExerciseRules.validate(input, exerciseDao.getAllOnce())
        if (errors.isNotEmpty()) return CustomExerciseResult.Invalid(errors)
        return CustomExerciseResult.Saved(exerciseDao.insert(CustomExerciseRules.toEntity(input)))
    }

    override suspend fun updateCustom(id: Long, input: CustomExerciseInput): CustomExerciseResult {
        val current = exerciseDao.getById(id)?.takeIf { it.isCustom && it.deletedAt == null } ?: return CustomExerciseResult.NotFound
        val errors = CustomExerciseRules.validate(input, exerciseDao.getAllOnce(), editingId = id)
        if (errors.isNotEmpty()) return CustomExerciseResult.Invalid(errors)
        exerciseDao.update(CustomExerciseRules.toEntity(input, base = current))
        return CustomExerciseResult.Saved(id)
    }

    override suspend fun deleteCustom(id: Long): Boolean {
        val current = exerciseDao.getById(id)?.takeIf { it.isCustom && it.deletedAt == null } ?: return false
        exerciseDao.softDeleteCustom(current.id, clock())
        return true
    }
}
