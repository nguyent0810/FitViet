package com.fitviet.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fitviet.app.data.local.SyncIds

/**
 * P1-9 progress photo. The image lives in app-internal storage (never the gallery, never cloud
 * backup); [filePath] is relative to `Context.filesDir`, so a restored or migrated install can
 * resolve it without absolute paths.
 */
@Entity(
    tableName = "progress_photos",
    indices = [Index("takenAt"), Index(value = ["uuid"], unique = true)],
)
data class ProgressPhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Epoch millis the photo was taken. */
    val takenAt: Long,
    val filePath: String,
    /** A [ProgressPhotoPose] name, or null when not chosen. */
    val pose: String? = null,
    val note: String? = null,
    val uuid: String = SyncIds.newUuid(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null,
)

enum class ProgressPhotoPose { FRONT, SIDE, BACK }
