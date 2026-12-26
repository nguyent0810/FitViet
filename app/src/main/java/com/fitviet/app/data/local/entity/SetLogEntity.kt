package com.fitviet.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fitviet.app.data.local.SyncIds

/** One logged set within a session. Volume for a set = weightKg × reps (summed for session totals). */
@Entity(
    tableName = "set_logs",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("sessionId"), Index("exerciseId"), Index(value = ["uuid"], unique = true)],
)
data class SetLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseId: Long,
    /** 0-based position of this exercise within the session (order it was performed in). */
    val exerciseOrder: Int,
    /** 0-based set number within the exercise. */
    val setIndex: Int,
    val weightKg: Double,
    val reps: Int,
    val isDone: Boolean = false,
    /** P1-4: a warm-up set. Logged and shown, but never counted in volume, PRs or stats. */
    val isWarmup: Boolean = false,
    /** W2-G (v29): [com.fitviet.app.domain.SetType] name — WARMUP, NORMAL, DROP or FAILURE. Kept in
     * step with [isWarmup]; read it through `SetType.fromStored(setType, isWarmup)`. */
    val setType: String = "NORMAL",
    /** W2-G (v29): optional RPE, 6.0–10.0. */
    val rpe: Double? = null,
    /** W2-G (v29): optional note for this set. */
    val note: String? = null,
    /** P1-12 sync identity: stable across devices, unlike [id]. */
    val uuid: String = SyncIds.newUuid(),
    /** Last local write (epoch millis). A trigger bumps it on every UPDATE, see [com.fitviet.app.data.local.SyncSchema]. */
    val updatedAt: Long = System.currentTimeMillis(),
    /** Soft-delete time. A row with a value is hidden from every read query. */
    val deletedAt: Long? = null,
)
