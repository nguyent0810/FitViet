package com.fitviet.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fitviet.app.data.local.SyncIds

/** A user-authored Custom Split, referenced by [MonthlyPlanEntity.customSplitTemplateId] when
 * [MonthlyPlanEntity.splitTemplate] == CUSTOM. The 5 built-in templates (PPL/Upper-Lower/Full
 * Body/Bro Split/PHUL) are hardcoded in [com.fitviet.app.domain.MonthlyPlanGenerator], not rows
 * here. No authoring UI ships in this pass; this table exists so the data model doesn't need a
 * breaking change when one does. */
@Entity(
    tableName = "split_templates",
    indices = [Index(value = ["uuid"], unique = true)],
)
data class SplitTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userDefinedLabel: String,
    val daysPerWeek: Int,
    /** JSON-encoded `List<{dayIndex, muscleGroupCodes, label}>` — same pure-versioned-JSON idiom
     * as [com.fitviet.app.domain.ProgramTransfer]. */
    val dayDefinitionsJson: String,
    /** [com.fitviet.app.domain.MuscleGroup.name] values, highest priority first. */
    val priorityMuscleGroupCodes: List<String> = emptyList(),
    /** P1-12 sync identity: stable across devices, unlike [id]. */
    val uuid: String = SyncIds.newUuid(),
    /** Last local write (epoch millis). A trigger bumps it on every UPDATE, see [com.fitviet.app.data.local.SyncSchema]. */
    val updatedAt: Long = System.currentTimeMillis(),
    /** Soft-delete time. A row with a value is hidden from every read query. */
    val deletedAt: Long? = null,
)
