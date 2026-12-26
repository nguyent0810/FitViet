package com.fitviet.app.data.repository

import com.fitviet.app.data.local.dao.ExerciseDao
import com.fitviet.app.data.local.dao.SetLogDao
import com.fitviet.app.data.local.dao.WorkoutSessionDao
import com.fitviet.app.data.local.dao.WorkoutTemplateDao
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.data.local.entity.SetLogEntity
import com.fitviet.app.data.local.entity.WorkoutSessionEntity
import com.fitviet.app.data.local.entity.WorkoutTemplateEntity
import com.fitviet.app.data.local.entity.WorkoutTemplateExerciseEntity
import com.fitviet.app.domain.ExerciseHistoryCalculator
import com.fitviet.app.domain.ExerciseHistoryEntry
import com.fitviet.app.domain.LoadCalculator
import com.fitviet.app.domain.SetType
import com.fitviet.app.domain.LoggedSetPoint
import com.fitviet.app.domain.PersonalRecordCalculator
import com.fitviet.app.domain.SessionPersonalRecord
import com.fitviet.app.domain.WorkoutSessionSource
import com.fitviet.app.ui.workout.LoggedSet
import com.fitviet.app.ui.workout.PlannedSet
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

/** P1-3 — a saved workout template as listed on the start screen. */
data class WorkoutTemplateSummary(
    val id: Long,
    val name: String,
    val exerciseCount: Int,
    val lastUsedAt: Long?,
)

/** P1-3 — one exercise of a template, resolved to its [ExerciseEntity]. Adjacent rows sharing a
 * non-null [supersetGroup] form a superset. */
data class WorkoutTemplateItem(
    val exercise: ExerciseEntity,
    val targetSets: Int,
    val targetRepsMin: Int,
    val targetRepsMax: Int,
    val targetWeightKg: Double?,
    val supersetGroup: String? = null,
)

data class WorkoutTemplateDetail(val id: Long, val name: String, val items: List<WorkoutTemplateItem>)

/** P1-3 — what "Lưu thành mẫu" stores for one exercise. */
data class WorkoutTemplateDraftItem(
    val exerciseId: Long,
    val targetSets: Int,
    val targetRepsMin: Int,
    val targetRepsMax: Int,
    val targetWeightKg: Double?,
    val supersetGroup: String? = null,
)

interface WorkoutRepository {
    /** [monthlyPlanDayId], when non-null, is the authoritative "Hit & Run" (Gate 63+) regenerate-
     * lock signal — see [com.fitviet.app.data.repository.MonthlyPlanRepository]'s lock rule.
     * [source] defaults to PLAN when a plan day is given and FREE otherwise (P1-3). */
    suspend fun startSession(
        dayLabel: String,
        startedAtMillis: Long,
        monthlyPlanDayId: Long? = null,
        source: WorkoutSessionSource = if (monthlyPlanDayId == null) WorkoutSessionSource.FREE else WorkoutSessionSource.PLAN,
    ): Long

    /** Persisted as each set completes rather than batched at the end, so a killed process doesn't lose logged sets. */
    suspend fun logSet(sessionId: Long, set: LoggedSet)

    /** P1-1 — rewrites an already logged set (matched by exercise order and set index). */
    suspend fun updateLoggedSet(sessionId: Long, set: LoggedSet) {}

    /** P1-1 — removes an already logged set ("Hoàn tác"). */
    suspend fun deleteLoggedSet(sessionId: Long, exerciseOrder: Int, setIndex: Int) {}

    /** [notes] (P1-1) is the session note, stored when non-blank. */
    suspend fun completeSession(sessionId: Long, completedAtMillis: Long, totalVolumeKg: Double, durationSeconds: Int, notes: String? = null)

    /** "Huỷ buổi tập" — soft-deletes the session and its sets. */
    suspend fun discardSession(sessionId: Long, nowMillis: Long) {}

    /** P1-1 "Lần trước" — the sets of this exercise from its most recent finished session other
     * than [excludeSessionId], in order (warm-ups flagged). Empty when never trained. */
    suspend fun getPreviousSets(exerciseId: Long, excludeSessionId: Long? = null): List<PlannedSet> = emptyList()

