package com.fitviet.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.fitviet.app.data.local.entity.WorkoutTemplateEntity
import com.fitviet.app.data.local.entity.WorkoutTemplateExerciseEntity
import kotlinx.coroutines.flow.Flow

/** P1-3 "Lưu thành mẫu" — saved workouts. */
@Dao
interface WorkoutTemplateDao {
    /** Most recently used first, then newest. */
    @Query("SELECT * FROM workout_templates WHERE deletedAt IS NULL ORDER BY COALESCE(lastUsedAt, createdAt) DESC, id DESC")
    fun observeAll(): Flow<List<WorkoutTemplateEntity>>

    @Query("SELECT * FROM workout_templates WHERE id = :id AND deletedAt IS NULL")
    suspend fun getById(id: Long): WorkoutTemplateEntity?

    @Query("SELECT * FROM workout_template_exercises WHERE templateId = :templateId AND deletedAt IS NULL ORDER BY orderIndex")
    suspend fun getExercises(templateId: Long): List<WorkoutTemplateExerciseEntity>

    @Query("SELECT * FROM workout_template_exercises WHERE templateId = :templateId AND deletedAt IS NULL ORDER BY orderIndex")
    fun observeExercises(templateId: Long): Flow<List<WorkoutTemplateExerciseEntity>>

    @Insert
    suspend fun insert(template: WorkoutTemplateEntity): Long

    @Insert
    suspend fun insertExercises(exercises: List<WorkoutTemplateExerciseEntity>)

    /** Saves a template with its exercises in one transaction; `templateId` of [exercises] is
     * filled in. Returns the new template id. */
    @Transaction
    suspend fun insertWithExercises(template: WorkoutTemplateEntity, exercises: List<WorkoutTemplateExerciseEntity>): Long {
        val id = insert(template)
        insertExercises(exercises.map { it.copy(templateId = id) })
        return id
    }

    @Update
    suspend fun update(template: WorkoutTemplateEntity)

    @Query("UPDATE workout_templates SET lastUsedAt = :nowMillis WHERE id = :id")
    suspend fun markUsed(id: Long, nowMillis: Long)

    /** Soft-deletes a template and its exercises. */
    @Transaction
    suspend fun softDelete(id: Long, nowMillis: Long) {
        softDeleteTemplateRow(id, nowMillis)
        softDeleteTemplateExercises(id, nowMillis)
    }

    @Query("UPDATE workout_templates SET deletedAt = :nowMillis, updatedAt = :nowMillis WHERE id = :id AND deletedAt IS NULL")
    suspend fun softDeleteTemplateRow(id: Long, nowMillis: Long)

    @Query("UPDATE workout_template_exercises SET deletedAt = :nowMillis, updatedAt = :nowMillis WHERE templateId = :templateId AND deletedAt IS NULL")
    suspend fun softDeleteTemplateExercises(templateId: Long, nowMillis: Long)
}
