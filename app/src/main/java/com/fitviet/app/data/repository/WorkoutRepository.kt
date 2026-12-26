package com.fitviet.app.data.repository

import com.fitviet.app.data.local.dao.ExerciseDao
import com.fitviet.app.data.local.dao.SetLogDao
import com.fitviet.app.data.local.dao.WorkoutSessionDao
import com.fitviet.app.data.local.entity.SetLogEntity
import com.fitviet.app.data.local.entity.WorkoutSessionEntity
import com.fitviet.app.domain.DashboardStatsCalculator
import com.fitviet.app.domain.ExerciseHistoryCalculator
import com.fitviet.app.domain.ExerciseHistoryEntry
import com.fitviet.app.domain.LoadCalculator
import com.fitviet.app.domain.LoggedSetPoint
import com.fitviet.app.domain.PersonalRecordCalculator
import com.fitviet.app.domain.SessionPersonalRecord
import com.fitviet.app.domain.WorkoutSessionSource
import com.fitviet.app.ui.workout.LoggedSet
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** P0-1 — an unfinished session with logged sets, as needed to resume it. [sets] are in logging
 * order (exercise order, then set index). */
data class OpenWorkoutSession(
    val sessionId: Long,
    val startedAtMillis: Long,
    val sets: List<LoggedSet>,
)

/** P0-1 — what Dashboard's "Tiếp tục buổi tập" card shows. */
data class ResumableWorkout(
    val sessionId: Long,
    val monthlyPlanDayId: Long,
    val dayLabel: String,
    val startedAtMillis: Long,
    val setCount: Int,
)

interface WorkoutRepository {
    /** [monthlyPlanDayId], when non-null, is the authoritative "Hit & Run" (Gate 63+) regenerate-
     * lock signal — see [com.fitviet.app.data.repository.MonthlyPlanRepository]'s lock rule. */
    suspend fun startSession(dayLabel: String, startedAtMillis: Long, monthlyPlanDayId: Long? = null): Long

    /** Persisted as each set completes rather than batched at the end, so a killed process doesn't lose logged sets. */
    suspend fun logSet(sessionId: Long, set: LoggedSet)

    suspend fun completeSession(sessionId: Long, completedAtMillis: Long, totalVolumeKg: Double, durationSeconds: Int)

    /** The weight to suggest for [reps] reps of this exercise, estimated by [LoadCalculator] from the
     * strongest completed set of any session, or null if it's never been logged. */
    suspend fun getRecommendedWeight(exerciseId: Long, reps: Int): Double?

    /** Feature #4 (Gate 40) — reuses [DashboardStatsCalculator]'s streak rule so the number shown
     * on the "share this workout" action always matches Dashboard's own streak, rather than a
     * second, potentially-diverging definition. One-shot (not observed) since it's only read once,
     * right after [completeSession] lands, at session-finish time. */
    suspend fun getCurrentStreakDays(today: LocalDate): Int

    /** Feature #10 (Gate 46) — per-exercise progress history, newest first, one entry per date
     * logged (that date's heaviest set). Backs Exercise Detail's "Tiến bộ" tab. */
    fun observeHistoryForExercise(exerciseId: Long): Flow<List<ExerciseHistoryEntry>>

    /** Redesign Gate 6d — did this just-finished session set a genuine new all-time best for any
     * exercise it trained (per [PersonalRecordCalculator.isNewRecord])? One-shot, called right
     * after [completeSession] lands, same "read once at session-finish time" pattern
     * [getCurrentStreakDays] already established. When more than one exercise PR'd in the same
     * session, the heaviest one wins — the mock's own result card has room for exactly one badge,
     * and the heaviest lift is the one worth leading with. Null when nothing in this session beat
     * its own prior best. */
    suspend fun findSessionPersonalRecord(sessionId: Long): SessionPersonalRecord?

    /** P0-1 — the unfinished session for [monthlyPlanDayId] that has logged sets and started less
     * than [STALE_SESSION_MILLIS] before [nowMillis], or null. A stale one found here is closed
     * (see [closeStaleSessions]) instead of returned. */
    suspend fun findOpenSession(monthlyPlanDayId: Long, nowMillis: Long): OpenWorkoutSession? = null

    /** P0-2 — closes an unfinished session as ended early (the user restarted the day). */
    suspend fun endSessionEarly(sessionId: Long) {}

    /** P0-2 — run once at start-up: closes sessions with sets left open for more than
     * [STALE_SESSION_MILLIS] as ended early, and deletes open sessions that have no sets. */
    suspend fun closeStaleSessions(nowMillis: Long) {}

    /** P0-1 — the session Dashboard offers to resume, if any (same freshness rule as
     * [findOpenSession], evaluated against [nowMillis] when subscribed). */
    fun observeResumableSession(nowMillis: Long): Flow<ResumableWorkout?> = flowOf(null)

    companion object {
        /** An unfinished session older than this is no longer resumed but closed as ended early. */
        const val STALE_SESSION_MILLIS = 12L * 60 * 60 * 1000
    }
}

