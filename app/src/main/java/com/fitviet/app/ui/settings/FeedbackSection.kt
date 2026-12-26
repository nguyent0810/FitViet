package com.fitviet.app.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.feedback.FeedbackPreferences
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.feedback.SoundEvent
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.ui.common.rememberHrSounds
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.Motion

/**
 * W2-F — Settings › Phản hồi: haptics (on by default) and celebration sounds (off by default).
 * Self-contained (reads [FeedbackPreferences] itself) so SettingsScreen only gains one call.
 */
@Composable
internal fun FeedbackSection() {
    val context = LocalContext.current
    val preferences = FeedbackPreferences.get(context)
    val hapticsEnabled by preferences.hapticsEnabled.collectAsStateWithLifecycle()
    val soundsEnabled by preferences.soundsEnabled.collectAsStateWithLifecycle()
    val haptics = rememberHrHaptics()
    val sounds = rememberHrSounds()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsCard {
            FeedbackToggleRow(
                label = stringResource(R.string.settings_haptics_row),
                status = stringResource(if (hapticsEnabled) R.string.settings_haptics_on else R.string.settings_haptics_off),
                checked = hapticsEnabled,
                testTag = TAG_HAPTICS,
                onCheckedChange = { enabled ->
                    preferences.setHapticsEnabled(enabled)
                    // Turning it on gives an immediate sample of what it feels like.
                    if (enabled) haptics.perform(HapticEvent.ToggleOn)
                },
            )
            FeedbackToggleRow(
                label = stringResource(R.string.settings_sounds_row),
                status = stringResource(if (soundsEnabled) R.string.settings_sounds_on else R.string.settings_sounds_off),
                checked = soundsEnabled,
                testTag = TAG_SOUNDS,
                onCheckedChange = { enabled ->
                    haptics.perform(if (enabled) HapticEvent.ToggleOn else HapticEvent.ToggleOff)
                    preferences.setSoundsEnabled(enabled)
                    // A preview, so the user knows what they just turned on (still silent in silent mode).
                    if (enabled) sounds.play(SoundEvent.Celebrate)
                },
            )
        }
        Text(
            text = stringResource(R.string.settings_feedback_hint),
            style = HrType.bodyXS,
            color = HrColors.TextLow,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun FeedbackToggleRow(
    label: String,
    status: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .testTag(testTag)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = label, style = HrType.labelL, color = HrColors.TextHi)
            AnimatedContent(
                targetState = status,
                transitionSpec = {
                    fadeIn(Motion.tweenOrSnap(Motion.Duration.Short4)) togetherWith fadeOut(Motion.tweenOrSnap(Motion.Duration.Short2))
                },
                label = "feedbackStatus",
            ) { text ->
                Text(text = text, style = HrType.bodyXS, color = if (checked) HrColors.Accent else HrColors.TextLow)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = HrColors.OnAccent,
                checkedTrackColor = HrColors.AccentFill,
                uncheckedThumbColor = HrColors.TextLow,
                uncheckedTrackColor = HrColors.SurfaceInput,
                uncheckedBorderColor = HrColors.Border,
            ),
        )
    }
}

private const val TAG_HAPTICS = "settings_haptics_toggle"
private const val TAG_SOUNDS = "settings_sounds_toggle"
