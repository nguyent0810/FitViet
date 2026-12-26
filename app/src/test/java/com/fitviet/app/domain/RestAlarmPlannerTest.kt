package com.fitviet.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class RestAlarmPlannerTest {
    @Test
    fun `a future deadline is scheduled exactly when allowed`() {
        assertEquals(RestAlarmCommand.Schedule(160_000L, exact = true), RestAlarmPlanner.plan(160_000L, 100_000L, canScheduleExact = true))
    }

    @Test
    fun `without exact-alarm access it falls back to an inexact alarm`() {
        assertEquals(RestAlarmCommand.Schedule(160_000L, exact = false), RestAlarmPlanner.plan(160_000L, 100_000L, canScheduleExact = false))
    }

    @Test
    fun `a deadline already passed or under a second away cancels instead`() {
        assertEquals(RestAlarmCommand.Cancel, RestAlarmPlanner.plan(100_000L, 100_000L, true))
        assertEquals(RestAlarmCommand.Cancel, RestAlarmPlanner.plan(99_000L, 100_000L, true))
        assertEquals(RestAlarmCommand.Cancel, RestAlarmPlanner.plan(100_500L, 100_000L, true))
    }
}
