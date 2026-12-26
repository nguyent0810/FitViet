package com.fitviet.app.ui.workout

import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.feedback.SoundEvent

/** The ranges the set steppers and direct entry accept (shared by [WorkoutViewModel] and the UI). */
internal object SetValueLimits {
    const val MIN_WEIGHT_KG = 0.0
    const val MAX_WEIGHT_KG = 999.5

    /** A 0-rep set isn't a meaningful log entry, unlike a 0 kg (bodyweight) one. */
    const val MIN_REPS = 1
    const val MAX_REPS = 999
}

/**
 * W3-A — what the workout player makes the user feel and hear (W2-F semantics), as pure rules so
 * they are unit-tested instead of scattered through composables:
 *
 * - a ± step that changes the value ticks; one pushing past the floor/ceiling is refused (Reject),
 *   so a finger feels "that's the minimum" without looking;
 * - completing a set confirms; a live personal record celebrates (haptic + celebrate sound);
 * - finishing the workout confirms and plays the "complete" sound.
 *
 * Sounds only ever play when the user turned them on and the phone is not on silent/vibrate
 * ([com.fitviet.app.feedback.SoundGate]); haptics follow Settings › Phản hồi and the system switch.
 */
internal object WorkoutFeedback {
    fun weightStep(currentKg: Double, deltaKg: Double): HapticEvent {
        val next = currentKg + deltaKg
        val blocked = (deltaKg < 0 && currentKg <= SetValueLimits.MIN_WEIGHT_KG) ||
            (deltaKg > 0 && currentKg >= SetValueLimits.MAX_WEIGHT_KG) ||
            next.isNaN()
        return if (blocked) HapticEvent.Reject else HapticEvent.Tick
    }

    fun repsStep(current: Int, delta: Int): HapticEvent {
        val blocked = (delta < 0 && current <= SetValueLimits.MIN_REPS) ||
            (delta > 0 && current >= SetValueLimits.MAX_REPS)
        return if (blocked) HapticEvent.Reject else HapticEvent.Tick
    }

    /** A set (straight, warm-up, drop or a superset half) was logged. */
    val setDone: HapticEvent = HapticEvent.Confirm

    /** The live PR banner: the richest haptic plus the celebrate sound. */
    val livePrHaptic: HapticEvent = HapticEvent.Celebrate
    val livePrSound: SoundEvent = SoundEvent.Celebrate

    /** The finished-session screen opening. */
    val finishHaptic: HapticEvent = HapticEvent.Confirm
    val finishSound: SoundEvent = SoundEvent.Complete
}
