package com.fitviet.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.fitviet.app.data.local.entity.SetLogEntity
import com.fitviet.app.domain.LiftedSet
import com.fitviet.app.domain.LoadCalculator
import kotlinx.coroutines.flow.Flow

data class PersonalBestRow(val exerciseId: Long, val nameVi: String, val maxWeightKg: Double)

data class SetHistoryRow(val completedAt: Long, val weightKg: Double, val reps: Int)

/** One exercise's most recent completed-session date — feeds "Hit & Run" (Gate 63+) exercise
 * selection's variety tie-break (ascending recency = deprioritized, not excluded). Distinct from
 * [SetBreakdownRow], which exposes muscle-group/movement-type but not [exerciseId] itself. */
data class RecentExerciseUsageRow(val exerciseId: Long, val completedAt: Long)

/** One completed set joined to its exercise's stable classification codes — feeds
 * [com.fitviet.app.domain.WorkoutCompositionCalculator] (features #8/#9). [exerciseId] is also
 * used by redesign Gate 2c's weekly-PR count (`domain.PersonalRecordCalculator`) — a per-exercise
 * grouping key `muscleGroupCode`/`movementType` alone can't provide, since two exercises can share
 * a muscle group but have entirely different weight scales. */
data class SetBreakdownRow(
    val exerciseId: Long,
    val muscleGroupCode: String,
    val movementType: String,
    val weightKg: Double,
    val reps: Int,
    val completedAt: Long,
)

/** SQL fragments shared by [SetLogDao] queries and `FitVietMigrationTest`. */
object SetLogSql {
    /** A set that counts toward volume, PRs and stats: not a warm-up and not deleted. Expects the
     * `set_logs` alias `s`. */
    const val COUNTED_SET = "s.isWarmup = 0 AND s.deletedAt IS NULL"

    /** W2-G — a set that can be a personal record or an e1RM base: a [COUNTED_SET] that is not a
     * drop set (a drop continues its top set, which is the one that counts). Expects alias `s`. */
    const val RECORD_SET = "$COUNTED_SET AND s.setType != 'DROP'"

    /** [SetLogDao.observePersonalBests]' query, also run by the JVM test. */
    const val PERSONAL_BESTS = """
        SELECT e.id AS exerciseId, e.nameVi AS nameVi, MAX(s.weightKg) AS maxWeightKg
        FROM set_logs s
        INNER JOIN exercises e ON e.id = s.exerciseId
        INNER JOIN workout_sessions w ON w.id = s.sessionId
        WHERE s.isDone = 1 AND w.completedAt IS NOT NULL AND $RECORD_SET AND w.deletedAt IS NULL
        GROUP BY s.exerciseId
        ORDER BY maxWeightKg DESC
        LIMIT :limit
    """

    /** [SetLogDao.observeCompletedSetBreakdown]' query, also run by the JVM test. */
    const val COMPLETED_SET_BREAKDOWN = """
        SELECT s.exerciseId AS exerciseId, e.muscleGroupCode AS muscleGroupCode, e.movementType AS movementType,
               s.weightKg AS weightKg, s.reps AS reps, w.completedAt AS completedAt
        FROM set_logs s
        INNER JOIN exercises e ON e.id = s.exerciseId
        INNER JOIN workout_sessions w ON w.id = s.sessionId
        WHERE s.isDone = 1 AND w.completedAt IS NOT NULL AND w.completedAt >= :sinceMillis
            AND $COUNTED_SET AND w.deletedAt IS NULL
        """

    /** [SetLogDao.getStrongestSet]' query, also run by the JVM test. */
    const val STRONGEST_SET = """
        SELECT s.weightKg AS weightKg, s.reps AS reps FROM set_logs s
        INNER JOIN workout_sessions w ON w.id = s.sessionId
        WHERE s.exerciseId = :exerciseId AND s.isDone = 1 AND s.reps > 0 AND w.completedAt IS NOT NULL
            AND $RECORD_SET AND w.deletedAt IS NULL
        ORDER BY s.weightKg * (1 + MIN(s.reps, ${LoadCalculator.MAX_ESTIMATE_REPS}) / ${LoadCalculator.EPLEY_DIVISOR}) DESC, s.reps DESC
        LIMIT 1
        """
}

@Dao
interface SetLogDao {
    @Query("SELECT * FROM set_logs WHERE sessionId = :sessionId AND deletedAt IS NULL ORDER BY exerciseOrder, setIndex")
    fun observeForSession(sessionId: Long): Flow<List<SetLogEntity>>

    /** The completed set showing the most strength, by [LoadCalculator]'s estimate: 50 kg x 6 beats
     * both 52.5 kg x 1 and 40 kg x 12. */
    @Query(SetLogSql.STRONGEST_SET)
    suspend fun getStrongestSet(exerciseId: Long): LiftedSet?

    /** Redesign Gate 6d — the heaviest set, excluding one session's own sets, so a
     * just-finished session's max weight can be compared against the best set *before* it, rather
     * than a query that (now the session's own `completedAt` is already set) would just echo the
     * session's own new max back at itself when it's the highest. */
    @Query(
        """
        SELECT s.* FROM set_logs s
        INNER JOIN workout_sessions w ON w.id = s.sessionId
        WHERE s.exerciseId = :exerciseId AND s.isDone = 1 AND w.completedAt IS NOT NULL AND s.sessionId != :excludeSessionId
            AND ${SetLogSql.RECORD_SET} AND w.deletedAt IS NULL
        ORDER BY s.weightKg DESC LIMIT 1
        """,
    )
    suspend fun getPersonalBestExcludingSession(exerciseId: Long, excludeSessionId: Long): SetLogEntity?

