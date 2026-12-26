package com.fitviet.app.ui.workout

import com.fitviet.app.ui.common.overlineCase
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.ui.common.hrMinTouchTarget
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.ui.theme.Motion
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.tabular
import com.fitviet.app.util.formatMinutesSeconds
import com.fitviet.app.ui.common.TestTags
import androidx.compose.ui.platform.testTag

private val RING_MIN_SIZE = 58.dp

/** Stroke (5dp) + canvas padding (3dp) + a 3dp gap, on both sides. */
private val RING_TEXT_INSET = 22.dp

/**
 * P1-2 — the sticky rest bar (plan §4.1): a countdown ring, what comes next, −15 s / +15 s and
 * "Bỏ qua". The set table stays visible above it, so values can be fixed while resting.
 */
@Composable
internal fun RestBar(
    secondsRemaining: Int,
    totalSeconds: Int,
    nextLabel: String,
    onSubtract: () -> Unit,
    onAdd: () -> Unit,
    onSkip: () -> Unit,
    /** W2-G — "Drop set" right after a working set: the moment a drop set is decided. */
    onDropSet: (() -> Unit)? = null,
) {
    val reducedMotion = rememberReducedMotion()
    // W3-A — ±15 s are steps (Tick); skipping ends the rest on purpose (Confirm).
    val haptics = rememberHrHaptics()
    val fraction = (secondsRemaining.toFloat() / totalSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animated by animateFloatAsState(fraction, Motion.tweenOrSnap(Motion.Duration.ExtraLong3, Motion.Easing.Standard, reduced = reducedMotion), label = "restRing")
    val timeText = formatMinutesSeconds(secondsRemaining)
    val restA11y = stringResource(R.string.wp_rest_a11y, timeText)
    // W1-E: BarDim almost vanished on the light SurfaceAccent (1.1:1), so the ring read as a bare
    // arc. BorderSoft keeps the empty track visible in both themes; the arc itself stays ≥3:1.
    val ringTrack = HrColors.BorderSoft
    // W1-E: the ring was a fixed 58dp, so at font scale 2.0 "0:59" spilled out of it. It now grows to
    // fit the time (measured on an all-zero template so the ring doesn't jump as digits change).
    val timeStyle = HrType.labelL.tabular()
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val template = timeText.map { if (it.isDigit()) '0' else it }.joinToString("")
    val ringSize = remember(template, density) {
        val textWidth = with(density) { measurer.measure(template, timeStyle).size.width.toDp() }
        maxOf(RING_MIN_SIZE, textWidth + RING_TEXT_INSET)
    }
    val ringColor = HrColors.Accent
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.SurfaceAccent)
            .border(1.dp, HrColors.BorderAccentDim, HrShapes.CardRegular)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(ringSize)
                    .semantics { contentDescription = restA11y; liveRegion = LiveRegionMode.Polite },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                    val stroke = 5.dp.toPx()
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    val topLeft = Offset(stroke / 2f, stroke / 2f)
                    drawArc(ringTrack, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
                    drawArc(ringColor, -90f, 360f * animated, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                }
                Text(text = timeText, style = timeStyle, color = HrColors.TextHi, maxLines = 1, softWrap = false)
            }
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                Text(text = stringResource(R.string.workout_rest_title).overlineCase(), style = HrType.overline, color = HrColors.Accent)
                Text(text = nextLabel, style = HrType.bodyS, color = HrColors.TextMid, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (onDropSet != null) {
                Row(
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .hrMinTouchTarget()
                        .clip(HrShapes.ButtonSmall)
                        .border(1.dp, HrColors.BorderAccentDim, HrShapes.ButtonSmall)
                        .clickable(role = Role.Button, onClick = onDropSet)
                        .testTag(TestTags.WORKOUT_REST_DROP)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(FitVietIcons.ArrowDown, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(16.dp))
                    Text(
                        text = stringResource(R.string.w2g_add_drop),
                        style = HrType.labelS,
                        color = HrColors.Accent,
                        maxLines = 1,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RestRoundButton(text = stringResource(R.string.wp_rest_minus), description = stringResource(R.string.wp_rest_minus_a11y), onClick = {
                haptics.perform(HapticEvent.Tick)
                onSubtract()
            })
            RestRoundButton(text = stringResource(R.string.wp_rest_plus), description = stringResource(R.string.wp_rest_plus_a11y), onClick = {
                haptics.perform(HapticEvent.Tick)
                onAdd()
            })
            Box(
                modifier = Modifier
                    .weight(1f)
                    .hrMinTouchTarget()
                    .clip(HrShapes.ButtonSmall)
                    .background(HrColors.AccentFill)
                    .clickable(role = Role.Button) {
                        haptics.perform(HapticEvent.Confirm)
                        onSkip()
                    }
                    .testTag(TestTags.WORKOUT_REST_SKIP)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = stringResource(R.string.wp_rest_skip), style = HrType.labelL, color = HrColors.OnAccent)
            }
        }
    }
}

@Composable
private fun RestRoundButton(text: String, description: String, onClick: () -> Unit) {
    // W1-E: on light, BtnCircle on SurfaceAccent was ~1:1, so the −15/+15 buttons had no visible
    // edge. A white face plus an accent-dim outline gives them a shape in both themes.
    val face = if (HrColors.isLight) HrColors.Surface else HrColors.BtnCircle
    Box(
        modifier = Modifier
            .widthIn(min = 76.dp)
            .hrMinTouchTarget()
            .clip(HrShapes.ButtonSmall)
            .background(face)
            .border(1.dp, HrColors.BorderAccentDim, HrShapes.ButtonSmall)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = HrType.labelL, color = HrColors.Accent)
    }
}

/**
 * P1-2 — explains, under the rest bar, why the "rest is over" alert may not arrive on time in the
 * background, with a one-tap fix: notifications off, or exact alarms not allowed (Android 12+).
 * Hidden when everything is fine.
 */
@Composable
internal fun RestBackgroundHint(
    notificationsAllowed: Boolean,
    exactAlarmsAllowed: Boolean,
    onFixNotifications: () -> Unit,
    onFixExactAlarms: () -> Unit,
) {
    val (text, action) = when {
        !notificationsAllowed -> stringResource(R.string.wp_rest_hint_notifications) to onFixNotifications
        !exactAlarmsAllowed -> stringResource(R.string.wp_rest_hint_exact) to onFixExactAlarms
        else -> return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(HrShapes.CardSmall)
            .clickable(role = Role.Button, onClick = action)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(FitVietIcons.Timer, contentDescription = null, tint = HrColors.TextLow, modifier = Modifier.size(16.dp))
        Text(text = text, style = HrType.caption, color = HrColors.TextLow, modifier = Modifier.weight(1f))
        Text(text = stringResource(R.string.wp_rest_hint_fix), style = HrType.labelXS, color = HrColors.Accent)
    }
}

/** Opens the system screen where the user allows exact alarms for this app (Android 12+). */
internal fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

/** Opens the app's notification settings. */
internal fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

/** A double buzz when a rest ends with the screen in front of the user. */
internal fun vibrateRestOver(context: Context) {
    val vibrator = context.getSystemService(Vibrator::class.java) ?: return
    if (!vibrator.hasVibrator()) return
    runCatching { vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0L, 220L, 120L, 220L), -1)) }
}
