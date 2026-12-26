package com.fitviet.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fitviet.app.data.local.SyncIds
import com.fitviet.app.domain.WorkoutSessionSource

/** A logged (or in-progress) workout session — the 1e flow produces one of these on completion. */
@Entity(
    tableName = "workout_sessions",
    foreignKeys = [
        ForeignKey(
            entity = ProgramEntity::class,
            parentColumns = ["id"],
            childColumns = ["programId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = MonthlyPlanDayEntity::class,
            parentColumns = ["id"],
            childColumns = ["monthlyPlanDayId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("programId"), Index("monthlyPlanDayId"), Index("startedAt"), Index("completedAt"), Index(value = ["uuid"], unique = true)],
)
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Null for ad-hoc workouts not tied to a program day. */
    val programId: Long? = null,
    /** Null unless this session was started from a "Hit & Run" monthly plan day. The
     * authoritative "is this day locked against regenerate" signal — see
     * [com.fitviet.app.data.repository.MonthlyPlanRepository]'s regenerate lock rule. */
    val monthlyPlanDayId: Long? = null,
    val dayLabel: String,
    val startedAt: Long,
    val completedAt: Long? = null,
    val totalVolumeKg: Double = 0.0,
    val durationSeconds: Int = 0,
    /** Schema v27 — true when the session was closed automatically rather than finished by the
     * user: it had logged sets but was left open for more than
     * [com.fitviet.app.data.repository.WorkoutRepository.STALE_SESSION_MILLIS]. Such a session gets a
     * [completedAt] (so its real sets count in history) but no PR hook ran for it. */
    val endedEarly: Boolean = false,
    /** How the session came to be: a [WorkoutSessionSource] name (plan day, free workout, backdated log). */
    val source: String = WorkoutSessionSource.PLAN.name,
    val notes: String? = null,
    /** P1-12 sync identity: stable across devices, unlike [id]. */
    val uuid: String = SyncIds.newUuid(),
    /** Last local write (epoch millis). A trigger bumps it on every UPDATE, see [com.fitviet.app.data.local.SyncSchema]. */
    val updatedAt: Long = System.currentTimeMillis(),
    /** Soft-delete time. A row with a value is hidden from every read query. */
    val deletedAt: Long? = null,
)
