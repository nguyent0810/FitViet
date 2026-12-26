package com.fitviet.app.feedback

import android.media.AudioManager
import android.os.VibrationEffect
import android.view.HapticFeedbackConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HapticMappingTest {
    private fun constant(event: HapticEvent, sdk: Int): Int =
        (HapticMapping.planFor(event, sdk) as HapticPlan.ViewConstant).constant

    @Test
    fun android14UsesTheNewestSemanticConstants() {
        assertEquals(HapticFeedbackConstants.CONFIRM, constant(HapticEvent.Confirm, 34))
        assertEquals(HapticFeedbackConstants.REJECT, constant(HapticEvent.Reject, 34))
        assertEquals(HapticFeedbackConstants.SEGMENT_TICK, constant(HapticEvent.Tick, 34))
        assertEquals(HapticFeedbackConstants.SEGMENT_FREQUENT_TICK, constant(HapticEvent.Segment, 34))
        assertEquals(HapticFeedbackConstants.TOGGLE_ON, constant(HapticEvent.ToggleOn, 36))
        assertEquals(HapticFeedbackConstants.TOGGLE_OFF, constant(HapticEvent.ToggleOff, 36))
        assertEquals(HapticFeedbackConstants.LONG_PRESS, constant(HapticEvent.LongPress, 36))
    }

    @Test
    fun android11To13GetConfirmRejectButOlderTicks() {
        assertEquals(HapticFeedbackConstants.CONFIRM, constant(HapticEvent.Confirm, 30))
        assertEquals(HapticFeedbackConstants.REJECT, constant(HapticEvent.Reject, 33))
        assertEquals(HapticFeedbackConstants.CLOCK_TICK, constant(HapticEvent.Tick, 33))
        assertEquals(HapticFeedbackConstants.TEXT_HANDLE_MOVE, constant(HapticEvent.Segment, 31))
        assertEquals(HapticFeedbackConstants.CONTEXT_CLICK, constant(HapticEvent.ToggleOn, 33))
    }

    @Test
    fun oldestSupportedApiFallsBackToClassicConstants() {
        // minSdk 26: nothing newer than API 26 may be returned.
        assertEquals(HapticFeedbackConstants.VIRTUAL_KEY, constant(HapticEvent.Confirm, 26))
        assertEquals(HapticFeedbackConstants.LONG_PRESS, constant(HapticEvent.Reject, 26))
        assertEquals(HapticFeedbackConstants.CLOCK_TICK, constant(HapticEvent.Tick, 26))
        assertEquals(HapticFeedbackConstants.CLOCK_TICK, constant(HapticEvent.Segment, 26))
        assertEquals(HapticFeedbackConstants.CLOCK_TICK, constant(HapticEvent.ToggleOff, 26))
        assertEquals(HapticFeedbackConstants.LONG_PRESS, constant(HapticEvent.Celebrate, 29))
    }

    @Test
    fun confirmAndRejectFeelDifferentOnEveryApi() {
        (26..36).forEach { sdk ->
            assertTrue("sdk $sdk", constant(HapticEvent.Confirm, sdk) != constant(HapticEvent.Reject, sdk))
            assertTrue("sdk $sdk", constant(HapticEvent.ToggleOn, sdk) != constant(HapticEvent.ToggleOff, sdk))
        }
    }

    @Test
    fun celebrateIsARisingCompositionWithAConfirmFallback() {
        val plan = HapticMapping.planFor(HapticEvent.Celebrate, 34) as HapticPlan.Composition
        assertEquals(HapticFeedbackConstants.CONFIRM, plan.fallbackConstant)
        val clicks = plan.primitives.filter { it.id == VibrationEffect.Composition.PRIMITIVE_CLICK }
        assertEquals(3, clicks.size)
        assertEquals(clicks.map { it.scale }.sorted(), clicks.map { it.scale })
        assertTrue(plan.primitives.all { it.scale in 0f..1f && it.delayMillis >= 0 })
        assertTrue("short enough not to annoy", plan.primitives.sumOf { it.delayMillis } < 400)
    }

    @Test
    fun everyEventHasAPlanOnEveryApi() {
        (26..36).forEach { sdk -> HapticEvent.entries.forEach { HapticMapping.planFor(it, sdk) } }
    }

    @Test
    fun hapticsNeedBothTheAppAndTheSystemSwitch() {
        assertTrue(HapticMapping.shouldPlay(appHapticsEnabled = true, systemHapticsEnabled = true))
        assertFalse(HapticMapping.shouldPlay(appHapticsEnabled = false, systemHapticsEnabled = true))
        assertFalse(HapticMapping.shouldPlay(appHapticsEnabled = true, systemHapticsEnabled = false))
    }

    @Test
    fun soundsNeedTheSwitchAndANormalRinger() {
        assertTrue(SoundGate.shouldPlay(soundsEnabled = true, ringerMode = AudioManager.RINGER_MODE_NORMAL))
        assertFalse(SoundGate.shouldPlay(soundsEnabled = false, ringerMode = AudioManager.RINGER_MODE_NORMAL))
        assertFalse(SoundGate.shouldPlay(soundsEnabled = true, ringerMode = AudioManager.RINGER_MODE_SILENT))
        assertFalse(SoundGate.shouldPlay(soundsEnabled = true, ringerMode = AudioManager.RINGER_MODE_VIBRATE))
    }

    @Test
    fun defaultsMatchTheOwnerDecision() {
        assertTrue(FeedbackPreferences.DEFAULT_HAPTICS)
        assertFalse(FeedbackPreferences.DEFAULT_SOUNDS)
    }
}
