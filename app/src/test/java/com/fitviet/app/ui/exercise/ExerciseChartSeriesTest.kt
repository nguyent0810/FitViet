package com.fitviet.app.ui.exercise

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExerciseChartSeriesTest {

    @Test
    fun shortHistoryIsUnchanged() {
        val values = listOf(60.0, 62.5, 61.0)
        assertEquals(values, ExerciseChartSeries.bucketBest(values))
    }

    @Test
    fun longHistoryIsCappedAndKeepsTheRecord() {
        val values = List(163) { i -> 60.0 + (i % 17) * 0.5 } + listOf(95.7) + List(20) { 70.0 }
        val chart = ExerciseChartSeries.bucketBest(values)
        assertEquals(ExerciseChartSeries.MAX_POINTS, chart.size)
        assertEquals(95.7, chart.max(), 0.0)
        assertEquals(chart.indexOf(95.7), ExerciseChartSeries.bestIndex(chart))
    }

    @Test
    fun bucketsCoverEveryPointInOrder() {
        val values = List(100) { it.toDouble() }
        val chart = ExerciseChartSeries.bucketBest(values, maxPoints = 10)
        // Rising input: each bucket's best is its last point, so the last bucket ends on the last value.
        assertEquals(listOf(9.0, 19.0, 29.0, 39.0, 49.0, 59.0, 69.0, 79.0, 89.0, 99.0), chart)
    }

    @Test
    fun bestIndexOfEmptyIsNull() {
        assertNull(ExerciseChartSeries.bestIndex(emptyList()))
        assertEquals(0, ExerciseChartSeries.bestIndex(listOf(5.0, 5.0)))
    }
}
