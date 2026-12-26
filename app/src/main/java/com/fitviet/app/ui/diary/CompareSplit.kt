package com.fitviet.app.ui.diary

import kotlin.math.roundToInt

/**
 * r2-craft-rest — the before/after slider's step buttons (W3-C: a drag-only control needs a tap
 * alternative). Steps move the divider in tenths and snap to the nearest tenth first, so a dragged
 * 0.47 goes to 0.6 / 0.4 rather than 0.57 / 0.37. Always within 0..1.
 */
internal object CompareSplit {
    const val STEPS = 10

    fun step(split: Float, by: Int): Float {
        val tenth = (split.coerceIn(0f, 1f) * STEPS).roundToInt()
        return ((tenth + by).coerceIn(0, STEPS)).toFloat() / STEPS
    }

    /** "60 %" of the older photo visible, for TalkBack and the centre label. */
    fun beforePercent(split: Float): Int = (split.coerceIn(0f, 1f) * 100).roundToInt()
}
