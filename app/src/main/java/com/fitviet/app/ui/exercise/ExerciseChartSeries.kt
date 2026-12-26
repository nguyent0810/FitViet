package com.fitviet.app.ui.exercise

/**
 * W3-A — keeps the exercise "Tiến bộ" chart readable for a long history: a year of sessions drawn
 * as 160+ dots is a smear. Consecutive points are grouped into at most [maxPoints] equal buckets and
 * each bucket keeps its best value, so the shape of the trend and the record itself (always the
 * best of its bucket) stay on the chart. Short histories pass through unchanged.
 */
internal object ExerciseChartSeries {
    const val MAX_POINTS = 30

    fun bucketBest(values: List<Double>, maxPoints: Int = MAX_POINTS): List<Double> {
        require(maxPoints >= 2)
        if (values.size <= maxPoints) return values
        return (0 until maxPoints).map { bucket ->
            val from = bucket * values.size / maxPoints
            val to = ((bucket + 1) * values.size / maxPoints).coerceAtLeast(from + 1)
            values.subList(from, to).max()
        }
    }

    /** Index of the best value (the first one on a tie), or null for an empty series. */
    fun bestIndex(values: List<Double>): Int? = values.indices.maxByOrNull { values[it] }
}
