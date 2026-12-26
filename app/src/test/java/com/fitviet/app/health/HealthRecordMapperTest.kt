package com.fitviet.app.health

import androidx.health.connect.client.records.ExerciseSessionRecord
import com.fitviet.app.data.local.entity.MeasurementEntity
import com.fitviet.app.data.local.entity.WorkoutSessionEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HealthRecordMapperTest {
    private val zone: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")
    private val start = Instant.parse("2026-12-24T11:00:00Z").toEpochMilli()

    private fun session(
        durationSeconds: Int = 3600,
        completedAt: Long? = start + 4_000_000,
        deletedAt: Long? = null,
    ) = WorkoutSessionEntity(
        id = 1,
        dayLabel = "Push A",
        startedAt = start,
        completedAt = completedAt,
        durationSeconds = durationSeconds,
        uuid = "session-uuid",
        updatedAt = 777L,
        notes = "felt strong",
        deletedAt = deletedAt,
    )

    @Test
    fun `finished session becomes a strength-training record with stable client id`() {
        val record = HealthRecordMapper.toExerciseSession(session(), zone)!!
        assertEquals(ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING, record.exerciseType)
        assertEquals(Instant.ofEpochMilli(start), record.startTime)
        assertEquals(Instant.ofEpochMilli(start).plusSeconds(3600), record.endTime)
        assertEquals(ZoneOffset.ofHours(7), record.startZoneOffset)
        assertEquals("Push A", record.title)
        assertEquals("felt strong", record.notes)
        assertEquals("session-uuid", record.metadata.clientRecordId)
        assertEquals(777L, record.metadata.clientRecordVersion)
    }

    @Test
    fun `without a duration the end is completedAt, and a zero-length session gets a minimum`() {
        val byCompletion = HealthRecordMapper.toExerciseSession(session(durationSeconds = 0), zone)!!
        assertEquals(Instant.ofEpochMilli(start + 4_000_000), byCompletion.endTime)
        // Stale sessions closed automatically: completedAt == startedAt.
        val instant = HealthRecordMapper.toExerciseSession(session(durationSeconds = 0, completedAt = start), zone)!!
        assertEquals(Instant.ofEpochMilli(start).plusSeconds(60), instant.endTime)
    }

    @Test
    fun `unfinished or deleted sessions are not written`() {
        assertNull(HealthRecordMapper.toExerciseSession(session(completedAt = null), zone))
        assertNull(HealthRecordMapper.toExerciseSession(session(deletedAt = 5L), zone))
    }

    @Test
    fun `a weight check-in becomes a weight record at local noon`() {
        val day = LocalDate.of(2026, 12, 20)
        val record = HealthRecordMapper.toWeight(
            MeasurementEntity(epochDay = day.toEpochDay(), weightKg = 72.5, uuid = "m-uuid", updatedAt = 9L),
            zone,
        )!!
        assertEquals(72.5, record.weight.inKilograms, 0.0001)
        assertEquals(day.atTime(12, 0).atZone(zone).toInstant(), record.time)
        assertEquals("m-uuid", record.metadata.clientRecordId)
        assertEquals(9L, record.metadata.clientRecordVersion)
    }

    @Test
    fun `check-ins without a plausible weight are skipped`() {
        assertNull(HealthRecordMapper.toWeight(MeasurementEntity(epochDay = 1, chestCm = 90.0), zone))
        assertNull(HealthRecordMapper.toWeight(MeasurementEntity(epochDay = 1, weightKg = 0.0), zone))
        assertNull(HealthRecordMapper.toWeight(MeasurementEntity(epochDay = 1, weightKg = 70.0, deletedAt = 3L), zone))
    }

    @Test
    fun `imports keep the latest reading per day and skip days FitViet already has`() {
        val readings = listOf(
            HealthRecordMapper.ImportedWeight(10, 70.0),
            HealthRecordMapper.ImportedWeight(10, 70.4), // later the same day: wins
            HealthRecordMapper.ImportedWeight(11, 71.0),
            HealthRecordMapper.ImportedWeight(12, 71.5),
        )
        val result = HealthRecordMapper.weightsToImport(readings, existingWeightDays = setOf(11))
        assertEquals(listOf(10L to 70.4, 12L to 71.5), result.map { it.epochDay to it.kg })
    }
}
