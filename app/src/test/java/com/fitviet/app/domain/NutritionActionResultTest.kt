package com.fitviet.app.domain

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class NutritionActionResultTest {

    @Test
    fun successIsDoneAndClearsTheBusyFlag() = runTest {
        val busy = MutableStateFlow(false)
        var sawBusy = false
        val result = runNutritionAction(busy) {
            sawBusy = busy.value
            true
        }
        assertEquals(NutritionActionResult.DONE, result)
        assertTrue("busy is set while the action runs", sawBusy)
        assertFalse(busy.value)
    }

    @Test
    fun aRepositoryNoIsFailed() = runTest {
        val busy = MutableStateFlow(false)
        assertEquals(NutritionActionResult.FAILED, runNutritionAction(busy) { false })
        assertFalse(busy.value)
    }

    @Test
    fun anExceptionIsFailedInsteadOfACrash() = runTest {
        val busy = MutableStateFlow(false)
        assertEquals(NutritionActionResult.FAILED, runNutritionAction(busy) { error("disk full") })
        assertFalse(busy.value)
    }

    @Test
    fun aSecondTapWhileRunningIsIgnored() = runTest {
        val busy = MutableStateFlow(true)
        var ran = false
        assertEquals(NutritionActionResult.BUSY, runNutritionAction(busy) { ran = true; true })
        assertFalse("the action must not run twice", ran)
        assertTrue("the running action still owns the flag", busy.value)
    }

    @Test
    fun cancellationIsNotSwallowed() = runTest {
        val busy = MutableStateFlow(false)
        try {
            runNutritionAction(busy) { throw CancellationException("left the screen") }
            fail("cancellation must propagate")
        } catch (e: CancellationException) {
            assertFalse(busy.value)
        }
    }
}
