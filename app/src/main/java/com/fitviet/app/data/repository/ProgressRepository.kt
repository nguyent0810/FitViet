package com.fitviet.app.data.repository

import com.fitviet.app.data.local.dao.ExerciseDao
import com.fitviet.app.data.local.dao.MeasurementDao
import com.fitviet.app.data.local.dao.ProgressPhotoDao
import com.fitviet.app.data.local.dao.SetLogDao
import com.fitviet.app.data.local.dao.WorkoutSessionDao
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.data.local.entity.MeasurementEntity
import com.fitviet.app.data.local.entity.ProgressPhotoEntity
import com.fitviet.app.data.local.entity.WorkoutSessionEntity
import com.fitviet.app.domain.ActivityHeatmap
import com.fitviet.app.domain.ActivityHeatmapCalculator
import com.fitviet.app.domain.CompletedSet
import com.fitviet.app.domain.MuscleMapCalculator
import com.fitviet.app.domain.MuscleMapData
import com.fitviet.app.domain.MuscleMapSet
import com.fitviet.app.domain.MuscleRegion
import com.fitviet.app.domain.MuscleGroupWorkload
import com.fitviet.app.domain.PersonalBestInput
import com.fitviet.app.domain.PersonalRecordTrend
import com.fitviet.app.domain.ProgressRange
import com.fitviet.app.domain.ProgressSession
import com.fitviet.app.domain.ProgressSet
import com.fitviet.app.domain.ProgressStatsCalculator
import com.fitviet.app.domain.TrendBucket
import com.fitviet.app.domain.WeekStreakState
import com.fitviet.app.domain.WeekSummary
import com.fitviet.app.domain.WorkoutCompositionCalculator
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest

/** How many all-time bests the Progress tab lists. */
private const val PERSONAL_RECORD_LIMIT = 8

/** Everything the Progress tab shows for one [range]. */
data class ProgressData(
    val today: LocalDate,
    val range: ProgressRange,
    /** All completed sessions, newest first. */
    val completedSessions: List<WorkoutSessionEntity>,
    val weekSummary: WeekSummary,
    val volumeTrend: List<TrendBucket>,
    val personalRecords: List<PersonalRecordTrend>,
    val muscleWorkload: List<MuscleGroupWorkload>,
    /** Newest first (MeasurementDao order). */
    val measurements: List<MeasurementEntity>,
    /** Newest first. */
    val photos: List<ProgressPhotoEntity>,
    /** W2-H — the last 52 weeks, independent of [range]. */
    val heatmap: ActivityHeatmap = ActivityHeatmapCalculator.build(emptyList(), today),
    /** W2-H — per-muscle sets in [range], for the body map. */
    val muscleMap: MuscleMapData = MuscleMapCalculator.build(emptyList(), today),
)

private data class BodyAndCatalog(
    val measurements: List<MeasurementEntity>,
    val photos: List<ProgressPhotoEntity>,
    val streak: WeekStreakState,
    val exercises: Map<Long, ExerciseEntity>,
)

/**
 * The Progress tab's data. Set-level data is loaded only from [ProgressRange.sinceMillis] on (0 for
 * "all"), through the shared, warm-up/soft-delete-filtered `SetLogSql` queries, so nothing is
 * counted twice and the 4/12-week views stay cheap on a long history.
 */
class ProgressRepository(
    private val workoutSessionDao: WorkoutSessionDao,
    private val setLogDao: SetLogDao,
    private val measurementDao: MeasurementDao,
    private val progressPhotoDao: ProgressPhotoDao,
    /** W1-C — the week streak and weekly goal come from the same source as Home's. */
    private val weekStreakRepository: WeekStreakRepository,
    /** W2-H — exercise names and muscle labels for the body map. */
    private val exerciseDao: ExerciseDao,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(rangeFlow: Flow<ProgressRange>): Flow<ProgressData> {
        val zone = ZoneId.systemDefault()
        return combine(dayTicker(zone), rangeFlow) { today, range -> today to range }
            .flatMapLatest { (today, range) ->
                val bodyFlow = combine(
                    measurementDao.observeAll(),
                    progressPhotoDao.observeAll(),
                    weekStreakRepository.observe(today, zone),
                    exerciseDao.observeAll(),
                ) { m, p, s, e -> BodyAndCatalog(m, p, s, e.associateBy { it.id }) }
                combine(
                    workoutSessionDao.observeCompleted(),
                    setLogDao.observePersonalBests(PERSONAL_RECORD_LIMIT),
                    setLogDao.observeCompletedSetBreakdown(range.sinceMillis(today, zone)),
                    bodyFlow,
                ) { sessions, bests, breakdown, (measurements, photos, streak, exercises) ->
                    val progressSessions = sessions.mapNotNull { session ->
                        val completedAt = session.completedAt ?: return@mapNotNull null
                        ProgressSession(toDate(completedAt, zone), session.totalVolumeKg, session.durationSeconds)
                    }
                    val start = range.startDate(today) ?: LocalDate.MIN
                    val sets = breakdown.map { row ->
                        ProgressSet(row.exerciseId, toDate(row.completedAt, zone), row.weightKg, row.reps)
                    }
                    val composition = breakdown.map { row ->
                        CompletedSet(toDate(row.completedAt, zone), row.muscleGroupCode, row.movementType, row.weightKg * row.reps)
                    }
                    ProgressData(
                        today = today,
                        range = range,
                        completedSessions = sessions.sortedByDescending { it.completedAt ?: 0L },
                        weekSummary = ProgressStatsCalculator.weekSummary(progressSessions, today, streak.thisWeek.target)
                            .copy(weekStreak = streak.weeks),
                        volumeTrend = ProgressStatsCalculator.volumeTrend(progressSessions, today, range),
                        personalRecords = ProgressStatsCalculator.personalRecordTrends(
                            bests.map { PersonalBestInput(it.exerciseId, it.nameVi, it.maxWeightKg) },
                            sets,
                        ),
                        muscleWorkload = WorkoutCompositionCalculator.muscleGroupWorkload(composition, start),
                        measurements = measurements,
                        photos = photos,
                        heatmap = ActivityHeatmapCalculator.build(progressSessions, today),
                        muscleMap = MuscleMapCalculator.build(
                            breakdown.map { row ->
                                val exercise = exercises[row.exerciseId]
                                MuscleMapSet(
                                    exerciseId = row.exerciseId,
                                    exerciseName = exercise?.nameVi.orEmpty(),
                                    date = toDate(row.completedAt, zone),
                                    primaryRegions = MuscleRegion.primaryOf(exercise?.primaryMuscle.orEmpty(), row.muscleGroupCode),
                                )
                            },
                            today,
                        ),
                    )
                }
            }
    }

    private fun toDate(epochMillis: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
}
