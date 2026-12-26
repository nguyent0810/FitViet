package com.fitviet.app.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StreakMilestonesTest {

    private val run = LocalDate.of(2026, 1, 5)
    private val laterRun = LocalDate.of(2026, 6, 1)

    @Test
    fun `milestones are 2, 4, 8, 12, 26 and 52 weeks`() {
        assertEquals(listOf(2, 4, 8, 12, 26, 52), StreakMilestones.MILESTONES)
    }

    @Test
    fun `nothing below the first milestone`() {
        assertNull(StreakMilestones.crossedMilestone(1, run, null))
    }

    @Test
    fun `reaching a milestone fires it once`() {
        assertEquals(2, StreakMilestones.crossedMilestone(2, run, null))
        assertNull(StreakMilestones.crossedMilestone(2, run, CelebratedMilestone(run, 2)))
        assertNull(StreakMilestones.crossedMilestone(3, run, CelebratedMilestone(run, 2)))
    }

    @Test
    fun `only the highest newly reached milestone fires`() {
        assertEquals(12, StreakMilestones.crossedMilestone(13, run, null))
        assertEquals(8, StreakMilestones.crossedMilestone(9, run, CelebratedMilestone(run, 4)))
    }

    @Test
    fun `milestones fire again in a new streak run`() {
        // A 26-week run was celebrated; the streak broke and a new run reached 2 weeks.
        assertEquals(2, StreakMilestones.crossedMilestone(2, laterRun, CelebratedMilestone(run, 26)))
    }

    @Test
    fun `no milestone without a running streak`() {
        assertNull(StreakMilestones.crossedMilestone(0, null, null))
        assertNull(StreakMilestones.crossedMilestone(4, null, null))
    }

    @Test
    fun `next milestone above the streak, none past the last`() {
        assertEquals(2, StreakMilestones.next(0))
        assertEquals(8, StreakMilestones.next(4))
        assertNull(StreakMilestones.next(52))
    }
}
