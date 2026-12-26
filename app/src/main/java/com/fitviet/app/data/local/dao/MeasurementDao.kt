package com.fitviet.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.fitviet.app.data.local.entity.MeasurementEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MeasurementDao {
    @Query("SELECT * FROM measurements WHERE deletedAt IS NULL ORDER BY epochDay DESC, id DESC")
    fun observeAll(): Flow<List<MeasurementEntity>>

    @Query("SELECT * FROM measurements WHERE deletedAt IS NULL ORDER BY epochDay DESC, id DESC LIMIT 1")
    fun observeLatest(): Flow<MeasurementEntity?>

    @Query("SELECT * FROM measurements WHERE deletedAt IS NULL ORDER BY epochDay DESC, id DESC LIMIT 2")
    suspend fun getLatestTwo(): List<MeasurementEntity>

    @Insert
    suspend fun insert(measurement: MeasurementEntity): Long

    @Update
    suspend fun update(measurement: MeasurementEntity)

    /** P1-12 — the user-facing delete is a soft delete. */
    @Query("UPDATE measurements SET deletedAt = :nowMillis, updatedAt = :nowMillis WHERE id = :id AND deletedAt IS NULL")
    suspend fun softDeleteById(id: Long, nowMillis: Long)

    /** Feature #6 (Gate 37) — the destructive "reset app data" settings action. */
    @Query("DELETE FROM measurements")
    suspend fun deleteAll()
}
