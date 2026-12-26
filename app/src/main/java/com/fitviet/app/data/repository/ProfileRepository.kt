package com.fitviet.app.data.repository

import com.fitviet.app.data.local.dao.MeasurementDao
import com.fitviet.app.data.local.dao.SettingsDao
import com.fitviet.app.data.local.entity.MeasurementEntity
import com.fitviet.app.data.local.entity.SettingsEntity
import com.fitviet.app.data.preferences.WeightGainStore
import com.fitviet.app.domain.ActivityLevel
import com.fitviet.app.health.HealthSync
import com.fitviet.app.domain.BiologicalSex
import com.fitviet.app.domain.BodyProfile
import com.fitviet.app.domain.BodyProfileForm
import com.fitviet.app.domain.MeasurementValues
import com.fitviet.app.domain.NutritionGoal
import com.fitviet.app.domain.NutritionTargetsCalculator
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class ProfileData(
    val settings: SettingsEntity,
    val latestMeasurement: MeasurementEntity?,
    val previousMeasurement: MeasurementEntity?,
    // Newest-first, same order as MeasurementDao.observeAll() — full history for the 1i weight
    // chart (see WeightHistoryCalculator), not just the latest/previous pair above.
    val measurementHistory: List<MeasurementEntity>,
    // Re-derived at each local midnight (see dayTicker) so the weight chart's 30-day/3-month
    // windows don't silently go stale if Profile stays open/subscribed across a day change.
    val today: LocalDate,
)

