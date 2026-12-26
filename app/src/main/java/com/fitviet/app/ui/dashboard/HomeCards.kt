package com.fitviet.app.ui.dashboard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.domain.DayPeriod
import com.fitviet.app.domain.KcalSummary
import com.fitviet.app.domain.TodayMonthlyPlanCard
import com.fitviet.app.domain.UpcomingReminder
import com.fitviet.app.domain.WeekDayCell
import com.fitviet.app.domain.WeekDayCellState
import com.fitviet.app.domain.WeeklyRing
import com.fitviet.app.domain.avatarInitials
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.profile.AvatarStyle
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.formatCompactKg
import com.fitviet.app.util.longLabelRes
import com.fitviet.app.util.sessionLabelText
import com.fitviet.app.util.shortLabelRes
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Home header: date line, a greeting phrased for the time of day, and the profile avatar
 * (initials, or a person glyph while no name is set — never a "?"). */
@Composable
internal fun HomeHeader(today: LocalDate, period: DayPeriod, displayName: String, avatarId: Int, onAvatarClick: () -> Unit) {
    // P1-13: takes the date and day period, not a LocalDateTime: `now` differs on every
    // recomposition of Home, which made this header recompose with every card update.
    val name = displayName.trim()
    val greeting = if (name.isEmpty()) {
        stringResource(period.greetingRes())
    } else {
        stringResource(period.greetingNamedRes(), name)
    }
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = stringResource(R.string.dashboard_date_line, stringResource(today.dayOfWeek.longLabelRes()), today.dayOfMonth, today.monthValue),
                style = HrType.bodyS,
                color = HrColors.TextLow,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = greeting,
                style = HrType.headlineL,
                color = HrColors.TextHi,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
        }
        HomeAvatar(name = name, avatarId = avatarId, onClick = onAvatarClick)
    }
}

private fun DayPeriod.greetingRes(): Int = when (this) {
    DayPeriod.MORNING -> R.string.w3_home_greeting_morning
    DayPeriod.NOON -> R.string.w3_home_greeting_noon
    DayPeriod.AFTERNOON -> R.string.w3_home_greeting_afternoon
    DayPeriod.EVENING -> R.string.w3_home_greeting_evening
    DayPeriod.NIGHT -> R.string.w3_home_greeting_night
}

private fun DayPeriod.greetingNamedRes(): Int = when (this) {
    DayPeriod.MORNING -> R.string.w3_home_greeting_morning_named
    DayPeriod.NOON -> R.string.w3_home_greeting_noon_named
    DayPeriod.AFTERNOON -> R.string.w3_home_greeting_afternoon_named
    DayPeriod.EVENING -> R.string.w3_home_greeting_evening_named
    DayPeriod.NIGHT -> R.string.w3_home_greeting_night_named
}

@Composable
private fun HomeAvatar(name: String, avatarId: Int, onClick: () -> Unit) {
    val style = AvatarStyle.fromId(avatarId)
    val initials = remember(name) { avatarInitials(name) }
    val label = stringResource(R.string.dashboard_profile_cd)
    Box(
        modifier = Modifier
            .size(Dimens.MinTouchTarget)
            .clip(style.shape)
            .background(style.background)
            .then(style.border?.let { Modifier.border(1.5.dp, it, style.shape) } ?: Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (initials.isEmpty()) {
            Icon(imageVector = FitVietIcons.Person, contentDescription = null, tint = style.content, modifier = Modifier.size(24.dp))
        } else {
            Text(text = initials, style = if (initials.length > 1) HrType.titleS else HrType.titleM, color = style.content, maxLines = 1)
        }
    }
}

/**
 * "Tuần này": a progress ring (sessions in the last 7 days vs the plan's days/week), a status line,
 * streak / PR / volume, and the 7 day circles. One card instead of the old stat tiles + week card.
 */
@Composable
internal fun WeeklyProgressCard(
    ring: WeeklyRing,
    streakDays: Int,
    prCount: Int,
    volumeKg: Double,
    cells: List<WeekDayCell>,
    todayCard: TodayMonthlyPlanCard,
    onOpenProgress: () -> Unit,
) {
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

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            ProgressRing(ring = ring)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = when {
                        ring.target == null -> pluralStringResource(R.plurals.w3_home_ring_no_target, ring.done, ring.done)
                        ring.isComplete && ring.extra > 0 -> stringResource(R.string.w3_home_ring_done_extra, ring.extra)
                        ring.isComplete -> stringResource(R.string.w3_home_ring_done)
                        else -> pluralStringResource(R.plurals.w3_home_ring_remaining, ring.remaining, ring.remaining)
                    },
                    style = HrType.labelM,
                    color = if (ring.isComplete) HrColors.Accent else HrColors.TextHi,
                )
                Row(modifier = Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val mod = Modifier.weight(1f).fillMaxHeight()
                    MiniStat(value = streakDays.toString(), label = stringResource(R.string.dashboard_stat_streak), icon = FitVietIcons.Flame, modifier = mod, accent = streakDays > 0)
                    MiniStat(value = prCount.toString(), label = stringResource(R.string.dashboard_stat_pr), modifier = mod)
                    MiniStat(value = formatCompactKg(volumeKg), label = stringResource(R.string.dashboard_stat_volume_this_week), modifier = mod)
                }
            }
        }

        WeekDaysRow(cells = cells, todayCard = todayCard)
    }
}

@Composable
private fun ProgressRing(ring: WeeklyRing) {
    val reducedMotion = rememberReducedMotion()
    var started by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) { started = true }
    val sweep by animateFloatAsState(
        targetValue = if (started) ring.fraction else 0f,
        animationSpec = tween(if (reducedMotion) 0 else 800),
        label = "weeklyRing",
    )
    val description = if (ring.target != null) {
        stringResource(R.string.w3_home_ring_cd, ring.done, ring.target)
    } else {
        pluralStringResource(R.plurals.w3_home_ring_no_target, ring.done, ring.done)
    }
    val track = HrColors.BarDim
    val progress = HrColors.Accent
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
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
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

