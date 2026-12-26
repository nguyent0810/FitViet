package com.fitviet.app.health

import android.util.Log
import com.fitviet.app.data.local.dao.MeasurementDao
import com.fitviet.app.data.local.dao.WorkoutSessionDao
import com.fitviet.app.data.local.entity.MeasurementEntity
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach

/** Outcome of "import weights from Health Connect". */
sealed interface WeightImportResult {
    data class Imported(val count: Int) : WeightImportResult
    data object NoPermission : WeightImportResult
    data object Failed : WeightImportResult
}

/**
 * Owns the Health Connect link for the app: the on/off switch, the background mirroring of finished
 * sessions and weights (only while on), and the optional weight import. Created once in AppContainer.
 *
 * Mirroring observes the session and measurement tables rather than being called from the workout
 * code: a session finished from any screen, a backdated log, or an edit made while Health Connect was
 * briefly unavailable all reach Health Connect the next time the table emits, and the workout flow
 * needs no knowledge of Health Connect at all. [HealthSync]'s watermarks + clientRecordId keep it
 * idempotent.
 */
class HealthConnectManager(
    val gateway: HealthConnectGateway,
    private val state: HealthSyncState,
    val sync: HealthSync,
    private val workoutSessionDao: WorkoutSessionDao,
    private val measurementDao: MeasurementDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    val enabled: StateFlow<Boolean> = state.enabled

    @OptIn(ExperimentalCoroutinesApi::class)
    fun start(scope: CoroutineScope) {
        state.enabled
            .flatMapLatest { on ->
                if (!on) {
                    emptyFlow()
                } else {
                    merge(
                        workoutSessionDao.observeCompleted().onEach { sync.syncSessions(it) },
                        measurementDao.observeAll().onEach { sync.syncMeasurements(it) },
                    )
                }
            }
            .launchIn(scope)
    }

    /** Turns mirroring on after the user granted [granted]. Returns false (and stays off) when the
     * required write permissions are missing. The first run reaches back [HealthConnectSync.BACKFILL_MILLIS]. */
    fun enable(granted: Set<String>): Boolean {
        if (!granted.containsAll(HealthPermissions.REQUIRED_FOR_SYNC)) return false
        val backfillFrom = clock() - HealthConnectSync.BACKFILL_MILLIS
        if (state.sessionWatermark == 0L) state.sessionWatermark = backfillFrom
        if (state.measurementWatermark == 0L) state.measurementWatermark = backfillFrom
        state.setEnabled(true)
        return true
    }

    /** Off: nothing more is written. Data already in Health Connect stays there (the user manages it
     * in Health Connect). */
    fun disable() = state.clear()

    /**
     * Imports weights from Health Connect for the last [days] days, one per day, skipping days that
     * already have a weight in FitViet and FitViet's own records. Needs the read permission.
     */
    suspend fun importWeights(packageName: String, days: Int = IMPORT_DAYS): WeightImportResult {
        return try {
            if (HealthPermissions.READ_WEIGHT !in gateway.grantedPermissions()) return WeightImportResult.NoPermission
            val now = Instant.ofEpochMilli(clock())
            val zone = ZoneId.systemDefault()
            val readings = gateway.readWeights(now.minusSeconds(days * 86_400L), now)
                .filter { it.metadata.dataOrigin.packageName != packageName }
                .sortedBy { it.time }
                .map { HealthRecordMapper.fromWeight(it, zone) }
            val existingDays = measurementDao.getWeightDaysSince(now.atZone(zone).toLocalDate().minusDays(days.toLong()).toEpochDay()).toSet()
            val toInsert = HealthRecordMapper.weightsToImport(readings, existingDays)
            // Imported rows must not be mirrored straight back into Health Connect as FitViet's own
            // weights (a duplicate from another origin): stamp them and move the watermark past them
            // before inserting, so the measurement observer skips them.
            val stamp = clock()
            state.measurementWatermark = maxOf(state.measurementWatermark, stamp)
            toInsert.forEach { measurementDao.insert(MeasurementEntity(epochDay = it.epochDay, weightKg = it.kg, updatedAt = stamp)) }
            WeightImportResult.Imported(toInsert.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Importing weights from Health Connect failed", e)
            WeightImportResult.Failed
        }
    }

    private companion object {
        const val TAG = "HealthConnectManager"
        const val IMPORT_DAYS = 30
    }
}
