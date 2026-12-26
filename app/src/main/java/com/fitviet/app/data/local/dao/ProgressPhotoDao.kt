package com.fitviet.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.fitviet.app.data.local.entity.ProgressPhotoEntity
import kotlinx.coroutines.flow.Flow

/** P1-9 progress photos. The image files themselves are managed by the caller. */
@Dao
interface ProgressPhotoDao {
    @Query("SELECT * FROM progress_photos WHERE deletedAt IS NULL ORDER BY takenAt DESC, id DESC")
    fun observeAll(): Flow<List<ProgressPhotoEntity>>

    @Query("SELECT * FROM progress_photos WHERE id = :id AND deletedAt IS NULL")
    suspend fun getById(id: Long): ProgressPhotoEntity?

    @Insert
    suspend fun insert(photo: ProgressPhotoEntity): Long

    @Update
    suspend fun update(photo: ProgressPhotoEntity)

    @Query("UPDATE progress_photos SET deletedAt = :nowMillis, updatedAt = :nowMillis WHERE id = :id AND deletedAt IS NULL")
    suspend fun softDelete(id: Long, nowMillis: Long)

    /** Live rows, one-shot: for the orphan-file sweep. */
    @Query("SELECT * FROM progress_photos WHERE deletedAt IS NULL")
    suspend fun getAll(): List<ProgressPhotoEntity>

    /** "Reset app data" only (the files go too, see SettingsRepository.resetAppData). */
    @Query("DELETE FROM progress_photos")
    suspend fun deleteAll()
}