class RoomWorkoutRepository(
    private val workoutSessionDao: WorkoutSessionDao,
    private val setLogDao: SetLogDao,
    private val exerciseDao: ExerciseDao,
) : WorkoutRepository {
    override suspend fun startSession(dayLabel: String, startedAtMillis: Long, monthlyPlanDayId: Long?): Long =
        workoutSessionDao.insert(
            WorkoutSessionEntity(
                dayLabel = dayLabel,
                startedAt = startedAtMillis,
                monthlyPlanDayId = monthlyPlanDayId,
                source = if (monthlyPlanDayId == null) WorkoutSessionSource.FREE.name else WorkoutSessionSource.PLAN.name,
            ),
        )

    override suspend fun getRecommendedWeight(exerciseId: Long, reps: Int): Double? =
        setLogDao.getStrongestSet(exerciseId)?.let { LoadCalculator.weightFor(it, reps) }

    override suspend fun getCurrentStreakDays(today: LocalDate): Int {
        val zone = ZoneId.systemDefault()
        val trainedDates = workoutSessionDao.observeCompleted().first()
            .mapNotNull { session -> session.completedAt?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() } }
            .toSet()
        return DashboardStatsCalculator.currentStreak(trainedDates, today)
    }

    override suspend fun logSet(sessionId: Long, set: LoggedSet) {
        setLogDao.insert(
            SetLogEntity(
                sessionId = sessionId,
                exerciseId = set.exerciseId,
                exerciseOrder = set.exerciseOrder,
                setIndex = set.setIndex,
                weightKg = set.weightKg,
                reps = set.reps,
                isDone = true,
            ),
        )
    }

    override suspend fun completeSession(sessionId: Long, completedAtMillis: Long, totalVolumeKg: Double, durationSeconds: Int) {
        val session = workoutSessionDao.getById(sessionId) ?: return
        workoutSessionDao.update(
            session.copy(completedAt = completedAtMillis, totalVolumeKg = totalVolumeKg, durationSeconds = durationSeconds),
        )
    }

    override fun observeHistoryForExercise(exerciseId: Long): Flow<List<ExerciseHistoryEntry>> {
        val zone = ZoneId.systemDefault()
        return setLogDao.observeHistoryForExercise(exerciseId).map { rows ->
            val points = rows.map { row ->
                LoggedSetPoint(
                    date = Instant.ofEpochMilli(row.completedAt).atZone(zone).toLocalDate(),
                    weightKg = row.weightKg,
                    reps = row.reps,
                )
            }
            ExerciseHistoryCalculator.bestSetPerDate(points)
        }
    }

    override suspend fun findOpenSession(monthlyPlanDayId: Long, nowMillis: Long): OpenWorkoutSession? {
        val session = workoutSessionDao.findOpenSessionForMonthlyPlanDay(monthlyPlanDayId) ?: return null
        if (session.startedAt < nowMillis - WorkoutRepository.STALE_SESSION_MILLIS) {
            closeStaleSessions(nowMillis)
            return null
        }
        val sets = setLogDao.getAllForSession(session.id).map { log ->
            LoggedSet(
                exerciseId = log.exerciseId,
                exerciseOrder = log.exerciseOrder,
                setIndex = log.setIndex,
                weightKg = log.weightKg,
                reps = log.reps,
            )
        }
        return OpenWorkoutSession(sessionId = session.id, startedAtMillis = session.startedAt, sets = sets)
    }

    override suspend fun endSessionEarly(sessionId: Long) = workoutSessionDao.endSessionEarly(sessionId)

    override suspend fun closeStaleSessions(nowMillis: Long) {
        workoutSessionDao.closeStaleSessions(nowMillis - WorkoutRepository.STALE_SESSION_MILLIS)
        workoutSessionDao.deleteEmptyOpenSessions()
    }

    override fun observeResumableSession(nowMillis: Long): Flow<ResumableWorkout?> =
        workoutSessionDao.observeResumableSession(nowMillis - WorkoutRepository.STALE_SESSION_MILLIS).map { row ->
            row?.let {
                ResumableWorkout(
                    sessionId = it.sessionId,
                    monthlyPlanDayId = it.monthlyPlanDayId,
                    dayLabel = it.dayLabel,
                    startedAtMillis = it.startedAt,
                    setCount = it.setCount,
                )
            }
        }

    override suspend fun findSessionPersonalRecord(sessionId: Long): SessionPersonalRecord? {
        val sessionMaxByExercise = setLogDao.getSetsForSessionOnce(sessionId)
            .groupBy { it.exerciseId }
            .mapValues { (_, sets) -> sets.maxOf { it.weightKg } }
        var best: SessionPersonalRecord? = null
        for ((exerciseId, weightKg) in sessionMaxByExercise) {
            val priorBest = setLogDao.getPersonalBestExcludingSession(exerciseId, sessionId)?.weightKg
            if (!PersonalRecordCalculator.isNewRecord(weightKg, priorBest)) continue
            if (best == null || weightKg > best.weightKg) {
                val exerciseName = exerciseDao.getById(exerciseId)?.nameVi ?: continue
                best = SessionPersonalRecord(exerciseId, exerciseName, weightKg)
            }
        }
        return best
    }
}
