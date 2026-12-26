package com.fitviet.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.fitviet.app.data.local.entity.ReminderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders WHERE deletedAt IS NULL ORDER BY hour, minute, id")
    fun observeAll(): Flow<List<ReminderEntity>>

    /** One-shot snapshot of every reminder — for the alarm scheduler's "re-arm everything" pass
     * (app start, boot, clock change), which has no use for a live [Flow]. */
    @Query("SELECT * FROM reminders WHERE deletedAt IS NULL ORDER BY hour, minute, id")
    suspend fun getAllOnce(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE id = :id AND deletedAt IS NULL")
    suspend fun getById(id: Long): ReminderEntity?

    @Insert
    suspend fun insert(reminder: ReminderEntity): Long

    @Update
    suspend fun update(reminder: ReminderEntity)

    /** P1-12 — the user-facing delete is a soft delete. */
    @Query("UPDATE reminders SET deletedAt = :nowMillis, updatedAt = :nowMillis WHERE id = :id AND deletedAt IS NULL")
    suspend fun softDelete(id: Long, nowMillis: Long)
}
