package com.fitviet.app.data.highlights

import com.fitviet.app.data.local.dao.ExerciseDao
import com.fitviet.app.data.local.dao.MealDao
import com.fitviet.app.data.local.dao.MeasurementDao
import com.fitviet.app.data.local.dao.SetBreakdownRow
import com.fitviet.app.data.local.dao.SetLogDao
import com.fitviet.app.data.local.dao.WorkoutSessionDao
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.data.local.entity.MeasurementEntity
import com.fitviet.app.data.local.entity.WorkoutSessionEntity
import com.fitviet.app.data.repository.WeekStreakRepository
import com.fitviet.app.data.repository.dayTicker
import com.fitviet.app.domain.MovementType
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.domain.WorkoutSessionSource
import com.fitviet.app.domain.achievements.AchievementBoard
import com.fitviet.app.domain.achievements.AchievementEngine
import com.fitviet.app.domain.recap.ExerciseInfo
import com.fitviet.app.domain.recap.LoggedSet
import com.fitviet.app.domain.recap.Recap
import com.fitviet.app.domain.recap.RecapEngine
import com.fitviet.app.domain.recap.RecapPeriod
import com.fitviet.app.domain.recap.RecapSchedule
import com.fitviet.app.domain.recap.StreakInputs
import com.fitviet.app.domain.recap.TrainedSession
import com.fitviet.app.domain.recap.TrainingHistory
import com.fitviet.app.domain.recap.WeightEntry
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

/** A recap the hub lists. */
data class RecapEntry(val period: RecapPeriod, val sessions: Int, val volumeKg: Double, val opened: Boolean)

data class RecapIndex(
    /** This season's year in review, when it has enough sessions. */
    val year: RecapEntry?,
    /** Finished months with sessions, newest first. */
    val months: List<RecapEntry>,
    /** What Home should promote, if anything. */
    val featured: RecapPeriod?,
    /** When nothing is available yet but the current month has sessions: the day its recap opens. */
    val nextOpensOn: LocalDate?,
    val hasAnySession: Boolean,
)

/** Home's one highlight card: a recap to open, or badges not seen yet. */
sealed interface HomeHighlight {
    data class RecapReady(val period: RecapPeriod) : HomeHighlight
    data class NewBadges(val ids: List<String>) : HomeHighlight
}

/**
 * W2-B/W2-C — reads the user's whole training log once ([observeHistory]) and derives badges and
 * recaps from it. Nothing here writes to Room; badge unlock days and "seen"/"opened" marks go to
 * [HighlightsPreferences].
 *
 * Uses existing queries only: sessions, the counted-set breakdown (warm-ups and deleted rows are
 * already excluded there, so badges follow the same counting rules as every other stat), exercises,
 * meals and measurements. Sets are matched to their session by the session's completion time, which
 * the breakdown query carries.
 */