    /** Heaviest working set ever logged for this exercise outside [excludeSessionId], or null when
     * there is no history (live PR detection). */
    suspend fun getPersonalBestKg(exerciseId: Long, excludeSessionId: Long? = null): Double? = null

    /** P1-3 templates. */
    fun observeTemplates(): Flow<List<WorkoutTemplateSummary>> = flowOf(emptyList())

    suspend fun getTemplate(templateId: Long): WorkoutTemplateDetail? = null

    suspend fun saveTemplate(name: String, items: List<WorkoutTemplateDraftItem>, nowMillis: Long): Long = 0L

    suspend fun markTemplateUsed(templateId: Long, nowMillis: Long) {}

    suspend fun deleteTemplate(templateId: Long, nowMillis: Long) {}

    /** The weight to suggest for [reps] reps of this exercise, estimated by [LoadCalculator] from the
     * strongest completed set of any session, or null if it's never been logged. */
    suspend fun getRecommendedWeight(exerciseId: Long, reps: Int): Double?

    /** W1-C — the week streak from [WeekStreakRepository], so the finish screen and the share card
     * show the same number as Home and Progress. One-shot, read right after [completeSession]. */
    suspend fun getCurrentWeekStreak(today: LocalDate): Int

    /** Feature #10 (Gate 46) — per-exercise progress history, newest first, one entry per date
     * logged (that date's heaviest set). Backs Exercise Detail's "Tiến bộ" tab. */
    fun observeHistoryForExercise(exerciseId: Long): Flow<List<ExerciseHistoryEntry>>

    /** Redesign Gate 6d — did this just-finished session set a genuine new all-time best for any
     * exercise it trained (per [PersonalRecordCalculator.isNewRecord])? One-shot, called right
     * after [completeSession] lands, same "read once at session-finish time" pattern
     * [getCurrentWeekStreak] already established. When more than one exercise PR'd in the same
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

        /** "Exclude no session" for queries that take a session id to leave out. */
        const val NO_SESSION = -1L
    }
}

