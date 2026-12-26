package com.fitviet.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.local.entity.MeasurementEntity
import com.fitviet.app.data.local.entity.SettingsEntity
import com.fitviet.app.data.repository.ProfileRepository
import com.fitviet.app.domain.BodyMetric
import com.fitviet.app.domain.BodyMetricCalculator
import com.fitviet.app.domain.MeasurementValues
import com.fitviet.app.domain.MetricPoint
import com.fitviet.app.domain.MetricReading
import com.fitviet.app.domain.WeightHistoryRange
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    val settings: SettingsEntity = SettingsEntity(),
    val latestMeasurement: MeasurementEntity? = null,
    val measurementHistory: List<MeasurementEntity> = emptyList(),
    /** P1-9 — latest reading of every metric ever measured, with its change. */
    val latestReadings: List<MetricReading> = emptyList(),
    /** Metrics with at least one reading (chart chips). */
    val availableMetrics: List<BodyMetric> = emptyList(),
    /** The metric the history chart shows. */
    val chartMetric: BodyMetric = BodyMetric.WEIGHT,
    val showUpdateSheet: Boolean = false,
    /** Non-null while `showUpdateSheet` is showing an existing entry for correction rather than a
     * new check-in. */
    val editingMeasurement: MeasurementEntity? = null,
    val showHistorySheet: Boolean = false,
    val weightHistoryRange: WeightHistoryRange = WeightHistoryRange.THIRTY_DAYS,
    val chartPoints: List<MetricPoint> = emptyList(),
    /** How many distinct days have a reading of [chartMetric] at all, regardless of the selected
     * range — lets the chart card tell "not enough check-ins yet" apart from "enough check-ins, just
     * none inside this range". */
    val chartMetricDayCount: Int = 0,
    /** Whole weeks since onboarding was completed — the header's "N tuần đồng hành". Null when the
     * completion day was never recorded (the header then simply omits the tenure part). */
    val weeksWithApp: Int? = null,
    /** False only for the placeholder state before the first real read — the screen renders its
     * data-driven cards only once this is true, so a user with a saved name/measurements never sees
     * the fallback name or the "no measurements yet" empty state flash on open. */
    val isLoaded: Boolean = false,
)

/**
 * Whole weeks elapsed between the day onboarding was completed and [todayEpochDay]. 0 for the
 * first 7 days ("Tuần đầu tiên"), and also for a completion day that is somehow in the future
 * (clock moved back) rather than a negative count. Null when [onboardingCompletedAtEpochDay] is
 * null, i.e. unknown — never guessed.
 */
fun weeksSinceOnboarding(onboardingCompletedAtEpochDay: Long?, todayEpochDay: Long): Int? {
    if (onboardingCompletedAtEpochDay == null) return null
    val days = (todayEpochDay - onboardingCompletedAtEpochDay).coerceAtLeast(0L)
    return (days / 7L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
}

private data class SheetState(
    val showUpdate: Boolean = false,
    val editing: MeasurementEntity? = null,
    val showHistory: Boolean = false,
)

class ProfileViewModel(private val repository: ProfileRepository) : ViewModel() {
    private val sheets = MutableStateFlow(SheetState())
    private val weightHistoryRange = MutableStateFlow(WeightHistoryRange.THIRTY_DAYS)
    private val preferredMetric = MutableStateFlow<BodyMetric?>(null)

    val uiState: StateFlow<ProfileUiState> = combine(
        repository.observe(), sheets, weightHistoryRange, preferredMetric,
    ) { data, sheet, range, preferred ->
        val history = data.measurementHistory
        val metric = BodyMetricCalculator.selectMetric(history, preferred)
        val since = when (range) {
            WeightHistoryRange.THIRTY_DAYS -> data.today.minusDays(29)
            WeightHistoryRange.THREE_MONTHS -> data.today.minusMonths(3)
            WeightHistoryRange.ALL_TIME -> null
        }
        ProfileUiState(
            settings = data.settings,
            latestMeasurement = data.latestMeasurement,
            measurementHistory = history,
            latestReadings = BodyMetricCalculator.latestReadings(history),
            availableMetrics = BodyMetricCalculator.availableMetrics(history),
            chartMetric = metric,
            showUpdateSheet = sheet.showUpdate,
            editingMeasurement = sheet.editing,
            showHistorySheet = sheet.showHistory,
            weightHistoryRange = range,
            chartPoints = BodyMetricCalculator.points(history, metric, since),
            chartMetricDayCount = BodyMetricCalculator.points(history, metric, null).size,
            weeksWithApp = weeksSinceOnboarding(data.settings.onboardingCompletedAtEpochDay, data.today.toEpochDay()),
            isLoaded = true,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    fun selectChartMetric(metric: BodyMetric) { preferredMetric.value = metric }

    fun selectWeightHistoryRange(range: WeightHistoryRange) { weightHistoryRange.value = range }

    fun toggleDonated() = viewModelScope.launch { repository.toggleDonated() }

    fun openUpdateSheet() {
        sheets.value = SheetState(showUpdate = true)
    }

    fun openEditSheet(measurement: MeasurementEntity) {
        sheets.value = SheetState(showUpdate = true, editing = measurement)
    }

    fun dismissUpdateSheet() {
        sheets.value = SheetState()
    }

    fun openHistorySheet() {
        sheets.value = SheetState(showHistory = true)
    }

    fun dismissHistorySheet() {
        sheets.value = SheetState()
    }

    /** [onSaved] runs after the write committed (Home's weight check-in confirms with a snackbar). */
    fun saveMeasurement(values: MeasurementValues, onSaved: () -> Unit = {}) {
        val editing = sheets.value.editing
        // A brand-new check-in with every field blank is not a measurement (the sheet already keeps
        // its Save button disabled then); an EDIT that clears every field is the user's call.
        if (editing == null && values.isEmpty) {
            dismissUpdateSheet()
            return
        }
        viewModelScope.launch {
            if (editing != null) repository.updateMeasurement(editing.id, values) else repository.addMeasurement(values)
            sheets.value = SheetState()
            onSaved()
        }
    }

    fun deleteMeasurement(id: Long) = viewModelScope.launch { repository.deleteMeasurement(id) }

    class Factory(private val repository: ProfileRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ProfileViewModel(repository) as T
    }
}
