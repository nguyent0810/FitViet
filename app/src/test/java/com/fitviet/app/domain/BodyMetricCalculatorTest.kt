package com.fitviet.app.domain

import com.fitviet.app.data.local.entity.MeasurementEntity
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BodyMetricCalculatorTest {
    private val today = LocalDate.of(2026, 12, 24)

    private fun m(id: Long, daysAgo: Long, weight: Double? = null, fat: Double? = null, hips: Double? = null, thigh: Double? = null) =
        MeasurementEntity(id = id, epochDay = today.minusDays(daysAgo).toEpochDay(), weightKg = weight, bodyFatPercent = fat, hipsCm = hips, thighCm = thigh)

    // Newest first, like MeasurementDao.observeAll().
    private val history = listOf(
        m(4, 0, weight = 72.0, hips = 95.0),
        m(3, 0, weight = 99.0), // older row of the same day: loses
        m(2, 10, fat = 18.0),
        m(1, 40, weight = 74.0, fat = 19.5, thigh = 55.0),
    )

    @Test
    fun `points are ascending, one per day, newest row of a day wins`() {
        val points = BodyMetricCalculator.points(history, BodyMetric.WEIGHT, null)
        assertEquals(listOf(74.0, 72.0), points.map { it.value })
        assertEquals(today, points.last().date)
    }

    @Test
    fun `points respect the since bound inclusively`() {
        assertEquals(1, BodyMetricCalculator.points(history, BodyMetric.WEIGHT, today.minusDays(10)).size)
        assertEquals(2, BodyMetricCalculator.points(history, BodyMetric.BODY_FAT, today.minusDays(40)).size)
        assertEquals(1, BodyMetricCalculator.points(history, BodyMetric.BODY_FAT, today.minusDays(39)).size)
    }

    @Test
    fun `available metrics follow display order and skip never-measured ones`() {
        assertEquals(
            listOf(BodyMetric.WEIGHT, BodyMetric.BODY_FAT, BodyMetric.HIPS, BodyMetric.THIGH),
            BodyMetricCalculator.availableMetrics(history),
        )
    }

    @Test
    fun `metric selection honours a measured preference, else first metric with a line`() {
        assertEquals(BodyMetric.HIPS, BodyMetricCalculator.selectMetric(history, BodyMetric.HIPS))
        // Chest never measured: fall back to the first metric with two reading days.
        assertEquals(BodyMetric.WEIGHT, BodyMetricCalculator.selectMetric(history, BodyMetric.CHEST))
        val fatOnlyLine = listOf(m(2, 0, fat = 18.0, hips = 90.0), m(1, 5, fat = 19.0))
        assertEquals(BodyMetric.BODY_FAT, BodyMetricCalculator.selectMetric(fatOnlyLine, null))
        assertEquals(BodyMetric.HIPS, BodyMetricCalculator.selectMetric(listOf(m(1, 0, hips = 90.0)), null))
        assertEquals(BodyMetric.WEIGHT, BodyMetricCalculator.selectMetric(emptyList(), null))
    }

    @Test
    fun `latest readings compare with the previous reading of the same metric`() {
        val readings = BodyMetricCalculator.latestReadings(history).associateBy { it.metric }
        assertEquals(72.0, readings.getValue(BodyMetric.WEIGHT).value, 0.0)
        assertEquals(-2.0, readings.getValue(BodyMetric.WEIGHT).change!!, 0.0001)
        assertEquals(-1.5, readings.getValue(BodyMetric.BODY_FAT).change!!, 0.0001)
        assertNull(readings.getValue(BodyMetric.HIPS).change)
        assertTrue(BodyMetric.CHEST !in readings)
    }

    @Test
    fun `measurement values validate ranges and know when empty`() {
        assertTrue(MeasurementValues().isEmpty)
        val values = MeasurementValues(weightKg = 720.0, bodyFatPercent = 18.0, waistCm = 5.0)
        assertEquals(listOf(BodyMetric.WEIGHT, BodyMetric.WAIST), values.invalidMetrics())
        assertTrue(MeasurementValues(weightKg = 72.5, hipsCm = 98.0, thighCm = 56.0).invalidMetrics().isEmpty())
    }

    @Test
    fun `applying values to a row keeps its identity and date`() {
        val row = MeasurementEntity(id = 7, epochDay = 100, weightKg = 70.0, chestCm = 90.0, uuid = "keep-me")
        val edited = MeasurementValues(weightKg = 71.0, hipsCm = 95.0).applyTo(row)
        assertEquals("keep-me", edited.uuid)
        assertEquals(7L, edited.id)
        assertEquals(100L, edited.epochDay)
        assertEquals(71.0, edited.weightKg!!, 0.0)
        assertNull(edited.chestCm) // cleared in the sheet = cleared in the row
        assertEquals(95.0, edited.hipsCm!!, 0.0)
        assertEquals(MeasurementValues(weightKg = 71.0, hipsCm = 95.0), MeasurementValues.of(edited))
    }
}