@Composable
private fun MiniStat(value: String, label: String, modifier: Modifier = Modifier, icon: ImageVector? = null, accent: Boolean = false) {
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
                Icon(imageVector = icon, contentDescription = null, tint = if (accent) HrColors.Accent else HrColors.TextLow, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(2.dp))
            }
            Text(text = value, style = HrType.titleS, color = if (accent) HrColors.Accent else HrColors.TextHi, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
        val todayCell = cells.lastOrNull()
        val subtitle = when (todayCell?.state) {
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

private data class WeekDayCircleStyle(val bg: Color?, val border: Color, val glyphColor: Color, val glyph: String)

@Composable
private fun WeekDayCircle(cell: WeekDayCell, modifier: Modifier = Modifier) {
    val isToday = cell.state == WeekDayCellState.TODAY_DONE || cell.state == WeekDayCellState.TODAY_PENDING
    val labelColor = if (isToday) HrColors.Accent else HrColors.TextFaint
    val style = when (cell.state) {
        WeekDayCellState.TODAY_DONE -> WeekDayCircleStyle(HrColors.AccentFill, HrColors.AccentFill, HrColors.OnAccent, "✓")
        WeekDayCellState.TODAY_PENDING -> WeekDayCircleStyle(null, HrColors.Accent, HrColors.Accent, "·")
        WeekDayCellState.DONE -> WeekDayCircleStyle(HrColors.SurfaceAccent, HrColors.BorderAccentDim, HrColors.Accent, "✓")
        WeekDayCellState.EMPTY -> WeekDayCircleStyle(null, HrColors.Border, HrColors.TextFaint, "–")
    }
    val dayName = stringResource(cell.date.dayOfWeek.longLabelRes())
    val description = stringResource(
        when (cell.state) {
            WeekDayCellState.TODAY_DONE, WeekDayCellState.DONE -> R.string.dashboard_week_day_done_cd
            WeekDayCellState.TODAY_PENDING -> R.string.dashboard_week_day_pending_cd
            WeekDayCellState.EMPTY -> R.string.dashboard_week_day_empty_cd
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
            Text(text = style.glyph, style = HrType.labelS, color = style.glyphColor)
        }
    }
}

/** One quick action tile: icon in a tinted circle and a short (≤2 line) label. */
internal data class QuickAction(val icon: ImageVector, val labelRes: Int, val onClick: () -> Unit)

@Composable
internal fun QuickActionsRow(actions: List<QuickAction>) {
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        actions.forEach { action ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(HrShapes.CardSmall)
                    .background(HrColors.Surface)
                    .border(1.dp, HrColors.Border, HrShapes.CardSmall)
                    .clickable(role = Role.Button, onClick = action.onClick)
                    .padding(horizontal = 4.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(HrColors.SurfaceAccent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(imageVector = action.icon, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(22.dp))
                }
                Text(
                    text = stringResource(action.labelRes),
                    style = HrType.labelXS,
                    color = HrColors.TextMid,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** "Dinh dưỡng hôm nay": kcal left against the personal target. Going over is shown in a neutral
 * tone (plan §4.5), never red. */
@Composable
internal fun NutritionMiniCard(summary: KcalSummary, onClick: () -> Unit) {
    val over = summary.over > 0
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(HrColors.SurfaceAccent), contentAlignment = Alignment.Center) {
                Icon(imageVector = FitVietIcons.Bowl, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.w3_home_nutrition_title), style = HrType.labelL, color = HrColors.TextHi)
                Text(
                    text = stringResource(R.string.w3_home_nutrition_eaten, summary.eaten, summary.goal),
                    style = HrType.bodyXS,
                    color = HrColors.TextLow,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = (if (over) summary.over else summary.left).toString(),
                    style = HrType.numericS,
                    color = if (over) HrColors.TextMid else HrColors.Accent,
                )
                Text(
                    text = stringResource(if (over) R.string.w3_home_nutrition_over else R.string.w3_home_nutrition_left),
                    style = HrType.caption,
                    color = HrColors.TextLow,
                )
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(HrColors.BarDim)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(summary.fraction)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(if (over) HrColors.TextLow else HrColors.Accent),
            )
        }
    }
}

/** The next armed reminder ("Nhắc tiếp theo: Thứ Ba 07:00"), or an invitation to set one. */
@Composable
internal fun ReminderRow(upcoming: UpcomingReminder?, today: LocalDate, onClick: () -> Unit) {
    val text = if (upcoming == null) {
        stringResource(R.string.w3_home_reminder_none)
    } else {
        val date = upcoming.at.toLocalDate()
        val time = upcoming.at.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm"))
        val day = when (date) {
            today -> stringResource(R.string.w3_home_today)
            today.plusDays(1) -> stringResource(R.string.w3_home_tomorrow)
            else -> stringResource(date.dayOfWeek.longLabelRes())
        }
        stringResource(R.string.w3_home_reminder_next, day, time)
    }
    val label = upcoming?.reminder?.label?.trim().orEmpty()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(imageVector = FitVietIcons.Bell, contentDescription = null, tint = if (upcoming != null) HrColors.Accent else HrColors.TextLow, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = text, style = HrType.labelM, color = HrColors.TextHi)
            if (label.isNotEmpty()) Text(text = label, style = HrType.bodyXS, color = HrColors.TextLow, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(imageVector = FitVietIcons.ChevronRight, contentDescription = null, tint = HrColors.TextFaint, modifier = Modifier.size(18.dp))
    }
}
