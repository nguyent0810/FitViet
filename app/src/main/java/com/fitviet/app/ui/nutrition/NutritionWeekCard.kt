package com.fitviet.app.ui.nutrition

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.domain.NutritionTargets
import com.fitviet.app.domain.NutritionWeekDay
import com.fitviet.app.domain.NutritionWeekSummary
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.formatVi
import com.fitviet.app.util.longLabelRes
import com.fitviet.app.util.shortLabelRes
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val WEEK_DAY_MONTH: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")
private val BarAreaHeight = 84.dp

/**
 * W2-J "Tuần này": average kcal and protein over the days that were logged, how many days were
 * logged, and a bar per day against the kcal target. Tapping a day opens it. Deliberately calm: no
 * red anywhere, an unlogged day is a dashed outline (unknown), never a zero bar.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NutritionWeekCard(
    week: NutritionWeekSummary,
    selectedDay: Long,
    todayEpochDay: Long,
    targets: NutritionTargets,
    onSelectDay: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = if (week.contains(todayEpochDay)) {
        stringResource(R.string.w2j_week_title_this)
    } else {
        stringResource(
            R.string.w2j_week_title_range,
            LocalDate.ofEpochDay(week.weekStart).format(WEEK_DAY_MONTH),
            LocalDate.ofEpochDay(week.weekEnd).format(WEEK_DAY_MONTH),
        )
    }
    val summaryCd = if (week.avgKcal != null && week.avgProteinG != null) {
        stringResource(R.string.w2j_week_summary_cd, title, week.loggedDays, week.elapsedDays, formatVi(week.avgKcal), week.avgProteinG)
    } else {
        stringResource(R.string.w2j_week_summary_empty_cd, title)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics {
                    heading()
                    contentDescription = summaryCd
                },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(text = title, style = HrType.titleS, color = HrColors.TextHi)
            LoggedDaysPill(logged = week.loggedDays, elapsed = week.elapsedDays)
        }
        Row(
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics { },
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            WeekStat(
                label = stringResource(R.string.w2j_week_avg_kcal_label),
                value = week.avgKcal?.let { stringResource(R.string.w2j_week_avg_kcal, formatVi(it)) },
                target = stringResource(R.string.w2j_week_of_target, formatVi(targets.kcal)),
                modifier = Modifier.weight(1f),
            )
            WeekStat(
                label = stringResource(R.string.w2j_week_avg_protein_label),
                value = week.avgProteinG?.let { stringResource(R.string.w2j_week_avg_protein, it) },
                target = stringResource(R.string.w2j_week_of_target_g, targets.proteinG),
                modifier = Modifier.weight(1f),
            )
        }
        WeekBars(week = week, selectedDay = selectedDay, targetKcal = targets.kcal, onSelectDay = onSelectDay)
        Text(text = stringResource(R.string.w2j_week_footnote), style = HrType.caption, color = HrColors.TextFaint)
    }
}

@Composable
private fun LoggedDaysPill(logged: Int, elapsed: Int) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(HrColors.SurfaceAccent)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(FitVietIcons.Check, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(14.dp))
        Text(text = stringResource(R.string.w2j_week_logged, logged, elapsed), style = HrType.labelXS, color = HrColors.Accent, maxLines = 1)
    }
}

@Composable
private fun WeekStat(label: String, value: String?, target: String, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(HrShapes.CardSmall)
            .background(HrColors.SurfaceInput)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(text = label, style = HrType.caption, color = HrColors.TextLow, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            text = value ?: stringResource(R.string.w2j_week_none_value),
            style = HrType.numericS,
            color = HrColors.TextHi,
            maxLines = 1,
        )
        Text(text = target, style = HrType.caption, color = HrColors.TextFaint, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun WeekBars(week: NutritionWeekSummary, selectedDay: Long, targetKcal: Int, onSelectDay: (Long) -> Unit) {
    val reducedMotion = rememberReducedMotion()
    val growth = remember(week.weekStart) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(week.weekStart, reducedMotion) {
        if (reducedMotion) {
            growth.snapTo(1f)
        } else {
            growth.animateTo(1f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow))
        }
    }
    // The top of the scale leaves room above the target line, and grows for a big day.
    val scaleTop = maxOf(targetKcal * 1.25f, (week.days.maxOfOrNull { it.kcal } ?: 0) * 1.05f, 1f)
    val targetFraction = (targetKcal / scaleTop).coerceIn(0f, 1f)
    val guide = HrColors.TextFaint
    Box(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            week.days.forEach { day ->
                DayBar(
                    day = day,
                    fraction = (day.kcal / scaleTop).coerceIn(0f, 1f) * growth.value,
                    selected = day.epochDay == selectedDay,
                    onClick = { onSelectDay(day.epochDay) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        // Dashed target line across the bar area (decorative: the target is spelled out in the stats above).
        Canvas(modifier = Modifier.fillMaxWidth().height(BarAreaHeight)) {
            val y = size.height * (1f - targetFraction)
            drawLine(
                color = guide,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())),
            )
        }
    }
}

@Composable
private fun DayBar(day: NutritionWeekDay, fraction: Float, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val haptics = LocalHapticFeedback.current
    val date = LocalDate.ofEpochDay(day.epochDay)
    val longDay = stringResource(date.dayOfWeek.longLabelRes())
    val cd = when {
        day.isFuture -> stringResource(R.string.w2j_week_day_future_cd, longDay)
        !day.logged -> stringResource(R.string.w2j_week_day_empty_cd, longDay)
        else -> stringResource(R.string.w2j_week_day_cd, longDay, formatVi(day.kcal), day.proteinG)
    }
    val barShape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 3.dp, bottomEnd = 3.dp)
    val border = HrColors.Border
    Column(
        modifier = modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonSmall)
            .clickable(enabled = !day.isFuture, role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onClick()
            }
            .semantics(mergeDescendants = true) {
                contentDescription = cd
                this.selected = selected
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().height(BarAreaHeight),
            contentAlignment = Alignment.BottomCenter,
        ) {
            when {
                day.logged -> Box(
                    modifier = Modifier
                        .width(18.dp)
                        .fillMaxHeight(fraction.coerceAtLeast(0.04f))
                        .clip(barShape)
                        .background(if (selected) HrColors.AccentFill else HrColors.Accent.copy(alpha = 0.55f)),
                )
                !day.isFuture -> Canvas(modifier = Modifier.width(18.dp).height(10.dp)) {
                    // Not logged: a dashed stub, "unknown" rather than a zero.
                    drawRoundRect(
                        color = border,
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())),
                        ),
                    )
                }
                else -> Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(border))
            }
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (selected) HrColors.SurfaceAccent else androidx.compose.ui.graphics.Color.Transparent)
                .padding(horizontal = 6.dp, vertical = 2.dp),
        ) {
            Text(
                text = stringResource(date.dayOfWeek.shortLabelRes()),
                style = HrType.caption,
                color = when {
                    selected -> HrColors.Accent
                    day.isFuture -> HrColors.TextFaint
                    else -> HrColors.TextLow
                },
                maxLines = 1,
            )
        }
    }
}

/**
 * W2-J — the gentle first-visit prompt that replaced the body-profile sheet opening by itself (it
 * covered "Thêm nhanh" on the very first visit). "Bắt đầu" opens the sheet, "Để sau" hides the card
 * for good; the targets row below the ring keeps offering "Cá nhân hoá ›".
 */
@Composable
internal fun ProfilePromptCard(defaultKcal: Int, onStart: () -> Unit, onLater: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.SurfaceAccent)
            .border(1.dp, HrColors.BorderAccentDim, HrShapes.CardRegular)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.semantics(mergeDescendants = true) { },
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(HrColors.AccentFill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(FitVietIcons.Person, contentDescription = null, tint = HrColors.OnAccent, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.w2j_prompt_title),
                    style = HrType.titleS,
                    color = HrColors.TextHi,
                    modifier = Modifier.semantics { heading() },
                )
                Text(text = stringResource(R.string.w2j_prompt_body, formatVi(defaultKcal)), style = HrType.bodyS, color = HrColors.TextMid)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonSmall)
                    .background(HrColors.AccentFill)
                    .clickable(role = Role.Button, onClick = onStart)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = stringResource(R.string.w2j_prompt_start), style = HrType.labelM, color = HrColors.OnAccent, maxLines = 1)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonSmall)
                    .clickable(role = Role.Button, onClick = onLater)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = stringResource(R.string.w2j_prompt_later), style = HrType.labelM, color = HrColors.TextMid, maxLines = 1)
            }
        }
    }
}
