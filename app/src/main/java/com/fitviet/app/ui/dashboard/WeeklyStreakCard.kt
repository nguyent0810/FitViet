package com.fitviet.app.ui.dashboard

import com.fitviet.app.ui.theme.Motion
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.domain.TodayMonthlyPlanCard
import com.fitviet.app.domain.WeekDayCell
import com.fitviet.app.domain.WeekDayCellState
import com.fitviet.app.domain.WeekOutcome
import com.fitviet.app.domain.WeekStreakState
import com.fitviet.app.domain.WeeklyRing
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.formatCompactKg
import com.fitviet.app.util.longLabelRes
import com.fitviet.app.util.sessionLabelText
import com.fitviet.app.util.shortLabelRes

/**
 * "Tuần này" (W1-C): the calendar week against the weekly goal, the shared week streak, PRs and
 * volume this week, and the Monday–Sunday circles. Before the first session the three stats are
 * replaced by one line; while paused ("Tạm nghỉ") a banner with "Tập lại" sits on top and the ring
 * dims. Tapping the streak opens [StreakSheet].
 */
@Composable
internal fun WeeklyStreakCard(
    streak: WeekStreakState,
    prCount: Int,
    volumeKg: Double,
    cells: List<WeekDayCell>,
    todayCard: TodayMonthlyPlanCard,
    onOpenProgress: () -> Unit,
    onOpenStreak: () -> Unit,
    onResume: () -> Unit,
) {
    val week = streak.thisWeek
    val ring = WeeklyRing.of(done = week.sessions, target = week.target)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.dashboard_week_card_title),
                style = HrType.titleM,
                color = HrColors.TextHi,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            Row(
                modifier = Modifier
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonSmall)
                    .clickable(role = Role.Button, onClick = onOpenProgress)
                    .padding(start = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = stringResource(R.string.w3_home_see_progress), style = HrType.labelS, color = HrColors.Accent)
                Icon(imageVector = FitVietIcons.ChevronRight, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(16.dp))
            }
        }

        AnimatedVisibility(
            visible = streak.activePause != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            streak.activePause?.let { pause -> PausedBanner(reasonRes = pause.reason.labelRes(), endText = shortDate(pause.end), onResume = onResume) }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            WeekRing(ring = ring, dimmed = streak.isPaused)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val met = week.outcome == WeekOutcome.MET
                Text(
                    text = statusText(streak, ring),
                    style = HrType.labelM,
                    color = if (met) HrColors.Accent else HrColors.TextHi,
                )
                if (streak.hasHistory) {
                    Row(modifier = Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val mod = Modifier.weight(1f).fillMaxHeight()
                        StreakTile(weeks = streak.weeks, buffers = streak.buffers, onClick = onOpenStreak, modifier = mod)
                        MiniStat(value = prCount.toString(), label = stringResource(R.string.w1c_stat_pr), modifier = mod)
                        MiniStat(value = formatCompactKg(volumeKg), label = stringResource(R.string.w1c_stat_volume), modifier = mod)
                    }
                } else {
                    Text(
                        text = stringResource(R.string.w1c_first_session_unlock),
                        style = HrType.bodyS,
                        color = HrColors.TextLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(HrShapes.CardSmall)
                            .background(HrColors.SurfaceAccent.copy(alpha = 0.6f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }
        }

        WeekDaysRow(cells = cells, todayCard = todayCard)
    }
}

@Composable
private fun statusText(streak: WeekStreakState, ring: WeeklyRing): String {
    val week = streak.thisWeek
    return when {
        !streak.hasHistory -> pluralStringResource(R.plurals.w1c_ring_new, week.goal, week.goal)
        week.outcome == WeekOutcome.MET && ring.extra > 0 -> stringResource(R.string.w1c_ring_met_extra, ring.extra)
        week.outcome == WeekOutcome.MET -> stringResource(R.string.w1c_ring_met)
        streak.isPaused || week.outcome == WeekOutcome.FROZEN -> stringResource(R.string.w1c_ring_paused)
        !week.reachable && streak.buffers > 0 -> stringResource(R.string.w1c_ring_unreachable_buffer)
        !week.reachable -> stringResource(R.string.w1c_ring_unreachable)
        else -> pluralStringResource(R.plurals.w1c_ring_remaining, week.remaining, week.remaining)
    }
}

@Composable
private fun PausedBanner(reasonRes: Int, endText: String, onResume: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardSmall)
            .background(HrColors.SurfaceAccent)
            .border(1.dp, HrColors.BorderAccentDim, HrShapes.CardSmall)
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = FitVietIcons.Pause, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(18.dp))
        Text(
            text = stringResource(R.string.w1c_paused_chip, stringResource(reasonRes), endText),
            style = HrType.labelS,
            color = HrColors.TextHi,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp, vertical = 8.dp),
        )
        Box(
            modifier = Modifier
                .heightIn(min = Dimens.MinTouchTarget)
                .clip(HrShapes.ButtonSmall)
                .clickable(role = Role.Button, onClick = onResume)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = stringResource(R.string.w1c_resume), style = HrType.labelM, color = HrColors.Accent)
        }
    }
}

