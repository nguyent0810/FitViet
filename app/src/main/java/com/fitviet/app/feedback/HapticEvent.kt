package com.fitviet.app.feedback

import android.annotation.SuppressLint
import android.os.Build
import android.os.VibrationEffect
import android.view.HapticFeedbackConstants

/**
 * W2-F — what just happened, in the user's terms. Call sites say *what* happened; [HapticMapping]
 * decides *how* it feels on this Android version. The goal: a finger can tell "set done" from
 * "not allowed" from "new record" without looking.
 */
enum class HapticEvent {
    /** A deliberate action succeeded: set done, saved, added, backup finished. */
    Confirm,

    /** The action was refused or failed: invalid input, error snackbar. */
    Reject,

    /** One discrete step: a ± stepper, a picker detent, selecting a tab. */
    Tick,

    /** Frequent small steps while dragging/scrubbing (charts, calendars, sliders). */
    Segment,

    /** A switch or chip turned on / off. */
    ToggleOn,
    ToggleOff,

    /** A long-press opened something (selection mode, context action). */
    LongPress,

    /** A real milestone: personal record, streak milestone, badge unlocked. Richer than [Confirm]. */
    Celebrate,
}

/** How one [HapticEvent] is rendered on a given device. */
sealed interface HapticPlan {
    /** `View.performHapticFeedback(constant)`: honours the system "touch feedback" switch by itself. */
    data class ViewConstant(val constant: Int) : HapticPlan

    /**
     * A short `VibrationEffect.Composition` of primitives (API 30+) for moments that deserve more
     * than a click. [fallbackConstant] is used when the vibrator cannot play every primitive.
     */
    data class Composition(val primitives: List<Primitive>, val fallbackConstant: Int) : HapticPlan

    data class Primitive(val id: Int, val scale: Float, val delayMillis: Int = 0)
}

/**
 * Pure event → plan table, unit-tested per API level. Newest constants first (Android 14 added the
 * segment/toggle family, Android 11 added confirm/reject), with the closest older equivalent as the
 * fallback so older phones still feel a difference between events.
 */
object HapticMapping {
    @SuppressLint("InlinedApi") // every newer constant is behind an explicit sdkInt check below
    fun planFor(event: HapticEvent, sdkInt: Int = Build.VERSION.SDK_INT): HapticPlan {
        val api30 = sdkInt >= Build.VERSION_CODES.R
        val api34 = sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        val constant = when (event) {
            HapticEvent.Confirm -> if (api30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
            HapticEvent.Reject -> if (api30) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
            HapticEvent.Tick -> if (api34) HapticFeedbackConstants.SEGMENT_TICK else HapticFeedbackConstants.CLOCK_TICK
            HapticEvent.Segment -> when {
                api34 -> HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
                sdkInt >= Build.VERSION_CODES.O_MR1 -> HapticFeedbackConstants.TEXT_HANDLE_MOVE
                else -> HapticFeedbackConstants.CLOCK_TICK
            }
            HapticEvent.ToggleOn -> if (api34) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.CONTEXT_CLICK
            HapticEvent.ToggleOff -> if (api34) HapticFeedbackConstants.TOGGLE_OFF else HapticFeedbackConstants.CLOCK_TICK
            HapticEvent.LongPress -> HapticFeedbackConstants.LONG_PRESS
            HapticEvent.Celebrate -> return celebratePlan(api30)
        }
        return HapticPlan.ViewConstant(constant)
    }

    /** Three rising clicks then a soft thud — "da-da-DUM". Falls back to CONFIRM / LONG_PRESS. */
    @SuppressLint("InlinedApi")
    private fun celebratePlan(api30: Boolean): HapticPlan =
        if (api30) {
            HapticPlan.Composition(
                primitives = listOf(
                    HapticPlan.Primitive(VibrationEffect.Composition.PRIMITIVE_CLICK, scale = 0.5f),
                    HapticPlan.Primitive(VibrationEffect.Composition.PRIMITIVE_CLICK, scale = 0.7f, delayMillis = 70),
                    HapticPlan.Primitive(VibrationEffect.Composition.PRIMITIVE_CLICK, scale = 1.0f, delayMillis = 70),
                    HapticPlan.Primitive(VibrationEffect.Composition.PRIMITIVE_THUD, scale = 0.6f, delayMillis = 90),
                ),
                fallbackConstant = HapticFeedbackConstants.CONFIRM,
            )
        } else {
            HapticPlan.ViewConstant(HapticFeedbackConstants.LONG_PRESS)
        }

    /**
     * Whether anything should be felt at all. The app switch (Settings › Phản hồi) and the system
     * "touch feedback" switch must both allow it.
     */
    fun shouldPlay(appHapticsEnabled: Boolean, systemHapticsEnabled: Boolean): Boolean =
        appHapticsEnabled && systemHapticsEnabled
}
