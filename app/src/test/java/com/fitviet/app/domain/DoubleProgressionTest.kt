package com.fitviet.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DoubleProgressionTest {
    private fun sets(vararg s: Triple<Double, Int, SetType>) = s.toList()
    private fun n(kg: Double, reps: Int) = Triple(kg, reps, SetType.NORMAL)

    @Test
    fun `every working set at the top of the range suggests 2_5 kg more`() {
        val hint = DoubleProgression.suggest(sets(n(60.0, 10), n(60.0, 10), n(60.0, 11)), repsMax = 10)
        assertEquals(DoubleProgression.Suggestion(fromKg = 60.0, suggestedKg = 62.5, repsMax = 10), hint)
    }

    @Test
    fun `one set short of the top gives no suggestion`() {
        assertNull(DoubleProgression.suggest(sets(n(60.0, 10), n(60.0, 9)), repsMax = 10))
    }

    @Test
    fun `warm-ups and drop sets are ignored`() {
        val hint = DoubleProgression.suggest(
            sets(Triple(20.0, 5, SetType.WARMUP), n(80.0, 8), Triple(100.0, 8, SetType.FAILURE), Triple(60.0, 4, SetType.DROP)),
            repsMax = 8,
        )
        assertEquals(102.5, hint!!.suggestedKg, 0.0)
    }

    @Test
    fun `no history, no range or bodyweight work gives nothing`() {
        assertNull(DoubleProgression.suggest(emptyList(), repsMax = 10))
        assertNull(DoubleProgression.suggest(sets(n(60.0, 12)), repsMax = null))
        assertNull(DoubleProgression.suggest(sets(n(0.0, 15), n(0.0, 15)), repsMax = 12))
        assertNull(DoubleProgression.suggest(sets(Triple(20.0, 15, SetType.WARMUP)), repsMax = 12))
    }

    @Test
    fun `the step is configurable and lands on a half kilo`() {
        assertEquals(23.0, DoubleProgression.suggest(sets(n(22.0, 12)), repsMax = 12, incrementKg = 1.0)!!.suggestedKg, 0.0)
    }
}