class ProfileRepository(
    private val settingsDao: SettingsDao,
    private val measurementDao: MeasurementDao,
    /** P1-10 — told about deleted check-ins; writes are mirrored by HealthConnectManager. */
    private val healthSync: HealthSync = HealthSync.Disabled,
    /** W1-F — "Tăng cân" chooses a larger surplus on top of the stored BULK goal. */
    private val weightGainStore: WeightGainStore = WeightGainStore.InMemory(),
) {
    /** W1-F — true when the user's goal is "Tăng cân": BULK with the larger surplus. */
    suspend fun isWeightGainGoal(): Boolean =
        weightGainStore.weightGain && NutritionGoal.fromStored(getSettings().selectedGoal) == NutritionGoal.BULK

    /** W1-F — onboarding's goal card: "Tăng cân" on, every other goal off. */
    fun setWeightGain(enabled: Boolean) {
        weightGainStore.weightGain = enabled
    }

    fun observe(): Flow<ProfileData> = combine(
        settingsDao.observe(),
        measurementDao.observeAll(),
        dayTicker(ZoneId.systemDefault()),
    ) { settings, measurements, today ->
        ProfileData(
            settings = settings ?: SettingsEntity(),
            // observeAll() orders newest-first (see MeasurementDao), so index 0/1 are latest/previous.
            latestMeasurement = measurements.getOrNull(0),
            previousMeasurement = measurements.getOrNull(1),
            measurementHistory = measurements,
            today = today,
        )
    }

    suspend fun cycleLanguage() = updateSettings { it.copy(languageIsEnglish = !it.languageIsEnglish) }

    suspend fun cycleUnits() = updateSettings { it.copy(useImperialUnits = !it.useImperialUnits) }

    suspend fun toggleDonated() = updateSettings { it.copy(hasDonated = !it.hasDonated) }

    /** Schema v24 — the rest countdown between sets, chosen in Settings. Clamped here, at the
     * single write site, so no caller can persist a value the workout timer can't sensibly run. */
    suspend fun setRestSeconds(seconds: Int) = updateSettings {
        it.copy(restSeconds = seconds.coerceIn(SettingsEntity.MIN_REST_SECONDS, SettingsEntity.MAX_REST_SECONDS))
    }

    suspend fun setAscendingSets(ascending: Boolean) = updateSettings { it.copy(ascendingSets = ascending) }

    /** One-shot read for [com.fitviet.app.ui.profile.ProfileEditViewModel]'s initial draft — that
     * screen holds local edits the user can discard by navigating back, so it deliberately does
     * NOT stay subscribed to [observe]'s continuous [SettingsEntity] `Flow` (a mid-edit emission
     * would silently overwrite whatever the user was typing). */
    suspend fun getSettings(): SettingsEntity = settingsDao.get() ?: SettingsEntity()

    /** Feature #1 (Gate 35). [displayName] is assumed already validated/trimmed by the caller. */
    suspend fun updateProfile(displayName: String, avatarId: Int) =
        updateSettings { it.copy(displayName = displayName, avatarId = avatarId) }

    /** Saves a new check-in (P1-9: all seven metrics) for [epochDay], today by default. */
    suspend fun addMeasurement(values: MeasurementValues, epochDay: Long = LocalDate.now().toEpochDay()) {
        measurementDao.insert(values.applyTo(MeasurementEntity(epochDay = epochDay)))
        recomputeNutritionTargets()
    }

    /** P0-4 — saves the body profile from the Nutrition tab's sheet (or Profile's entry point) and
     * the daily targets computed from it. The goal is the app-wide [SettingsEntity.selectedGoal].
     * A weight that differs from the latest measurement is recorded as today's measurement, so the
     * weight history and the targets agree. */
    suspend fun saveBodyProfile(profile: BodyProfile) {
        val weightKg = profile.weightKg
        val latest = measurementDao.getLatestTwo().firstOrNull()
        if (latest?.weightKg != weightKg) {
            val today = LocalDate.now().toEpochDay()
            if (latest != null && latest.epochDay == today) {
                measurementDao.update(latest.copy(weightKg = weightKg))
            } else {
                measurementDao.insert(MeasurementEntity(epochDay = today, weightKg = weightKg))
            }
        }
        // Picking another goal in the body-profile sheet ends "Tăng cân"; keeping BULK keeps it.
        if (profile.goal != NutritionGoal.BULK) weightGainStore.weightGain = false
        val targets = NutritionTargetsCalculator.targetsFor(profile, LocalDate.now().year, weightGainStore.weightGain)
        updateSettings {
            it.copy(
                bodySex = profile.sex.name,
                birthYear = profile.birthYear,
                heightCm = profile.heightCm,
                activityLevel = profile.activityLevel.name,
                selectedGoal = profile.goal.name,
                targetKcal = targets.kcal,
                targetProteinG = targets.proteinG,
                targetCarbG = targets.carbG,
                targetFatG = targets.fatG,
                bodyProfilePrompted = true,
            )
        }
    }

    /** P0-4 — the Nutrition tab offered the body-profile sheet and the user skipped it: don't
     * offer it automatically again (it stays reachable from Profile). */
    suspend fun markBodyProfilePrompted() = updateSettings { it.copy(bodyProfilePrompted = true) }

    /** P0-4 — the body-profile sheet's starting values: what is stored, plus the latest weight. */
    suspend fun getBodyProfileForm(): BodyProfileForm {
        val settings = getSettings()
        return BodyProfileForm.from(
            sex = BiologicalSex.fromStored(settings.bodySex),
            birthYear = settings.birthYear,
            heightCm = settings.heightCm,
            weightKg = measurementDao.getLatestTwo().firstOrNull { it.weightKg != null }?.weightKg,
            activityLevel = ActivityLevel.fromStored(settings.activityLevel),
            goal = NutritionGoal.fromStored(settings.selectedGoal),
            weightGain = weightGainStore.weightGain,
        )
    }

    /** Recomputes the stored targets after the latest weight changed. Only for a complete body
     * profile; without one (or without any weight) the stored values are left as they are. */
    private suspend fun recomputeNutritionTargets() {
        val settings = settingsDao.get() ?: return
        val weightKg = measurementDao.getLatestTwo().firstOrNull { it.weightKg != null }?.weightKg ?: return
        val profile = settings.bodyProfile(weightKg) ?: return
        val targets = NutritionTargetsCalculator.targetsFor(profile, LocalDate.now().year, weightGainStore.weightGain)
        settingsDao.upsert(
            settings.copy(
                targetKcal = targets.kcal,
                targetProteinG = targets.proteinG,
                targetCarbG = targets.carbG,
                targetFatG = targets.fatG,
            ),
        )
    }

    /** Corrects an existing check-in's values in place. The row is updated from its stored copy, so
     * its `uuid` (sync and Health Connect identity) and `epochDay` stay as they are — editing fixes a
     * mistaken measurement, not when it was taken. */
    suspend fun updateMeasurement(id: Long, values: MeasurementValues) {
        val existing = measurementDao.getById(id) ?: return
        measurementDao.update(values.applyTo(existing).copy(updatedAt = System.currentTimeMillis()))
        recomputeNutritionTargets()
    }

    suspend fun deleteMeasurement(id: Long) {
        val existing = measurementDao.getById(id)
        measurementDao.softDeleteById(id, System.currentTimeMillis())
        recomputeNutritionTargets()
        if (existing != null) healthSync.onMeasurementDeleted(existing.uuid)
    }

    /** After weights were added from outside this repository (Health Connect import). */
    suspend fun refreshNutritionTargets() = recomputeNutritionTargets()

    private suspend fun updateSettings(transform: (SettingsEntity) -> SettingsEntity) {
        val current = settingsDao.get() ?: SettingsEntity()
        settingsDao.upsert(transform(current))
    }
}

/** P0-4 — the stored body profile with [weightKg], or null while any part of it is missing. */
fun SettingsEntity.bodyProfile(weightKg: Double): BodyProfile? {
    val sex = BiologicalSex.fromStored(bodySex) ?: return null
    val activity = ActivityLevel.fromStored(activityLevel) ?: return null
    return BodyProfile(
        sex = sex,
        birthYear = birthYear ?: return null,
        heightCm = heightCm ?: return null,
        weightKg = weightKg,
        activityLevel = activity,
        goal = NutritionGoal.fromStored(selectedGoal),
    )
}
