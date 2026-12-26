package com.fitviet.app.health

import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Mass
import com.fitviet.app.data.local.entity.MeasurementEntity
import com.fitviet.app.data.local.entity.WorkoutSessionEntity
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * FitViet rows -> Health Connect records (P1-10). Pure: no Context, no client, so it is unit tested.
 *
 * Idempotency: every record carries `clientRecordId` = the row's sync uuid and `clientRecordVersion`
 * = the row's `updatedAt`. Health Connect upserts on clientRecordId, so writing the same session
 * twice (a retry, a re-enable) never duplicates it, and an edited measurement replaces its old value.
 */
object HealthRecordMapper {
    /** Health Connect rejects sessions with end <= start; a session closed instantly gets this. */
    private const val MIN_SESSION_SECONDS = 60L

    /** Reasonable bounds Health Connect itself enforces for weight (it throws outside 0..1000 kg). */
    private val WEIGHT_RANGE_KG = 1.0..999.0

    /** Measurements are day-stamped; they are written at local noon of that day. */
    private val MEASUREMENT_TIME: LocalTime = LocalTime.NOON

    /**
     * A finished workout as a strength-training session, or null when it isn't finished. Start is
     * [WorkoutSessionEntity.startedAt]; end is `startedAt + durationSeconds` when a duration was
     * recorded, otherwise `completedAt` (stale sessions closed automatically have completedAt ==
     * startedAt, so they get a minimum length instead of being rejected).
     */
    fun toExerciseSession(session: WorkoutSessionEntity, zone: ZoneId, appTitle: String? = null): ExerciseSessionRecord? {
        val completedAt = session.completedAt ?: return null
        if (session.deletedAt != null) return null
        val start = Instant.ofEpochMilli(session.startedAt)
        val byDuration = if (session.durationSeconds > 0) start.plusSeconds(session.durationSeconds.toLong()) else null
        val rawEnd = byDuration ?: Instant.ofEpochMilli(completedAt)
        val end = if (rawEnd.isAfter(start.plusSeconds(MIN_SESSION_SECONDS - 1))) rawEnd else start.plusSeconds(MIN_SESSION_SECONDS)
        return ExerciseSessionRecord(
            startTime = start,
            startZoneOffset = zone.rules.getOffset(start),
            endTime = end,
            endZoneOffset = zone.rules.getOffset(end),
            exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING,
            title = session.dayLabel.ifBlank { appTitle },
            notes = session.notes,
            metadata = Metadata.manualEntry(clientRecordId = session.uuid, clientRecordVersion = session.updatedAt),
        )
    }

    /** The weight of a check-in, or null when it has no (plausible) weight. */
    fun toWeight(measurement: MeasurementEntity, zone: ZoneId): WeightRecord? {
        val kg = measurement.weightKg ?: return null
        if (measurement.deletedAt != null || kg !in WEIGHT_RANGE_KG) return null
        val time = LocalDate.ofEpochDay(measurement.epochDay).atTime(MEASUREMENT_TIME).atZone(zone).toInstant()
        return WeightRecord(
            time = time,
            zoneOffset = zone.rules.getOffset(time),
            weight = Mass.kilograms(kg),
            metadata = Metadata.manualEntry(clientRecordId = measurement.uuid, clientRecordVersion = measurement.updatedAt),
        )
    }

    /** A weight read from Health Connect, reduced to what an import needs. */
    data class ImportedWeight(val epochDay: Long, val kg: Double)

    fun fromWeight(record: WeightRecord, zone: ZoneId): ImportedWeight = ImportedWeight(
        epochDay = record.time.atZone(record.zoneOffset ?: zone.rules.getOffset(record.time)).toLocalDate().toEpochDay(),
        kg = record.weight.inKilograms,
    )

    /**
     * Imported weights to insert: one per day (the latest reading of that day wins, as [readings] come
     * oldest-first), skipping days that already have a weight in FitViet.
     */
    fun weightsToImport(readings: List<ImportedWeight>, existingWeightDays: Set<Long>): List<ImportedWeight> =
        readings.associateBy { it.epochDay }
            .filterKeys { it !in existingWeightDays }
            .values
            .filter { it.kg in WEIGHT_RANGE_KG }
            .sortedBy { it.epochDay }
}