    /** Redesign Gate 6d — one-shot equivalent of [observeForSession] for `WorkoutRepository`'s
     * post-completion PR check, which reads once rather than observing. Warm-up and drop sets are
     * left out: they never count as a PR. */
    @Query("SELECT * FROM set_logs WHERE sessionId = :sessionId AND isDone = 1 AND isWarmup = 0 AND setType != 'DROP' AND deletedAt IS NULL")
    suspend fun getSetsForSessionOnce(sessionId: Long): List<SetLogEntity>

    /** P0-1 — every set of one session in logging order, for rebuilding a resumed session. */
    @Query("SELECT * FROM set_logs WHERE sessionId = :sessionId AND deletedAt IS NULL ORDER BY exerciseOrder, setIndex, id")
    suspend fun getAllForSession(sessionId: Long): List<SetLogEntity>

    /** Exercises actually performed on a session linked to this monthly-plan day. */
    @Query(
        """
        SELECT DISTINCT s.exerciseId
        FROM set_logs s
        INNER JOIN workout_sessions w ON w.id = s.sessionId
        WHERE w.monthlyPlanDayId = :monthlyPlanDayId AND s.isDone = 1 AND s.deletedAt IS NULL AND w.deletedAt IS NULL
        """,
    )
    suspend fun getCompletedExerciseIdsForMonthlyPlanDay(monthlyPlanDayId: Long): List<Long>

    @Query(SetLogSql.PERSONAL_BESTS)
    fun observePersonalBests(limit: Int): Flow<List<PersonalBestRow>>

    /** Completed, counted sets of sessions finished at or after [sinceMillis]. Bounded so a
     * long-lived install doesn't reload every set ever logged on each emission: callers pass the
     * earliest day they actually display. */
    @Query(SetLogSql.COMPLETED_SET_BREAKDOWN)
    fun observeCompletedSetBreakdown(sinceMillis: Long): Flow<List<SetBreakdownRow>>

    /** Feature #10 (Gate 46) — every completed set for one exercise, across all sessions. Unlike
     * [observePersonalBests] (global, cross-exercise, row-count-limited, `MAX(weightKg)` only —
     * no per-set/per-date detail), this is scoped to a single [exerciseId] and returns every
     * logged set so [com.fitviet.app.domain.ExerciseHistoryCalculator] can reduce it client-side.
     * Backs Exercise Detail's "Tiến bộ" tab. */
    @Query(
        """
        SELECT w.completedAt AS completedAt, s.weightKg AS weightKg, s.reps AS reps
        FROM set_logs s
        INNER JOIN workout_sessions w ON w.id = s.sessionId
        WHERE s.exerciseId = :exerciseId AND s.isDone = 1 AND w.completedAt IS NOT NULL
            AND ${SetLogSql.RECORD_SET} AND w.deletedAt IS NULL
        ORDER BY w.completedAt DESC
        """,
    )
    fun observeHistoryForExercise(exerciseId: Long): Flow<List<SetHistoryRow>>

    /** "Hit & Run" (Gate 63+) — most recent completed-session date per exercise, most recent
     * first. [sinceEpochMillis] bounds the scan so a long-lived install doesn't have to hash every
     * set ever logged just to size a variety tie-break. */
    @Query(
        """
        SELECT s.exerciseId AS exerciseId, MAX(w.completedAt) AS completedAt
        FROM set_logs s
        INNER JOIN workout_sessions w ON w.id = s.sessionId
        WHERE s.isDone = 1 AND w.completedAt IS NOT NULL AND w.completedAt >= :sinceEpochMillis
            AND s.deletedAt IS NULL AND w.deletedAt IS NULL
        GROUP BY s.exerciseId
        ORDER BY completedAt DESC
        """,
    )
    fun observeRecentExerciseUsage(sinceEpochMillis: Long): Flow<List<RecentExerciseUsageRow>>

    @Insert
    suspend fun insert(setLog: SetLogEntity): Long

    @Insert
    suspend fun insertAll(setLogs: List<SetLogEntity>)

    @Update
    suspend fun update(setLog: SetLogEntity)

    /** P1-12 — removes one logged set from the session (soft delete). */
    @Query("UPDATE set_logs SET deletedAt = :nowMillis, updatedAt = :nowMillis WHERE id = :id AND deletedAt IS NULL")
    suspend fun softDelete(id: Long, nowMillis: Long)
    /** P1-1 "Lần trước" column — every completed set of this exercise from the most recent finished
     * session that trained it, other than [excludeSessionId] (the running one), in set order. */
    @Query(
        """
        SELECT s.* FROM set_logs s
        WHERE s.exerciseId = :exerciseId AND s.isDone = 1 AND s.deletedAt IS NULL AND s.sessionId = (
            SELECT w.id FROM workout_sessions w
            INNER JOIN set_logs l ON l.sessionId = w.id
            WHERE l.exerciseId = :exerciseId AND l.isDone = 1 AND l.deletedAt IS NULL
                AND w.completedAt IS NOT NULL AND w.deletedAt IS NULL AND w.id != :excludeSessionId
            ORDER BY w.startedAt DESC LIMIT 1
        )
        ORDER BY s.exerciseOrder, s.setIndex
        """,
    )
    suspend fun getLastSessionSetsForExercise(exerciseId: Long, excludeSessionId: Long): List<SetLogEntity>
}
