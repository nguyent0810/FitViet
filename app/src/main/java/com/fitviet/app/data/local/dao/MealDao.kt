package com.fitviet.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.fitviet.app.data.local.entity.MealEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MealDao {
    @Query("SELECT * FROM meals WHERE epochDay = :epochDay AND deletedAt IS NULL ORDER BY id")
    fun observeForDay(epochDay: Long): Flow<List<MealEntity>>

    /** One-shot form of [observeForDay], e.g. for "repeat yesterday's meal". */
    @Query("SELECT * FROM meals WHERE epochDay = :epochDay AND deletedAt IS NULL ORDER BY id")
    suspend fun getForDay(epochDay: Long): List<MealEntity>

    /** Every entry between two epoch days (inclusive), for weekly nutrition summaries. */
    @Query("SELECT * FROM meals WHERE epochDay BETWEEN :fromEpochDay AND :toEpochDay AND deletedAt IS NULL ORDER BY epochDay, id")
    fun observeForRange(fromEpochDay: Long, toEpochDay: Long): Flow<List<MealEntity>>

    @Insert
    suspend fun insert(meal: MealEntity): Long

    @Insert
    suspend fun insertAll(meals: List<MealEntity>)

    @Update
    suspend fun update(meal: MealEntity)

    /** P1-12 — the user-facing delete is a soft delete. */
    @Query("UPDATE meals SET deletedAt = :nowMillis, updatedAt = :nowMillis WHERE id = :id AND deletedAt IS NULL")
    suspend fun softDelete(id: Long, nowMillis: Long)

    /** Undo of [softDelete]. */
    @Query("UPDATE meals SET deletedAt = NULL, updatedAt = :nowMillis WHERE id = :id")
    suspend fun restore(id: Long, nowMillis: Long)

    /** Feature #6 (Gate 37) — the destructive "reset app data" settings action. */
    @Query("DELETE FROM meals")
    suspend fun deleteAll()
}