class RoomWorkoutRepository(
    private val workoutSessionDao: WorkoutSessionDao,
    private val setLogDao: SetLogDao,
    private val exerciseDao: ExerciseDao,
    private val templateDao: WorkoutTemplateDao? = null,
    /** W1-C — reads the shared week streak (`WeekStreakRepository.current`); null in tests → 0. */
    private val weekStreak: (suspend (LocalDate) -> Int)? = null,
) : WorkoutRepository {
    override suspend fun startSession(dayLabel: String, startedAtMillis: Long, monthlyPlanDayId: Long?, source: WorkoutSessionSource): Long =
        workoutSessionDao.insert(
            WorkoutSessionEntity(
                dayLabel = dayLabel,
                startedAt = startedAtMillis,
                monthlyPlanDayId = monthlyPlanDayId,
                source = source.name,
            ),
        )

    override suspend fun updateLoggedSet(sessionId: Long, set: LoggedSet) {
        val row = setLogDao.getAllForSession(sessionId)
            .lastOrNull { it.exerciseOrder == set.exerciseOrder && it.setIndex == set.setIndex } ?: return
        setLogDao.update(
            row.copy(
                weightKg = set.weightKg,
                reps = set.reps,
                isWarmup = set.isWarmup,
                setType = set.type.name,
                rpe = set.rpe,
                note = set.note,
                exerciseId = set.exerciseId,
            ),
        )
    }

    override suspend fun deleteLoggedSet(sessionId: Long, exerciseOrder: Int, setIndex: Int) {
        val now = System.currentTimeMillis()
        setLogDao.getAllForSession(sessionId)
            .filter { it.exerciseOrder == exerciseOrder && it.setIndex == setIndex }
            .forEach { setLogDao.softDelete(it.id, now) }
    }

    override suspend fun discardSession(sessionId: Long, nowMillis: Long) = workoutSessionDao.softDelete(sessionId, nowMillis)

    override suspend fun getPreviousSets(exerciseId: Long, excludeSessionId: Long?): List<PlannedSet> =
        setLogDao.getLastSessionSetsForExercise(exerciseId, excludeSessionId ?: WorkoutRepository.NO_SESSION)
            .map { PlannedSet(it.weightKg, it.reps, SetType.fromStored(it.setType, it.isWarmup)) }

    override suspend fun getPersonalBestKg(exerciseId: Long, excludeSessionId: Long?): Double? =
        setLogDao.getPersonalBestExcludingSession(exerciseId, excludeSessionId ?: WorkoutRepository.NO_SESSION)?.weightKg

    override fun observeTemplates(): Flow<List<WorkoutTemplateSummary>> {
        val dao = templateDao ?: return flowOf(emptyList())
        return dao.observeAll().map { templates ->
            templates.map { template ->
                WorkoutTemplateSummary(
                    id = template.id,
                    name = template.name,
                    exerciseCount = dao.getExercises(template.id).size,
                    lastUsedAt = template.lastUsedAt,
                )
            }
        }
    }

    override suspend fun getTemplate(templateId: Long): WorkoutTemplateDetail? {
        val dao = templateDao ?: return null
        val template = dao.getById(templateId) ?: return null
        val items = dao.getExercises(templateId).mapNotNull { row ->
            val exercise = exerciseDao.getById(row.exerciseId) ?: return@mapNotNull null
            WorkoutTemplateItem(
                exercise = exercise,
                targetSets = row.targetSets,
                targetRepsMin = row.targetRepsMin,
                targetRepsMax = row.targetRepsMax,
                targetWeightKg = row.targetWeightKg,
                supersetGroup = row.supersetGroup,
            )
        }
        return WorkoutTemplateDetail(template.id, template.name, items)
    }

    override suspend fun saveTemplate(name: String, items: List<WorkoutTemplateDraftItem>, nowMillis: Long): Long {
        val dao = templateDao ?: return 0L
        return dao.insertWithExercises(
            WorkoutTemplateEntity(name = name, createdAt = nowMillis, updatedAt = nowMillis),
            items.mapIndexed { index, item ->
                WorkoutTemplateExerciseEntity(
                    templateId = 0L,
                    exerciseId = item.exerciseId,
                    orderIndex = index,
                    targetSets = item.targetSets,
                    targetRepsMin = item.targetRepsMin,
                    targetRepsMax = item.targetRepsMax,
                    targetWeightKg = item.targetWeightKg,
                    supersetGroup = item.supersetGroup,
                    updatedAt = nowMillis,
                )
            },
        )
    }

    override suspend fun markTemplateUsed(templateId: Long, nowMillis: Long) {
        templateDao?.markUsed(templateId, nowMillis)
    }

    override suspend fun deleteTemplate(templateId: Long, nowMillis: Long) {
        templateDao?.softDelete(templateId, nowMillis)
    }

    override suspend fun getRecommendedWeight(exerciseId: Long, reps: Int): Double? =
        setLogDao.getStrongestSet(exerciseId)?.let { LoadCalculator.weightFor(it, reps) }

    override suspend fun getCurrentWeekStreak(today: LocalDate): Int = weekStreak?.invoke(today) ?: 0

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
                isWarmup = set.isWarmup,
                setType = set.type.name,
                rpe = set.rpe,
                note = set.note,
            ),
        )
    }

    override suspend fun completeSession(sessionId: Long, completedAtMillis: Long, totalVolumeKg: Double, durationSeconds: Int, notes: String?) {
        val session = workoutSessionDao.getById(sessionId) ?: return
        workoutSessionDao.update(
            session.copy(
                completedAt = completedAtMillis,
                totalVolumeKg = totalVolumeKg,
                durationSeconds = durationSeconds,
                notes = notes?.trim()?.takeIf { it.isNotEmpty() } ?: session.notes,
            ),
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
                type = SetType.fromStored(log.setType, log.isWarmup),
                rpe = log.rpe,
                note = log.note,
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
