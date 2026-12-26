package com.fitviet.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fitviet.app.data.local.SyncIds

/** P1-3 "Lưu thành mẫu": a user-saved workout that can be started again as a free session. */
@Entity(
    tableName = "workout_templates",
    indices = [Index(value = ["uuid"], unique = true)],
)
data class WorkoutTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    /** Last time a session was started from this template, for "recent first" ordering. */
    val lastUsedAt: Long? = null,
    val uuid: String = SyncIds.newUuid(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null,
)

/** One exercise of a [WorkoutTemplateEntity], in order. Rows sharing a non-null [supersetGroup]
 * and adjacent by [orderIndex] form a superset, the same rule as `program_exercises`. */
@Entity(
    tableName = "workout_template_exercises",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutTemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["templateId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("templateId"), Index("exerciseId"), Index(value = ["uuid"], unique = true)],
)
data class WorkoutTemplateExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val templateId: Long,
    val exerciseId: Long,
    val orderIndex: Int,
    val targetSets: Int,
    val targetRepsMin: Int,
    val targetRepsMax: Int,
    val targetWeightKg: Double? = null,
    val restSeconds: Int? = null,
    val supersetGroup: String? = null,
    val uuid: String = SyncIds.newUuid(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null,
)
