package com.fitviet.app.feedback

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.Log
import android.view.View
import androidx.annotation.RequiresApi

/**
 * W2-F — semantic haptics. Screens call `haptics.perform(HapticEvent.Confirm)`; this picks the
 * newest matching system effect ([HapticMapping]) and plays it on [view], so the user's system
 * "touch feedback" setting and the app switch (Settings › Phản hồi) are both respected.
 *
 * In Compose, get one with `rememberHrHaptics()` (ui/common/HrHaptics.kt).
 */
class HrHaptics(
    private val view: View,
    private val preferences: FeedbackPreferences,
    private val sdkInt: Int = Build.VERSION.SDK_INT,
) {
    fun perform(event: HapticEvent) {
        if (!HapticMapping.shouldPlay(preferences.hapticsEnabled.value, systemHapticsEnabled(view.context))) return
        when (val plan = HapticMapping.planFor(event, sdkInt)) {
            is HapticPlan.ViewConstant -> view.performHapticFeedback(plan.constant)
            is HapticPlan.Composition -> {
                val played = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && playComposition(view.context, plan)
                if (!played) view.performHapticFeedback(plan.fallbackConstant)
            }
        }
    }

    companion object {
        private const val TAG = "HrHaptics"

        /** The system "Touch feedback" / "Vibration & haptics › Touch feedback" switch. */
        @Suppress("DEPRECATION") // still the documented switch; read-only use
        fun systemHapticsEnabled(context: Context): Boolean =
            runCatching { Settings.System.getInt(context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) != 0 }
                .getOrDefault(true)

        // MissingPermission: VIBRATE is declared in the manifest. WrongConstant: the ids come from
        // HapticMapping, which only ever uses VibrationEffect.Composition.PRIMITIVE_* constants.
        @SuppressLint("MissingPermission", "WrongConstant")
        @RequiresApi(Build.VERSION_CODES.R)
        private fun playComposition(context: Context, plan: HapticPlan.Composition): Boolean = runCatching {
            val vibrator = vibrator(context) ?: return false
            if (!vibrator.hasVibrator()) return false
            val ids = plan.primitives.map { it.id }.distinct().toIntArray()
            if (!vibrator.areAllPrimitivesSupported(*ids)) return false
            val composition = VibrationEffect.startComposition()
            plan.primitives.forEach { composition.addPrimitive(it.id, it.scale, it.delayMillis) }
            val effect = composition.compose()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // USAGE_TOUCH: governed by the same user setting as touch feedback.
                vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
            } else {
                vibrator.vibrate(effect)
            }
            true
        }.onFailure { Log.w(TAG, "Composition haptic failed", it) }.getOrDefault(false)

        private fun vibrator(context: Context): Vibrator? =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Vibrator::class.java)
            }
    }
}