@Composable
private fun WeekRing(ring: WeeklyRing, dimmed: Boolean) {
    val reducedMotion = rememberReducedMotion()
    var started by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) { started = true }
    val sweep by animateFloatAsState(
        targetValue = if (started) ring.fraction else 0f,
        animationSpec = Motion.tweenOrSnap(Motion.Duration.ExtraLong2, Motion.Easing.Emphasized, reduced = reducedMotion),
        label = "weeklyRing",
    )
    val description = stringResource(R.string.w1c_ring_cd, ring.done, ring.target ?: 0)
    val track = HrColors.BarDim
    val progress = if (dimmed) HrColors.TextLow else HrColors.Accent
    Box(
        modifier = Modifier.size(96.dp).clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 10.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(track, startAngle = -90f, sweepAngle = 360f, useCenter = false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(stroke))
            if (sweep > 0f) {
                drawArc(progress, startAngle = -90f, sweepAngle = 360f * sweep, useCenter = false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.alpha(if (dimmed) 0.7f else 1f)) {
            Text(
                text = if (ring.target != null) "${ring.done}/${ring.target}" else ring.done.toString(),
                style = HrType.numericS,
                color = HrColors.TextHi,
                maxLines = 1,
            )
            Text(text = stringResource(R.string.w3_home_ring_unit), style = HrType.caption, color = HrColors.TextLow, maxLines = 1)
        }
    }
}

