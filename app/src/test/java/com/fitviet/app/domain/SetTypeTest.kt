package com.fitviet.app.domain

import com.fitviet.app.domain.SetType.DROP
import com.fitviet.app.domain.SetType.FAILURE
import com.fitviet.app.domain.SetType.NORMAL
import com.fitviet.app.domain.SetType.WARMUP
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SetTypeTest {
    @Test
    fun `each kind counts the way the table on SetType says`() {
        assertEquals(listOf(false, true, true, true), listOf(WARMUP, NORMAL, DROP, FAILURE).map { it.countsTowardVolume })
        assertEquals(listOf(false, true, false, true), listOf(WARMUP, NORMAL, DROP, FAILURE).map { it.countsTowardRecords })
        assertEquals(listOf(false, true, false, true), listOf(WARMUP, NORMAL, DROP, FAILURE).map { it.isNumberedWorkingSet })
    }

    @Test
    fun `stored rows read back with isWarmup winning over the text column`() {
        assertEquals(DROP, SetType.fromStored("DROP", isWarmup = false))
        assertEquals(FAILURE, SetType.fromStored("FAILURE", isWarmup = false))
        assertEquals(WARMUP, SetType.fromStored("NORMAL", isWarmup = true))
        assertEquals(NORMAL, SetType.fromStored("WARMUP", isWarmup = false)) // SQL says it counts
        assertEquals(NORMAL, SetType.fromStored(null, isWarmup = false))
        assertEquals(NORMAL, SetType.fromStored("PYRAMID", isWarmup = false))
    }

    @Test
    fun `a drop's parent is the closest working set before it, skipping other drops`() {
        val types = listOf(WARMUP, NORMAL, DROP, DROP, FAILURE, DROP)
        assertEquals(1, SetRows.parentIndex(types, 2))
        assertEquals(1, SetRows.parentIndex(types, 3))
        assertEquals(4, SetRows.parentIndex(types, 5))
        assertNull(SetRows.parentIndex(types, 1))
        assertNull(SetRows.parentIndex(listOf(WARMUP, DROP), 1))
    }

    @Test
    fun `a row can be a drop only after a working set`() {
        assertFalse(SetRows.canBeDrop(listOf(NORMAL, NORMAL), 0))
        assertFalse(SetRows.canBeDrop(listOf(WARMUP, NORMAL), 1))
        assertTrue(SetRows.canBeDrop(listOf(NORMAL, NORMAL), 1))
        assertTrue(SetRows.canBeDrop(listOf(FAILURE, NORMAL, NORMAL), 2))
    }

    @Test
    fun `normalizing turns orphaned drops back into normal sets`() {
        assertEquals(listOf(WARMUP, NORMAL, DROP), SetRows.normalized(listOf(WARMUP, DROP, DROP)))
        assertEquals(listOf(NORMAL, DROP, FAILURE), SetRows.normalized(listOf(NORMAL, DROP, FAILURE)))
    }

    @Test
    fun `labels number warm-ups and working sets apart and name each drop after its top set`() {
        assertEquals(
            listOf(
                RowLabel.Warmup(1),
                RowLabel.Warmup(2),
                RowLabel.Working(1),
                RowLabel.Working(2, toFailure = true),
                RowLabel.Drop(2, 1),
                RowLabel.Drop(2, 2),
                RowLabel.Working(3),
            ),
            SetRows.labels(listOf(WARMUP, WARMUP, NORMAL, FAILURE, DROP, DROP, NORMAL)),
        )
    }

    @Test
    fun `the previous session's matching row is found by label, not by position`() {
        // Last time: a warm-up, two sets, a drop after set 2. Today: no warm-up, three sets.
        val previous = listOf(WARMUP to 20.0, NORMAL to 60.0, NORMAL to 62.5, DROP to 50.0)
        val today = listOf(NORMAL, NORMAL, DROP, NORMAL)
        fun match(index: Int) = SetRows.matchPrevious(today, index, previous) { it.first }?.second
        assertEquals(60.0, match(0))
        assertEquals(62.5, match(1))
        assertEquals(50.0, match(2))
        assertNull(match(3))
        // A set to failure matches the plain set in the same slot.
        assertEquals(62.5, SetRows.matchPrevious(listOf(NORMAL, FAILURE), 1, previous) { it.first }?.second)
    }
}
