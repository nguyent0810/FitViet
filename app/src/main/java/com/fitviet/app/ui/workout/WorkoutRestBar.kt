package com.fitviet.app.ui.workout

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.formatMinutesSeconds
import com.fitviet.app.ui.common.TestTags
import androidx.compose.ui.platform.testTag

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
) {
    val reducedMotion = rememberReducedMotion()
    val fraction = (secondsRemaining.toFloat() / totalSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animated by animateFloatAsState(fraction, if (reducedMotion) tween(0) else tween(900), label = "restRing")
    val timeText = formatMinutesSeconds(secondsRemaining)
    val restA11y = stringResource(R.string.wp_rest_a11y, timeText)
    val ringTrack = HrColors.BarDim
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
                    .size(58.dp)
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
                Text(text = timeText, style = HrType.labelL.copy(fontFeatureSettings = "tnum"), color = HrColors.TextHi)
            }
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                Text(text = stringResource(R.string.workout_rest_title).uppercase(), style = HrType.overline, color = HrColors.Accent)
                Text(text = nextLabel, style = HrType.bodyS, color = HrColors.TextMid, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RestRoundButton(text = stringResource(R.string.wp_rest_minus), description = stringResource(R.string.wp_rest_minus_a11y), onClick = onSubtract)
            RestRoundButton(text = stringResource(R.string.wp_rest_plus), description = stringResource(R.string.wp_rest_plus_a11y), onClick = onAdd)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonSmall)
                    .background(HrColors.AccentFill)
                    .clickable(role = Role.Button, onClick = onSkip)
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
    Box(
        modifier = Modifier
            .size(width = 76.dp, height = Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonSmall)
            .background(HrColors.BtnCircle)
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
        Icon(WorkoutIcons.Bolt, contentDescription = null, tint = HrColors.TextLow, modifier = Modifier.size(16.dp))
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
