package com.fitviet.app.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.fitviet.app.feedback.FeedbackPreferences
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.feedback.HrHaptics
import com.fitviet.app.feedback.SoundEvent
import com.fitviet.app.feedback.SoundPlayer

/**
 * W2-F — the Compose entry point for semantic haptics. Use instead of `LocalHapticFeedback`:
 *
 * ```
 * val haptics = rememberHrHaptics()
 * haptics.perform(HapticEvent.Confirm)
 * ```
 *
 * Respects Settings › Phản hồi › Rung and the system touch-feedback switch.
 */
@Composable
fun rememberHrHaptics(): HrHaptics {
    val view = LocalView.current
    val context = LocalContext.current
    return remember(view) { HrHaptics(view, FeedbackPreferences.get(context)) }
}

/** W2-F — short celebration sounds; silent unless the user turned sounds on and the phone rings. */
@Composable
fun rememberHrSounds(): SoundPlayer {
    val context = LocalContext.current
    return remember(context) { SoundPlayer.get(context) }
}

/** A milestone deserves both senses: the celebrate haptic plus (if enabled) the celebrate sound. */
fun celebrate(haptics: HrHaptics, sounds: SoundPlayer) {
    haptics.perform(HapticEvent.Celebrate)
    sounds.play(SoundEvent.Celebrate)
}
