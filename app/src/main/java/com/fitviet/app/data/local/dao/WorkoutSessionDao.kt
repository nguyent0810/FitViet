package com.fitviet.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.fitviet.app.data.local.FitVietDatabase
import com.fitviet.app.data.local.entity.WorkoutSessionEntity
import kotlinx.coroutines.flow.Flow

/** SQL shared with `FitVietMigrationTest`, which runs it against a real SQLite database. */
object WorkoutSessionSql {
    /** See [WorkoutSessionDao.closeStaleSessions]. */
    const val CLOSE_STALE_SESSIONS =
        "UPDATE workout_sessions SET endedEarly = 1, completedAt = startedAt, " +
            "totalVolumeKg = (SELECT COALESCE(SUM(l.weightKg * l.reps), 0) FROM set_logs l " +
            "WHERE l.sessionId = workout_sessions.id AND l.isDone = 1 AND l.isWarmup = 0 AND l.deletedAt IS NULL) " +
            "WHERE completedAt IS NULL AND deletedAt IS NULL AND startedAt < :cutoffMillis " +
            "AND EXISTS (SELECT 1 FROM set_logs l WHERE l.sessionId = workout_sessions.id AND l.deletedAt IS NULL)"

    /** Soft-deletes one session (P1-12); its sets are soft-deleted by [SOFT_DELETE_SESSION_SETS]. */
    const val SOFT_DELETE_SESSION =
        "UPDATE workout_sessions SET deletedAt = :nowMillis, updatedAt = :nowMillis WHERE id = :sessionId AND deletedAt IS NULL"

    const val SOFT_DELETE_SESSION_SETS =
        "UPDATE set_logs SET deletedAt = :nowMillis, updatedAt = :nowMillis WHERE sessionId = :sessionId AND deletedAt IS NULL"
}

/** One row of [WorkoutSessionDao.observeResumableSession]. */
data class ResumableSessionRow(
    val sessionId: Long,
    val monthlyPlanDayId: Long,
    val dayLabel: String,
    val startedAt: Long,
    val setCount: Int,
)

