package com.fitviet.app.health

import android.util.Log
import com.fitviet.app.data.local.entity.MeasurementEntity
import com.fitviet.app.data.local.entity.WorkoutSessionEntity
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Result of one sync attempt, for the settings screen and tests. */
enum class SyncOutcome { DISABLED, UNAVAILABLE, NO_PERMISSION, NOTHING_TO_DO, WRITTEN, FAILED }

/**
 * The hook FitViet's data layer calls to mirror finished workouts and weights into Health Connect
 * (P1-10). Every call is a no-op unless the user turned the feature on *and* granted the write
 * permissions; failures are logged and swallowed, so Health Connect can never break saving a
 * workout or a measurement.
 */
interface HealthSync {
    /** Writes finished sessions changed since the last run. [sessions]: any list of rows (e.g. all
     * completed sessions); filtering is done here. */
    suspend fun syncSessions(sessions: List<WorkoutSessionEntity>): SyncOutcome

    /** Writes weights of check-ins changed since the last run. */
    suspend fun syncMeasurements(measurements: List<MeasurementEntity>): SyncOutcome

    /** A check-in was deleted in FitViet: remove the weight FitViet wrote for it. */
    suspend fun onMeasurementDeleted(uuid: String)

    object Disabled : HealthSync {
        override suspend fun syncSessions(sessions: List<WorkoutSessionEntity>) = SyncOutcome.DISABLED
        override suspend fun syncMeasurements(measurements: List<MeasurementEntity>) = SyncOutcome.DISABLED
        override suspend fun onMeasurementDeleted(uuid: String) = Unit
    }
}

class HealthConnectSync(
    private val gateway: HealthConnectGateway,
    private val state: HealthSyncState,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
    private val logWarning: (String, Throwable) -> Unit = { message, e -> Log.w(TAG, message, e) },
) : HealthSync {
    private val mutex = Mutex()

    override suspend fun syncSessions(sessions: List<WorkoutSessionEntity>): SyncOutcome = mutex.withLock {
        runGuarded {
            val watermark = state.sessionWatermark
            val pending = pendingSessions(sessions, watermark)
            if (pending.isEmpty()) return@runGuarded SyncOutcome.NOTHING_TO_DO
            val zoneId = zone()
            gateway.insert(pending.mapNotNull { HealthRecordMapper.toExerciseSession(it, zoneId) })
            state.sessionWatermark = maxOf(watermark, pending.maxOf { it.updatedAt })
            SyncOutcome.WRITTEN
        }
    }

    override suspend fun syncMeasurements(measurements: List<MeasurementEntity>): SyncOutcome = mutex.withLock {
        runGuarded {
            val watermark = state.measurementWatermark
            val changed = measurements.filter { it.updatedAt > watermark && it.deletedAt == null }
            if (changed.isEmpty()) return@runGuarded SyncOutcome.NOTHING_TO_DO
            val zoneId = zone()
            val records = changed.mapNotNull { HealthRecordMapper.toWeight(it, zoneId) }
            gateway.insert(records)
            // A check-in whose weight was cleared by an edit: drop the weight written earlier.
            val cleared = changed.filter { it.weightKg == null }.map { it.uuid }
            if (cleared.isNotEmpty()) gateway.deleteWeights(cleared)
            state.measurementWatermark = maxOf(watermark, changed.maxOf { it.updatedAt })
            if (records.isEmpty() && cleared.isEmpty()) SyncOutcome.NOTHING_TO_DO else SyncOutcome.WRITTEN
        }
    }

    override suspend fun onMeasurementDeleted(uuid: String) {
        mutex.withLock { runGuarded { gateway.deleteWeights(listOf(uuid)); SyncOutcome.WRITTEN } }
    }

    /** Checks switch, availability and permissions, then runs [block]; never throws (except cancellation). */
    private suspend fun runGuarded(block: suspend () -> SyncOutcome): SyncOutcome {
        if (!state.enabled.value) return SyncOutcome.DISABLED
        return try {
            if (gateway.availability() != HealthConnectAvailability.AVAILABLE) return SyncOutcome.UNAVAILABLE
            if (!gateway.grantedPermissions().containsAll(HealthPermissions.REQUIRED_FOR_SYNC)) return SyncOutcome.NO_PERMISSION
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // SecurityException when permissions were revoked between the check and the call,
            // RemoteException/IllegalStateException when the HC service is unavailable or rate-limits.
            logWarning("Health Connect sync failed", e)
            SyncOutcome.FAILED
        }
    }

    companion object {
        private const val TAG = "HealthConnectSync"

        /** How far back the first sync after turning the switch on reaches (by last change). */
        const val BACKFILL_MILLIS = 30L * 24 * 60 * 60 * 1000

        /** Finished, live sessions changed after [watermark]. */
        fun pendingSessions(sessions: List<WorkoutSessionEntity>, watermark: Long): List<WorkoutSessionEntity> =
            sessions.filter { it.completedAt != null && it.deletedAt == null && it.updatedAt > watermark }
    }
}
