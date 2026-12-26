package com.fitviet.app.ui.diary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.local.entity.ProgressPhotoEntity
import com.fitviet.app.data.local.entity.WorkoutSessionEntity
import com.fitviet.app.data.repository.ProfileRepository
import com.fitviet.app.data.repository.ProgressRepository
import com.fitviet.app.domain.ActivityHeatmap
import com.fitviet.app.domain.ActivityHeatmapCalculator
import com.fitviet.app.domain.BodyMetric
import com.fitviet.app.domain.BodyMetricCalculator
import com.fitviet.app.domain.MeasurementValues
import com.fitviet.app.domain.MetricPoint
import com.fitviet.app.domain.MetricReading
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.domain.MuscleGroupWorkload
import com.fitviet.app.domain.MuscleMapCalculator
import com.fitviet.app.domain.MuscleMapData
import com.fitviet.app.domain.MuscleMapMode
import com.fitviet.app.domain.MuscleRegion
import com.fitviet.app.domain.PersonalRecordTrend
import com.fitviet.app.domain.ProgressRange
import com.fitviet.app.domain.ProgressStatsCalculator
import com.fitviet.app.domain.TrendBucket
import com.fitviet.app.domain.WeekSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

private const val RECENT_SESSIONS_DISPLAY_LIMIT = 3
private const val PHOTO_STRIP_LIMIT = 8

/** The Progress tab ("Tiến độ"): training stats, records, muscle balance and body, for one range. */
data class ProgressUiState(
    /** False until the first real read, so a user with history never sees empty states flash. */
    val isLoaded: Boolean = false,
    val range: ProgressRange = ProgressRange.FOUR_WEEKS,
    val hasAnySession: Boolean = false,
    val weekSummary: WeekSummary = WeekSummary(0, 3, 0.0, 0, 0),
    val volumeTrend: List<TrendBucket> = emptyList(),
    /** Bar picked in the volume chart; null = the latest bucket. */
    val selectedBucketIndex: Int? = null,
    val personalRecords: List<PersonalRecordTrend> = emptyList(),
    val muscleWorkload: List<MuscleGroupWorkload> = emptyList(),
    val muscleHeat: Map<MuscleGroup, Float> = emptyMap(),
    val leastTrained: MuscleGroup? = null,
    val latestReadings: List<MetricReading> = emptyList(),
    val availableMetrics: List<BodyMetric> = emptyList(),
    val bodyMetric: BodyMetric = BodyMetric.WEIGHT,
    val bodyPoints: List<MetricPoint> = emptyList(),
    val bodyMetricDayCount: Int = 0,
    val photos: List<ProgressPhotoEntity> = emptyList(),
    val photoCount: Int = 0,
    val recentSessions: List<WorkoutSessionEntity> = emptyList(),
    val showMeasurementSheet: Boolean = false,
    /** W2-H — 52-week heat calendar (independent of [range]) and the day picked in it. */
    val heatmap: ActivityHeatmap = ActivityHeatmapCalculator.build(emptyList(), LocalDate.of(2000, 1, 3)),
    val selectedHeatDate: LocalDate? = null,
    /** W2-H — the body map for [range]. */
    val muscleMap: MuscleMapData = MuscleMapCalculator.build(emptyList(), LocalDate.of(2000, 1, 3)),
    val muscleMapMode: MuscleMapMode = MuscleMapMode.SETS,
    val selectedRegion: MuscleRegion? = null,
) {
    val hasBodyData: Boolean get() = latestReadings.isNotEmpty() || photoCount > 0
    val selectedBucket: TrendBucket? get() = volumeTrend.getOrNull(selectedBucketIndex ?: volumeTrend.lastIndex)
}

private data class UiChoices(
    val selectedBucketIndex: Int? = null,
    val preferredMetric: BodyMetric? = null,
    val showMeasurementSheet: Boolean = false,
    val selectedHeatDate: LocalDate? = null,
    val muscleMapMode: MuscleMapMode = MuscleMapMode.SETS,
    val selectedRegion: MuscleRegion? = null,
)

class DiaryViewModel(
    repository: ProgressRepository,
    private val profileRepository: ProfileRepository,
) : ViewModel() {
    private val range = MutableStateFlow(ProgressRange.FOUR_WEEKS)
    private val choices = MutableStateFlow(UiChoices())

    val uiState: StateFlow<ProgressUiState> = combine(repository.observe(range), choices) { data, ui ->
        val metric = BodyMetricCalculator.selectMetric(data.measurements, ui.preferredMetric)
        ProgressUiState(
            isLoaded = true,
            range = data.range,
            hasAnySession = data.completedSessions.isNotEmpty(),
            weekSummary = data.weekSummary,
            volumeTrend = data.volumeTrend,
            selectedBucketIndex = ui.selectedBucketIndex?.takeIf { it in data.volumeTrend.indices },
            personalRecords = data.personalRecords,
            muscleWorkload = ProgressStatsCalculator.visibleGroups(data.muscleWorkload),
            muscleHeat = ProgressStatsCalculator.muscleHeat(data.muscleWorkload),
            leastTrained = ProgressStatsCalculator.leastTrained(data.muscleWorkload),
            latestReadings = BodyMetricCalculator.latestReadings(data.measurements),
            availableMetrics = BodyMetricCalculator.availableMetrics(data.measurements),
            bodyMetric = metric,
            bodyPoints = BodyMetricCalculator.points(data.measurements, metric, data.range.startDate(data.today)),
            bodyMetricDayCount = BodyMetricCalculator.points(data.measurements, metric, null).size,
            photos = data.photos.take(PHOTO_STRIP_LIMIT),
            photoCount = data.photos.size,
            recentSessions = data.completedSessions.take(RECENT_SESSIONS_DISPLAY_LIMIT),
            showMeasurementSheet = ui.showMeasurementSheet,
            heatmap = data.heatmap,
            selectedHeatDate = ui.selectedHeatDate,
            muscleMap = data.muscleMap,
            muscleMapMode = ui.muscleMapMode,
            selectedRegion = ui.selectedRegion,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgressUiState())

    fun selectRange(value: ProgressRange) {
        range.value = value
        choices.value = choices.value.copy(selectedBucketIndex = null)
    }

    fun selectHeatDay(date: LocalDate) {
        choices.value = choices.value.copy(selectedHeatDate = date.takeIf { it != choices.value.selectedHeatDate })
    }

    fun selectMuscleMapMode(mode: MuscleMapMode) {
        choices.value = choices.value.copy(muscleMapMode = mode)
    }

    fun selectRegion(region: MuscleRegion?) {
        choices.value = choices.value.copy(selectedRegion = region)
    }

    fun selectBucket(index: Int) {
        choices.value = choices.value.copy(selectedBucketIndex = index)
    }

    fun selectMetric(metric: BodyMetric) {
        choices.value = choices.value.copy(preferredMetric = metric)
    }

    fun openMeasurementSheet() {
        choices.value = choices.value.copy(showMeasurementSheet = true)
    }

    fun dismissMeasurementSheet() {
        choices.value = choices.value.copy(showMeasurementSheet = false)
    }

    fun saveMeasurement(values: MeasurementValues) {
        dismissMeasurementSheet()
        if (values.isEmpty) return
        viewModelScope.launch { profileRepository.addMeasurement(values) }
    }

    class Factory(
        private val repository: ProgressRepository,
        private val profileRepository: ProfileRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = DiaryViewModel(repository, profileRepository) as T
    }
}