/** The streak tile: flame + "N tuần", banked buffer weeks as small shields, opens [StreakSheet]. */
@Composable
private fun StreakTile(weeks: Int, buffers: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val accent = weeks > 0
    val description = stringResource(R.string.w1c_streak_tile_cd, weeks, buffers)
    Column(
        modifier = modifier
            .clip(HrShapes.CardSmall)
            .background(if (accent) HrColors.SurfaceAccent else HrColors.SurfaceAccent.copy(alpha = 0.6f))
            .then(if (accent) Modifier.border(1.dp, HrColors.BorderAccentDim, HrShapes.CardSmall) else Modifier)
            .clickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
            }
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = FitVietIcons.Flame, contentDescription = null, tint = if (accent) HrColors.Accent else HrColors.TextLow, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(2.dp))
            AnimatedContent(
                targetState = weeks,
                transitionSpec = { fadeIn(Motion.tweenOrSnap(Motion.Duration.Short4)) togetherWith fadeOut(Motion.tweenOrSnap(Motion.Duration.Short2)) },
                label = "streakWeeks",
            ) { value ->
                Text(text = value.toString(), style = HrType.titleS, color = if (accent) HrColors.Accent else HrColors.TextHi, maxLines = 1)
            }
            if (buffers > 0) {
                Spacer(Modifier.width(4.dp))
                repeat(buffers) {
                    Icon(imageVector = FitVietIcons.Shield, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(12.dp))
                }
            }
        }
        Text(
            text = stringResource(R.string.dashboard_stat_streak),
            style = HrType.caption,
            color = HrColors.TextLow,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MiniStat(value: String, label: String, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Column(
        modifier = modifier
            .clip(HrShapes.CardSmall)
            .background(HrColors.SurfaceAccent.copy(alpha = 0.6f))
            .semantics(mergeDescendants = true) { }
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, tint = HrColors.TextLow, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(2.dp))
            }
            Text(text = value, style = HrType.titleS, color = HrColors.TextHi, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(text = label, style = HrType.caption, color = HrColors.TextLow, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun WeekDaysRow(cells: List<WeekDayCell>, todayCard: TodayMonthlyPlanCard) {
    if (cells.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            cells.forEach { cell -> WeekDayCircle(cell = cell, modifier = Modifier.weight(1f)) }
        }
        val subtitle = when (cells.firstOrNull { it.state == WeekDayCellState.TODAY_DONE || it.state == WeekDayCellState.TODAY_PENDING }?.state) {
            WeekDayCellState.TODAY_DONE -> stringResource(R.string.dashboard_week_detail_done)
            WeekDayCellState.TODAY_PENDING -> {
                val sessionType = when (todayCard) {
                    is TodayMonthlyPlanCard.Training -> todayCard.sessionType
                    is TodayMonthlyPlanCard.Unavailable -> todayCard.sessionType
                    else -> null
                }
                if (sessionType != null) stringResource(R.string.dashboard_week_detail_pending, sessionLabelText(sessionType)) else stringResource(R.string.dashboard_week_detail_no_session)
            }
            else -> null
        }
        if (subtitle != null) {
            Text(text = subtitle, style = HrType.bodyXS, color = HrColors.TextLow, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

private data class WeekDayCircleStyle(val bg: Color?, val border: Color, val glyphColor: Color, val glyph: String?, val icon: ImageVector? = null)

@Composable
private fun WeekDayCircle(cell: WeekDayCell, modifier: Modifier = Modifier) {
    val isToday = cell.state == WeekDayCellState.TODAY_DONE || cell.state == WeekDayCellState.TODAY_PENDING
    val labelColor = if (isToday) HrColors.Accent else HrColors.TextFaint
    val style = when (cell.state) {
        WeekDayCellState.TODAY_DONE -> WeekDayCircleStyle(HrColors.AccentFill, HrColors.AccentFill, HrColors.OnAccent, "✓")
        WeekDayCellState.TODAY_PENDING -> WeekDayCircleStyle(null, HrColors.Accent, HrColors.Accent, "·")
        WeekDayCellState.DONE -> WeekDayCircleStyle(HrColors.SurfaceAccent, HrColors.BorderAccentDim, HrColors.Accent, "✓")
        WeekDayCellState.EMPTY -> WeekDayCircleStyle(null, HrColors.Border, HrColors.TextFaint, "–")
        WeekDayCellState.UPCOMING -> WeekDayCircleStyle(null, HrColors.BorderSoft, HrColors.TextFaint, null)
        WeekDayCellState.PAUSED -> WeekDayCircleStyle(HrColors.SurfaceAccent.copy(alpha = 0.5f), HrColors.Border, HrColors.TextLow, null, FitVietIcons.Pause)
    }
    val dayName = stringResource(cell.date.dayOfWeek.longLabelRes())
    val description = stringResource(
        when (cell.state) {
            WeekDayCellState.TODAY_DONE, WeekDayCellState.DONE -> R.string.dashboard_week_day_done_cd
            WeekDayCellState.TODAY_PENDING -> R.string.dashboard_week_day_pending_cd
            WeekDayCellState.EMPTY -> R.string.dashboard_week_day_empty_cd
            WeekDayCellState.UPCOMING -> R.string.w1c_day_upcoming_cd
            WeekDayCellState.PAUSED -> R.string.w1c_day_paused_cd
        },
        dayName,
    )
    Column(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(cell.date.dayOfWeek.shortLabelRes()),
            style = HrType.caption,
            color = labelColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        // Up to 34dp but never wider than the cell, kept circular by aspectRatio.
        Box(
            modifier = Modifier
                .widthIn(max = 34.dp)
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(CircleShape)
                .background(style.bg ?: Color.Transparent)
                .border(1.5.dp, style.border, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            when {
                style.icon != null -> Icon(imageVector = style.icon, contentDescription = null, tint = style.glyphColor, modifier = Modifier.size(14.dp))
                style.glyph != null -> Text(text = style.glyph, style = HrType.labelS, color = style.glyphColor)
            }
        }
    }
}
