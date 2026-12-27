package com.fitviet.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.fitviet.app.data.local.entity.ExerciseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises WHERE deletedAt IS NULL ORDER BY id")
    fun observeAll(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE deletedAt IS NULL ORDER BY id")
    suspend fun getAllOnce(): List<ExerciseEntity>

    /** Deliberately not filtered by `deletedAt`: logged sets and plans keep pointing at a custom
     * exercise the user later deleted, and their history must still show its name. */
    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun getById(id: Long): ExerciseEntity?

    @Query("SELECT COUNT(*) FROM exercises")
    suspend fun count(): Int

    /** P1-7 — the user's own exercises, newest first. */
    @Query("SELECT * FROM exercises WHERE isCustom = 1 AND deletedAt IS NULL ORDER BY id DESC")
    fun observeCustom(): Flow<List<ExerciseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(exercises: List<ExerciseEntity>)

    /** P1-7 — inserts a user-created exercise (pass `isCustom = true`). */
    @Insert
    suspend fun insert(exercise: ExerciseEntity): Long

    @Update
    suspend fun update(exercise: ExerciseEntity)

    /** R2 — catalog refresh of seed rows (see `DatabaseSeeder.refreshCatalogRows`). */
    @Update
    suspend fun updateAll(exercises: List<ExerciseEntity>)

    /** P1-7 — deletes a custom exercise (soft). Seed exercises cannot be deleted. */
    @Query("UPDATE exercises SET deletedAt = :nowMillis, updatedAt = :nowMillis WHERE id = :id AND isCustom = 1 AND deletedAt IS NULL")
    suspend fun softDeleteCustom(id: Long, nowMillis: Long)
}
