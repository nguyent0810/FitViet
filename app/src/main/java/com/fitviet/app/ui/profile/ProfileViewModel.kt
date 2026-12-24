package com.fitviet.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.local.entity.MeasurementEntity
import com.fitviet.app.data.local.entity.SettingsEntity
import com.fitviet.app.data.repository.ProfileRepository
import com.fitviet.app.domain.MeasurementDeltaCalculator
import com.fitviet.app.domain.MeasurementDeltas
import com.fitviet.app.domain.WeightHistoryCalculator
import com.fitviet.app.domain.WeightHistoryRange
import com.fitviet.app.domain.WeightPoint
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
    val deltas: MeasurementDeltas = MeasurementDeltas(null, null, null, null),
    val showUpdateSheet: Boolean = false,
    /** Non-null while `showUpdateSheet` is showing an existing entry for correction rather than a
     * new check-in. */
    val editingMeasurement: MeasurementEntity? = null,
    val showHistorySheet: Boolean = false,
    val weightHistoryRange: WeightHistoryRange = WeightHistoryRange.THIRTY_DAYS,
    val weightHistoryPoints: List<WeightPoint> = emptyList(),
    /** How many distinct days have a weight reading at all, regardless of the selected range —
     * lets the chart card tell "not enough check-ins yet" apart from "enough check-ins, just none
     * inside this range". */
    val weightCheckInDayCount: Int = 0,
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

class ProfileViewModel(private val repository: ProfileRepository) : ViewModel() {
    private val showUpdateSheet = MutableStateFlow(false)
    private val editingMeasurement = MutableStateFlow<MeasurementEntity?>(null)
    private val showHistorySheet = MutableStateFlow(false)
    private val weightHistoryRange = MutableStateFlow(WeightHistoryRange.THIRTY_DAYS)

    val uiState: StateFlow<ProfileUiState> = combine(
        repository.observe(), showUpdateSheet, weightHistoryRange, editingMeasurement, showHistorySheet,
    ) { data, showSheet, range, editing, showHistory ->
        ProfileUiState(
            settings = data.settings,
            latestMeasurement = data.latestMeasurement,
            measurementHistory = data.measurementHistory,
            deltas = MeasurementDeltaCalculator.compute(data.latestMeasurement, data.previousMeasurement),
            showUpdateSheet = showSheet,
            editingMeasurement = editing,
            showHistorySheet = showHistory,
            weightHistoryRange = range,
            weightHistoryPoints = WeightHistoryCalculator.points(data.measurementHistory, range, data.today),
            weightCheckInDayCount = WeightHistoryCalculator.points(data.measurementHistory, WeightHistoryRange.ALL_TIME, data.today).size,
            weeksWithApp = weeksSinceOnboarding(data.settings.onboardingCompletedAtEpochDay, data.today.toEpochDay()),
            isLoaded = true,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    fun selectWeightHistoryRange(range: WeightHistoryRange) { weightHistoryRange.value = range }

    fun toggleDonated() = viewModelScope.launch { repository.toggleDonated() }

    fun openUpdateSheet() {
        editingMeasurement.value = null
        showUpdateSheet.value = true
    }

    fun openEditSheet(measurement: MeasurementEntity) {
        editingMeasurement.value = measurement
        showUpdateSheet.value = true
        showHistorySheet.value = false
    }

    fun dismissUpdateSheet() {
        showUpdateSheet.value = false
        editingMeasurement.value = null
    }

    fun openHistorySheet() {
        showHistorySheet.value = true
    }

    fun dismissHistorySheet() {
        showHistorySheet.value = false
    }

    fun saveMeasurement(weightKg: Double?, chestCm: Double?, waistCm: Double?, armCm: Double?) {
        val editing = editingMeasurement.value
        // A brand-new check-in with every field blank is not a measurement — saving it would turn
        // the card's honest empty state into four "–" tiles and add a meaningless history row.
        // Treated as a plain dismiss. (An EDIT that clears every field is left alone: that is the
        // user changing an existing row, and deleting it has its own explicit action.)
        if (editing == null && weightKg == null && chestCm == null && waistCm == null && armCm == null) {
            dismissUpdateSheet()
            return
        }
        viewModelScope.launch {
            if (editing != null) {
                repository.updateMeasurement(editing.id, editing.epochDay, weightKg, chestCm, waistCm, armCm)
            } else {
                repository.addMeasurement(weightKg, chestCm, waistCm, armCm)
            }
            showUpdateSheet.value = false
            editingMeasurement.value = null
        }
    }

    fun deleteMeasurement(id: Long) = viewModelScope.launch { repository.deleteMeasurement(id) }

    class Factory(private val repository: ProfileRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ProfileViewModel(repository) as T
    }
}
