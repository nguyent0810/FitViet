package com.fitviet.app.ui.workout

import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.feedback.SoundEvent
import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutFeedbackTest {

    @Test
    fun weightStepTicksInsideTheRange() {
        assertEquals(HapticEvent.Tick, WorkoutFeedback.weightStep(60.0, 2.5))
        assertEquals(HapticEvent.Tick, WorkoutFeedback.weightStep(60.0, -2.5))
        // From 1 kg a −2.5 step still changes the value (it clamps to 0): a tick, not a refusal.
        assertEquals(HapticEvent.Tick, WorkoutFeedback.weightStep(1.0, -2.5))
    }

    @Test
    fun weightStepPastTheFloorOrCeilingIsRejected() {
        assertEquals(HapticEvent.Reject, WorkoutFeedback.weightStep(0.0, -2.5))
        assertEquals(HapticEvent.Reject, WorkoutFeedback.weightStep(SetValueLimits.MAX_WEIGHT_KG, 2.5))
        assertEquals(HapticEvent.Tick, WorkoutFeedback.weightStep(0.0, 2.5))
        assertEquals(HapticEvent.Tick, WorkoutFeedback.weightStep(SetValueLimits.MAX_WEIGHT_KG, -2.5))
    }

    @Test
    fun repsStepRejectsBelowOneAndAboveTheCeiling() {
        assertEquals(HapticEvent.Reject, WorkoutFeedback.repsStep(1, -1))
        assertEquals(HapticEvent.Tick, WorkoutFeedback.repsStep(2, -1))
        assertEquals(HapticEvent.Tick, WorkoutFeedback.repsStep(1, 1))
        assertEquals(HapticEvent.Reject, WorkoutFeedback.repsStep(SetValueLimits.MAX_REPS, 1))
    }

    @Test
    fun keyMomentsUseTheirSemanticEvents() {
        assertEquals(HapticEvent.Confirm, WorkoutFeedback.setDone)
        assertEquals(HapticEvent.Celebrate, WorkoutFeedback.livePrHaptic)
        assertEquals(SoundEvent.Celebrate, WorkoutFeedback.livePrSound)
        assertEquals(HapticEvent.Confirm, WorkoutFeedback.finishHaptic)
        assertEquals(SoundEvent.Complete, WorkoutFeedback.finishSound)
    }

    @Test
    fun limitsMatchWhatTheViewModelClampsTo() {
        assertEquals(0.0, SetValueLimits.MIN_WEIGHT_KG, 0.0)
        assertEquals(999.5, SetValueLimits.MAX_WEIGHT_KG, 0.0)
        assertEquals(1, SetValueLimits.MIN_REPS)
        assertEquals(999, SetValueLimits.MAX_REPS)
    }
}
