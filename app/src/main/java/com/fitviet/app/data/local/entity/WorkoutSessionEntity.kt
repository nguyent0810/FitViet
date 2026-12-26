package com.fitviet.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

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
    indices = [Index("programId"), Index("monthlyPlanDayId")],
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
)
