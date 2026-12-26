package com.fitviet.app.data.preferences

import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutPreferenceCodecTest {
    @Test
    fun `weights round-trip sorted and without duplicates`() {
        val stored = WorkoutPreferenceCodec.encodeWeights(listOf(12.0, 7.5, 12.0))
        assertEquals(listOf(7.5, 12.0), WorkoutPreferenceCodec.decodeWeights(stored))
    }

    @Test
    fun `junk and negative values are dropped`() {
        assertEquals(listOf(7.0), WorkoutPreferenceCodec.decodeWeights("abc,7,-3,NaN,"))
        assertEquals(emptyList<Double>(), WorkoutPreferenceCodec.decodeWeights(null))
    }
}
