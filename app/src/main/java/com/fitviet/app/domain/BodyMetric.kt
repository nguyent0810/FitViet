package com.fitviet.app.domain

import com.fitviet.app.data.local.entity.MeasurementEntity
import java.time.LocalDate

/** The body measurements a check-in can hold (P1-9). Order = display order. */
enum class BodyMetric(val unit: BodyMetricUnit) {
    WEIGHT(BodyMetricUnit.KG),
    BODY_FAT(BodyMetricUnit.PERCENT),
    CHEST(BodyMetricUnit.CM),
    WAIST(BodyMetricUnit.CM),
    HIPS(BodyMetricUnit.CM),
    THIGH(BodyMetricUnit.CM),
    ARM(BodyMetricUnit.CM),
    ;

    fun valueOf(measurement: MeasurementEntity): Double? = when (this) {
        WEIGHT -> measurement.weightKg
        BODY_FAT -> measurement.bodyFatPercent
        CHEST -> measurement.chestCm
        WAIST -> measurement.waistCm
        HIPS -> measurement.hipsCm
        THIGH -> measurement.thighCm
        ARM -> measurement.armCm
    }

    /** Accepted input range: anything outside is a typo (e.g. 720 kg), not a measurement. */
    val validRange: ClosedFloatingPointRange<Double>
        get() = when (this) {
            WEIGHT -> 20.0..400.0
            BODY_FAT -> 2.0..75.0
            else -> 10.0..250.0
        }
}

enum class BodyMetricUnit { KG, CM, PERCENT }

/** A chartable reading of one metric. */
data class MetricPoint(val date: LocalDate, val value: Double)

/** Latest reading of one metric and its change since the previous reading *of that metric* (not
 * merely the previous check-in, which may not have measured it). */
data class MetricReading(val metric: BodyMetric, val value: Double, val date: LocalDate, val change: Double?)

/** A full set of metric values for one check-in, as entered in the update sheet. */
data class MeasurementValues(
    val weightKg: Double? = null,
    val bodyFatPercent: Double? = null,
    val chestCm: Double? = null,
    val waistCm: Double? = null,
    val hipsCm: Double? = null,
    val thighCm: Double? = null,
    val armCm: Double? = null,
) {
    val isEmpty: Boolean
        get() = listOf(weightKg, bodyFatPercent, chestCm, waistCm, hipsCm, thighCm, armCm).all { it == null }

    operator fun get(metric: BodyMetric): Double? = when (metric) {
        BodyMetric.WEIGHT -> weightKg
        BodyMetric.BODY_FAT -> bodyFatPercent
        BodyMetric.CHEST -> chestCm
        BodyMetric.WAIST -> waistCm
        BodyMetric.HIPS -> hipsCm
        BodyMetric.THIGH -> thighCm
        BodyMetric.ARM -> armCm
    }

    /** Metrics whose value is outside [BodyMetric.validRange]. */
    fun invalidMetrics(): List<BodyMetric> = BodyMetric.entries.filter { metric ->
        val value = get(metric)
        value != null && value !in metric.validRange
    }

    fun applyTo(entity: MeasurementEntity): MeasurementEntity = entity.copy(
        weightKg = weightKg,
        bodyFatPercent = bodyFatPercent,
        chestCm = chestCm,
        waistCm = waistCm,
        hipsCm = hipsCm,
        thighCm = thighCm,
        armCm = armCm,
    )

    companion object {
        fun of(entity: MeasurementEntity?): MeasurementValues = if (entity == null) {
            MeasurementValues()
        } else {
            MeasurementValues(
                weightKg = entity.weightKg,
                bodyFatPercent = entity.bodyFatPercent,
                chestCm = entity.chestCm,
                waistCm = entity.waistCm,
                hipsCm = entity.hipsCm,
                thighCm = entity.thighCm,
                armCm = entity.armCm,
            )
        }
    }
}

/** Pure helpers over the newest-first measurement list (`MeasurementDao.observeAll` order). */
object BodyMetricCalculator {
    /**
     * Ascending chart points for [metric] from [since] on (null = all time). One point per day: the
     * newest check-in of that day wins, as in [WeightHistoryCalculator].
     */
    fun points(measurements: List<MeasurementEntity>, metric: BodyMetric, since: LocalDate?): List<MetricPoint> {
        val sinceDay = since?.toEpochDay()
        val seenDays = HashSet<Long>()
        return measurements.asSequence()
            .filter { metric.valueOf(it) != null }
            .filter { sinceDay == null || it.epochDay >= sinceDay }
            .filter { seenDays.add(it.epochDay) }
            .map { MetricPoint(LocalDate.ofEpochDay(it.epochDay), metric.valueOf(it)!!) }
            .toList()
            .sortedBy { it.date }
    }

    /** Metrics with at least one reading, in [BodyMetric] order. */
    fun availableMetrics(measurements: List<MeasurementEntity>): List<BodyMetric> =
        BodyMetric.entries.filter { metric -> measurements.any { metric.valueOf(it) != null } }

    /**
     * The metric a chart should show: [preferred] when it has readings, else the first metric with at
     * least two reading days (a line needs two), else the first metric with any reading, else WEIGHT.
     */
    fun selectMetric(measurements: List<MeasurementEntity>, preferred: BodyMetric?): BodyMetric {
        val available = availableMetrics(measurements)
        if (preferred != null && preferred in available) return preferred
        return available.firstOrNull { points(measurements, it, null).size >= 2 }
            ?: available.firstOrNull()
            ?: BodyMetric.WEIGHT
    }

    /** Latest reading per metric (metrics never measured are left out), with change vs. the previous
     * day that measured the same metric. */
    fun latestReadings(measurements: List<MeasurementEntity>): List<MetricReading> =
        BodyMetric.entries.mapNotNull { metric ->
            val readings = points(measurements, metric, null)
            val last = readings.lastOrNull() ?: return@mapNotNull null
            val previous = readings.getOrNull(readings.size - 2)
            MetricReading(metric, last.value, last.date, previous?.let { last.value - it.value })
        }
}