class HighlightsRepository(
    private val workoutSessionDao: WorkoutSessionDao,
    private val setLogDao: SetLogDao,
    private val exerciseDao: ExerciseDao,
    private val mealDao: MealDao,
    private val measurementDao: MeasurementDao,
    private val weekStreakRepository: WeekStreakRepository,
    private val preferences: HighlightsPreferences,
    private val zone: ZoneId = ZoneId.systemDefault(),
) {
    fun observeHistory(): Flow<TrainingHistory> {
        val raw = combine(
            workoutSessionDao.observeCompleted(),
            setLogDao.observeCompletedSetBreakdown(0L),
            exerciseDao.observeAll(),
        ) { sessions, sets, exercises -> Triple(sessions, sets, exercises) }
        val extras = combine(
            mealDao.observeForRange(0L, Long.MAX_VALUE).map { meals -> meals.map { LocalDate.ofEpochDay(it.epochDay) }.toSet() }.distinctUntilChanged(),
            measurementDao.observeAll(),
            weekStreakRepository.observeGoal(),
            weekStreakRepository.settings,
        ) { mealDays, measurements, goal, streak ->
            Extras(mealDays, measurements, StreakInputs(currentGoal = goal, goals = streak.goals, pauses = streak.pauses))
        }
        return combine(raw, extras) { (sessions, sets, exercises), extra ->
            buildHistory(sessions, sets, exercises, extra.measurements, extra.mealDays, extra.streak, zone)
        }.flowOn(Dispatchers.Default)
    }

    /** Badges, recomputed when history, the day or the marks change. Records new unlock days. */
    fun observeBoard(): Flow<AchievementBoard> = combine(observeHistory(), dayTicker(zone), preferences.settings) { history, today, settings ->
        AchievementBoard.of(AchievementEngine.evaluate(history, today), settings.unlocked, settings.seen)
    }.onEach { board -> if (board.freshUnlocks.isNotEmpty()) preferences.recordUnlocks(board.freshUnlocks) }
        .flowOn(Dispatchers.Default)

    fun observeRecapIndex(): Flow<RecapIndex> = combine(observeHistory(), dayTicker(zone), preferences.settings) { history, today, settings ->
        recapIndex(history, today, settings.openedRecaps)
    }.flowOn(Dispatchers.Default)

    fun observeRecap(period: RecapPeriod): Flow<Recap> = observeHistory().map { RecapEngine.build(it, period) }.flowOn(Dispatchers.Default)

    /** Home's card: a fresh recap first (it is seasonal), else badges not seen yet. */
    fun observeHomeHighlight(): Flow<HomeHighlight?> = combine(observeHistory(), dayTicker(zone), preferences.settings) { history, today, settings ->
        RecapSchedule.featured(history, today, settings.openedRecaps)?.let { return@combine HomeHighlight.RecapReady(it) }
        val board = AchievementBoard.of(AchievementEngine.evaluate(history, today), settings.unlocked, settings.seen)
        if (board.freshUnlocks.isNotEmpty()) preferences.recordUnlocks(board.freshUnlocks)
        board.newItems.takeIf { it.isNotEmpty() }?.let { items -> HomeHighlight.NewBadges(items.map { it.achievement.id }) }
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    fun markSeen(ids: Collection<String>) = preferences.markSeen(ids)

    fun markRecapOpened(period: RecapPeriod) = preferences.markRecapOpened(period.key)

    private class Extras(val mealDays: Set<LocalDate>, val measurements: List<MeasurementEntity>, val streak: StreakInputs)

    companion object {
        /** Pure assembly of [TrainingHistory] from rows; public for tests and the JVM perf check. */
        fun buildHistory(
            sessions: List<WorkoutSessionEntity>,
            sets: List<SetBreakdownRow>,
            exercises: List<ExerciseEntity>,
            measurements: List<MeasurementEntity>,
            mealDays: Set<LocalDate>,
            streak: StreakInputs,
            zone: ZoneId,
        ): TrainingHistory {
            val setsBySessionEnd = sets.groupBy { it.completedAt }
            val trained = sessions.mapNotNull { session ->
                val completedAt = session.completedAt ?: return@mapNotNull null
                TrainedSession(
                    key = session.id,
                    startedAt = Instant.ofEpochMilli(session.startedAt).atZone(zone).toLocalDateTime(),
                    completedAt = Instant.ofEpochMilli(completedAt).atZone(zone).toLocalDateTime(),
                    durationSeconds = session.durationSeconds,
                    timeIsReal = session.source != WorkoutSessionSource.BACKDATED.name,
                    sets = setsBySessionEnd[completedAt].orEmpty().map { LoggedSet(it.exerciseId, it.weightKg, it.reps) },
                )
            }
            return TrainingHistory(
                sessions = trained,
                exercises = exercises.associate { e ->
                    e.id to ExerciseInfo(
                        id = e.id,
                        nameVi = e.nameVi,
                        nameEn = e.nameEn,
                        muscleGroup = runCatching { MuscleGroup.valueOf(e.muscleGroupCode) }.getOrNull(),
                        movementType = runCatching { MovementType.valueOf(e.movementType) }.getOrNull(),
                    )
                },
                weights = measurements.mapNotNull { m -> m.weightKg?.takeIf { it > 0 }?.let { WeightEntry(LocalDate.ofEpochDay(m.epochDay), it) } },
                mealDays = mealDays,
                allCompletedDates = trained.map { it.date },
                streak = streak,
            )
        }

        fun recapIndex(history: TrainingHistory, today: LocalDate, opened: Set<String>): RecapIndex {
            fun entry(period: RecapPeriod): RecapEntry {
                val inPeriod = history.realSessions.filter { it.date in period }
                return RecapEntry(period, inPeriod.size, inPeriod.sumOf { it.volumeKg }, period.key in opened)
            }
            val year = RecapSchedule.availableYear(history, today)?.let { entry(RecapPeriod.year(it)) }
            val months = RecapSchedule.availableMonths(history, today).map { entry(RecapPeriod.month(it)) }
            val current = YearMonth.from(today)
            val trainsThisMonth = history.realSessions.any { YearMonth.from(it.date) == current }
            return RecapIndex(
                year = year,
                months = months,
                featured = RecapSchedule.featured(history, today, opened),
                nextOpensOn = if (trainsThisMonth) current.plusMonths(1).atDay(1) else null,
                hasAnySession = history.realSessions.isNotEmpty(),
            )
        }
    }
}
