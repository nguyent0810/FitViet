package com.fitviet.app.health

import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.WeightRecord
import com.fitviet.app.data.local.entity.MeasurementEntity
import com.fitviet.app.data.local.entity.WorkoutSessionEntity
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthConnectSyncTest {
    private class FakeGateway(
        var availability: HealthConnectAvailability = HealthConnectAvailability.AVAILABLE,
        var granted: Set<String> = HealthPermissions.REQUESTED,
        var failInsert: Boolean = false,
    ) : HealthConnectGateway {
        var calls = 0
        val inserted = mutableListOf<Record>()
        val deletedWeights = mutableListOf<String>()
        override fun availability(): HealthConnectAvailability { calls++; return availability }
        override suspend fun grantedPermissions(): Set<String> { calls++; return granted }
        override suspend fun insert(records: List<Record>) {
            calls++
            if (failInsert) throw SecurityException("revoked")
            inserted += records
        }
        override suspend fun deleteWeights(clientRecordIds: List<String>) { calls++; deletedWeights += clientRecordIds }
        override suspend fun readWeights(since: Instant, until: Instant): List<WeightRecord> = emptyList()
    }

    private class FakeState(on: Boolean) : HealthSyncState {
        private val flow = MutableStateFlow(on)
        override val enabled: StateFlow<Boolean> = flow
        override fun setEnabled(enabled: Boolean) { flow.value = enabled }
        override var sessionWatermark: Long = 0L
        override var measurementWatermark: Long = 0L
        override fun clear() { flow.value = false; sessionWatermark = 0; measurementWatermark = 0 }
    }

    private fun session(id: Long, updatedAt: Long, completed: Boolean = true) = WorkoutSessionEntity(
        id = id,
        dayLabel = "Day $id",
        startedAt = 1_000_000L * id,
        completedAt = if (completed) 1_000_000L * id + 3_600_000 else null,
        durationSeconds = 3600,
        uuid = "s$id",
        updatedAt = updatedAt,
    )

    private fun sync(gateway: FakeGateway, state: FakeState) =
        HealthConnectSync(gateway, state, zone = { ZoneOffset.UTC }, logWarning = { _, _ -> })

    @Test
    fun `disabled is a no-op that never touches Health Connect`() = runTest {
        val gateway = FakeGateway()
        val sync = sync(gateway, FakeState(on = false))
        assertEquals(SyncOutcome.DISABLED, sync.syncSessions(listOf(session(1, 10))))
        assertEquals(SyncOutcome.DISABLED, sync.syncMeasurements(listOf(MeasurementEntity(epochDay = 1, weightKg = 70.0))))
        sync.onMeasurementDeleted("x")
        assertEquals(0, gateway.calls)
        assertEquals(SyncOutcome.DISABLED, HealthSync.Disabled.syncSessions(listOf(session(1, 10))))
    }

    @Test
    fun `missing Health Connect or permissions writes nothing`() = runTest {
        val state = FakeState(on = true)
        val notInstalled = FakeGateway(availability = HealthConnectAvailability.NOT_INSTALLED)
        assertEquals(SyncOutcome.UNAVAILABLE, sync(notInstalled, state).syncSessions(listOf(session(1, 10))))
        val revoked = FakeGateway(granted = setOf(HealthPermissions.READ_WEIGHT))
        assertEquals(SyncOutcome.NO_PERMISSION, sync(revoked, state).syncSessions(listOf(session(1, 10))))
        assertTrue(notInstalled.inserted.isEmpty() && revoked.inserted.isEmpty())
        assertEquals(0L, state.sessionWatermark)
    }

    @Test
    fun `writes finished sessions changed since the watermark, once`() = runTest {
        val gateway = FakeGateway()
        val state = FakeState(on = true).apply { sessionWatermark = 15 }
        val sync = sync(gateway, state)
        val sessions = listOf(session(1, 10), session(2, 20), session(3, 30, completed = false), session(4, 40))
        assertEquals(SyncOutcome.WRITTEN, sync.syncSessions(sessions))
        assertEquals(listOf("s2", "s4"), gateway.inserted.map { it.metadata.clientRecordId })
        assertTrue(gateway.inserted.all { it is ExerciseSessionRecord })
        assertEquals(40L, state.sessionWatermark)
        assertEquals(SyncOutcome.NOTHING_TO_DO, sync.syncSessions(sessions))
        assertEquals(2, gateway.inserted.size)
    }

    @Test
    fun `a failure is swallowed and the watermark stays put for a retry`() = runTest {
        val gateway = FakeGateway(failInsert = true)
        val state = FakeState(on = true)
        assertEquals(SyncOutcome.FAILED, sync(gateway, state).syncSessions(listOf(session(1, 10))))
        assertEquals(0L, state.sessionWatermark)
    }

    @Test
    fun `measurements write weights and remove a weight cleared by an edit`() = runTest {
        val gateway = FakeGateway()
        val state = FakeState(on = true)
        val sync = sync(gateway, state)
        val rows = listOf(
            MeasurementEntity(epochDay = 100, weightKg = 72.0, uuid = "a", updatedAt = 5),
            MeasurementEntity(epochDay = 101, chestCm = 90.0, uuid = "b", updatedAt = 6),
        )
        assertEquals(SyncOutcome.WRITTEN, sync.syncMeasurements(rows))
        assertEquals(listOf("a"), gateway.inserted.map { it.metadata.clientRecordId })
        assertEquals(listOf("b"), gateway.deletedWeights)
        assertEquals(6L, state.measurementWatermark)
        sync.onMeasurementDeleted("a")
        assertEquals(listOf("b", "a"), gateway.deletedWeights)
    }

    @Test
    fun `manager enables only with the write permissions and backfills 30 days`() {
        val state = FakeState(on = false)
        val manager = HealthConnectManager(
            gateway = FakeGateway(),
            state = state,
            sync = HealthSync.Disabled,
            workoutSessionDao = NoDao.sessions,
            measurementDao = NoDao.measurements,
            clock = { HealthConnectSync.BACKFILL_MILLIS + 1_000 },
        )
        assertFalse(manager.enable(setOf(HealthPermissions.WRITE_EXERCISE)))
        assertFalse(state.enabled.value)
        assertTrue(manager.enable(HealthPermissions.REQUIRED_FOR_SYNC))
        assertTrue(state.enabled.value)
        assertEquals(1_000L, state.sessionWatermark)
        assertEquals(1_000L, state.measurementWatermark)
        manager.disable()
        assertFalse(state.enabled.value)
        assertEquals(0L, state.sessionWatermark)
    }
}