@Dao
interface WorkoutSessionDao {
    @Query("SELECT * FROM workout_sessions WHERE deletedAt IS NULL ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions WHERE completedAt IS NOT NULL AND deletedAt IS NULL ORDER BY startedAt DESC")
    fun observeCompleted(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions WHERE id = :id AND deletedAt IS NULL")
    suspend fun getById(id: Long): WorkoutSessionEntity?

    /** "Hit & Run" (Gate 63+) regenerate-lock check: a
     * [com.fitviet.app.data.local.entity.MonthlyPlanDayEntity] is regenerable iff this returns 0
     * for its id — completed sessions lock the day, and so do abandoned ones that logged at least
     * one set, since those sets would be silently reinterpreted otherwise. A session left before any
     * set was logged holds nothing to protect and does not lock: onboarding starts a session right
     * away, so counting it froze day one for every new user who backed out. */
    @Query(
        """
        SELECT COUNT(*) FROM workout_sessions s WHERE s.monthlyPlanDayId = :monthlyPlanDayId AND s.deletedAt IS NULL
        AND (s.completedAt IS NOT NULL OR EXISTS (SELECT 1 FROM set_logs l WHERE l.sessionId = s.id AND l.deletedAt IS NULL))
        """,
    )
    suspend fun countForMonthlyPlanDay(monthlyPlanDayId: Long): Int

    /** Reactive counterpart of [countForMonthlyPlanDay] — backs the day-detail screen's lock
     * banner, which needs to react live if a session starts against this day from another screen. */
    @Query(
        """
        SELECT COUNT(*) FROM workout_sessions s WHERE s.monthlyPlanDayId = :monthlyPlanDayId AND s.deletedAt IS NULL
        AND (s.completedAt IS NOT NULL OR EXISTS (SELECT 1 FROM set_logs l WHERE l.sessionId = s.id AND l.deletedAt IS NULL))
        """,
    )
    fun observeCountForMonthlyPlanDay(monthlyPlanDayId: Long): Flow<Int>

    /** Phase 2 checkpoint fix — deliberately narrower than [observeCountForMonthlyPlanDay]:
     * "does this day have a genuinely finished session" (Dashboard's Today card / the
     * duplicate-start guard) is a different question from "does this day have ANY linked row, so a
     * regenerate would reinterpret its logged sets" ([countForMonthlyPlanDay]'s own doc). Reusing
     * the broader lock predicate for the narrower question turned "started a session then hit
     * Thoát without finishing" into a same-day lockout — the Today card claimed the day was done
     * (contradicting the "Tuần này" card, which correctly still shows today as untrained) and the
     * bare `workout` route's "Làm lại" refused to start a new attempt. */
    @Query("SELECT COUNT(*) FROM workout_sessions WHERE monthlyPlanDayId = :monthlyPlanDayId AND completedAt IS NOT NULL AND deletedAt IS NULL")
    fun observeCompletedCountForMonthlyPlanDay(monthlyPlanDayId: Long): Flow<Int>

    /** "Hit & Run" (Gate 63+) Regenerate UI — the bulk form of [countForMonthlyPlanDay] for
     * rendering a whole plan's day list with lock badges without one query per day. */
    @Query(
        """
        SELECT DISTINCT s.monthlyPlanDayId FROM workout_sessions s
        INNER JOIN monthly_plan_days d ON d.id = s.monthlyPlanDayId
        INNER JOIN monthly_plan_weeks w ON w.id = d.monthlyPlanWeekId
        WHERE w.monthlyPlanId = :monthlyPlanId AND s.deletedAt IS NULL
        AND (s.completedAt IS NOT NULL OR EXISTS (SELECT 1 FROM set_logs l WHERE l.sessionId = s.id AND l.deletedAt IS NULL))
        """,
    )
    fun observeLockedMonthlyPlanDayIds(monthlyPlanId: Long): Flow<List<Long>>

    /** Redesign Phase 3a — the Kế hoạch tab's "X/Y buổi hoàn thành" progress card. Bulk form of
     * [observeCompletedCountForMonthlyPlanDay] for a whole plan, same "completed, not just locked"
     * distinction that method's own doc explains — [observeLockedMonthlyPlanDayIds] answers a
     * different question (any linked row) and would overcount an abandoned session as progress. */
    @Query(
        """
        SELECT DISTINCT s.monthlyPlanDayId FROM workout_sessions s
        INNER JOIN monthly_plan_days d ON d.id = s.monthlyPlanDayId
        INNER JOIN monthly_plan_weeks w ON w.id = d.monthlyPlanWeekId
        WHERE w.monthlyPlanId = :monthlyPlanId AND s.completedAt IS NOT NULL AND s.deletedAt IS NULL
        """,
    )
    fun observeCompletedMonthlyPlanDayIds(monthlyPlanId: Long): Flow<List<Long>>

    /** P0-1 — the most recent unfinished session for this plan day that has at least one logged
     * set: the one reopening that day's workout resumes. Empty open sessions are ignored (they hold
     * nothing to resume and v27 no longer creates them). */
    @Query(
        """
        SELECT * FROM workout_sessions s
        WHERE s.monthlyPlanDayId = :monthlyPlanDayId AND s.completedAt IS NULL AND s.deletedAt IS NULL
        AND EXISTS (SELECT 1 FROM set_logs l WHERE l.sessionId = s.id AND l.deletedAt IS NULL)
        ORDER BY s.startedAt DESC LIMIT 1
        """,
    )
    suspend fun findOpenSessionForMonthlyPlanDay(monthlyPlanDayId: Long): WorkoutSessionEntity?

    /** P0-1 — Dashboard's "Tiếp tục buổi tập" card: the most recent unfinished plan-day session with
     * logged sets started at or after [sinceMillis], with its set count. */
    @Query(
        """
        SELECT s.id AS sessionId, s.monthlyPlanDayId AS monthlyPlanDayId, s.dayLabel AS dayLabel,
               s.startedAt AS startedAt,
               (SELECT COUNT(*) FROM set_logs l WHERE l.sessionId = s.id AND l.deletedAt IS NULL) AS setCount
        FROM workout_sessions s
        WHERE s.completedAt IS NULL AND s.monthlyPlanDayId IS NOT NULL AND s.startedAt >= :sinceMillis AND s.deletedAt IS NULL
        AND EXISTS (SELECT 1 FROM set_logs l WHERE l.sessionId = s.id AND l.deletedAt IS NULL)
        ORDER BY s.startedAt DESC LIMIT 1
        """,
    )
    fun observeResumableSession(sinceMillis: Long): Flow<ResumableSessionRow?>

    /** P0-2 — closes every unfinished session with logged sets that started before [cutoffMillis]:
     * it is marked [WorkoutSessionEntity.endedEarly], stamped completed at its start time (so its
     * real sets land on the day they were lifted) and given the volume of those sets. */
    @Query(WorkoutSessionSql.CLOSE_STALE_SESSIONS)
    suspend fun closeStaleSessions(cutoffMillis: Long): Int

    /** P0-2 — closes one unfinished session the same way [closeStaleSessions] does, used when the
     * user deliberately restarts a day mid-session. No-op for a finished session. */
    @Query(
        """
        UPDATE workout_sessions SET endedEarly = 1, completedAt = startedAt,
            totalVolumeKg = (SELECT COALESCE(SUM(l.weightKg * l.reps), 0) FROM set_logs l
                WHERE l.sessionId = workout_sessions.id AND l.isDone = 1 AND l.isWarmup = 0 AND l.deletedAt IS NULL)
        WHERE id = :sessionId AND completedAt IS NULL
        """,
    )
    suspend fun endSessionEarly(sessionId: Long)

    /** P0-2 — see [com.fitviet.app.data.local.FitVietDatabase.DELETE_EMPTY_OPEN_SESSIONS_SQL]. */
    @Query(FitVietDatabase.DELETE_EMPTY_OPEN_SESSIONS_SQL)
    suspend fun deleteEmptyOpenSessions(): Int

    @Insert
    suspend fun insert(session: WorkoutSessionEntity): Long

    @Update
    suspend fun update(session: WorkoutSessionEntity)

    /** P1-12 — soft-deletes a session and its sets ("delete workout"); stats and history drop it. */
    @Transaction
    suspend fun softDelete(sessionId: Long, nowMillis: Long) {
        softDeleteSessionRow(sessionId, nowMillis)
        softDeleteSessionSets(sessionId, nowMillis)
    }

    @Query(WorkoutSessionSql.SOFT_DELETE_SESSION)
    suspend fun softDeleteSessionRow(sessionId: Long, nowMillis: Long)

    @Query(WorkoutSessionSql.SOFT_DELETE_SESSION_SETS)
    suspend fun softDeleteSessionSets(sessionId: Long, nowMillis: Long)

    /** Feature #6 (Gate 37) — the destructive "reset app data" settings action. Cascades to
     * `set_logs` via [com.fitviet.app.data.local.entity.SetLogEntity]'s `ForeignKey.CASCADE`. */
    @Query("DELETE FROM workout_sessions")
    suspend fun deleteAll()
}
