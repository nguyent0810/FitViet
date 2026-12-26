package com.fitviet.app.ui.dashboard

import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.ui.common.rememberHrHaptics
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.ui.common.overlineCase
import com.fitviet.app.domain.PauseReason
import com.fitviet.app.domain.StreakMilestones
import com.fitviet.app.domain.WeekOutcome
import com.fitviet.app.domain.WeekRecord
import com.fitviet.app.domain.WeekStreak
import com.fitviet.app.domain.WeekStreakState
import com.fitviet.app.ui.common.HrSelectableChip
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.longLabelRes
import java.time.LocalDate

@StringRes
internal fun PauseReason.labelRes(): Int = when (this) {
    PauseReason.SICK -> R.string.w1c_reason_sick
    PauseReason.INJURY -> R.string.w1c_reason_injury
    PauseReason.TRAVEL -> R.string.w1c_reason_travel
    PauseReason.TET -> R.string.w1c_reason_tet
    PauseReason.OTHER -> R.string.w1c_reason_other
}

/** "Thứ Hai 5/1" (en "Monday 1/5"). */
@Composable
internal fun shortDate(date: LocalDate): String =
    stringResource(R.string.w1c_date_short, stringResource(date.dayOfWeek.longLabelRes()), date.dayOfMonth, date.monthValue)

/**
 * W1-C — the week streak explained: current and best streak, buffer weeks and how they are earned,
 * the last 8 weeks, and "Tạm nghỉ" (pick a reason and a length, or end the current pause).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StreakSheet(
    streak: WeekStreakState,
    today: LocalDate,
    onDismiss: () -> Unit,
    onStartPause: (weeks: Int, reason: PauseReason, endLabel: String) -> Unit,
    onEndPause: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = HrColors.Surface) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = Dimens.ScreenPaddingHorizontal)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            StreakHero(streak)
            StatsRow(streak)
            BufferExplainer(streak)
            if (streak.recentWeeks.isNotEmpty()) WeekHistory(streak.recentWeeks)
            PauseSection(streak = streak, today = today, onStartPause = onStartPause, onEndPause = onEndPause)
        }
    }
}

@Composable
private fun StreakHero(streak: WeekStreakState) {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(HrColors.SurfaceAccent)
                .border(1.dp, HrColors.BorderAccentDim, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = FitVietIcons.Flame, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(32.dp))
        }
        Text(
            text = pluralStringResource(R.plurals.w1c_streak_value, streak.weeks, streak.weeks),
            style = HrType.displayM,
            color = if (streak.weeks > 0) HrColors.Accent else HrColors.TextHi,
            modifier = Modifier.padding(top = 10.dp),
        )
        Text(
            text = stringResource(R.string.w1c_sheet_title),
            style = HrType.titleM,
            color = HrColors.TextHi,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = pluralStringResource(R.plurals.w1c_sheet_rule, streak.thisWeek.goal, streak.thisWeek.goal),
            style = HrType.bodyM,
            color = HrColors.TextLow,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp),
        )
        StreakMilestones.next(streak.weeks)?.let { next ->
            Text(
                text = pluralStringResource(R.plurals.w1c_sheet_next_milestone, next, next),
                style = HrType.labelS,
                color = HrColors.Accent,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun StatsRow(streak: WeekStreakState) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SheetStat(
            icon = FitVietIcons.Trophy,
            label = stringResource(R.string.w1c_sheet_best),
            value = pluralStringResource(R.plurals.w1c_streak_value, streak.best, streak.best),
            modifier = Modifier.weight(1f),
        )
        SheetStat(
            icon = FitVietIcons.Shield,
            label = stringResource(R.string.w1c_sheet_buffers),
            value = stringResource(R.string.w1c_sheet_buffers_value, streak.buffers, WeekStreak.MAX_BUFFERS),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SheetStat(icon: ImageVector, label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(HrShapes.CardSmall)
            .background(HrColors.SurfaceAccent.copy(alpha = 0.6f))
            .semantics(mergeDescendants = true) { }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(text = value, style = HrType.titleS, color = HrColors.TextHi)
            Text(text = label, style = HrType.caption, color = HrColors.TextLow)
        }
    }
}

@Composable
private fun BufferExplainer(streak: WeekStreakState) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = stringResource(R.string.w1c_sheet_buffer_explainer), style = HrType.bodyS, color = HrColors.TextMid)
        val toNext = streak.weeksToNextBuffer
        Text(
            text = if (toNext == null) stringResource(R.string.w1c_sheet_buffers_full) else pluralStringResource(R.plurals.w1c_sheet_next_buffer, toNext, toNext),
            style = HrType.labelS,
            color = HrColors.Accent,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeekHistory(weeks: List<WeekRecord>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(text = stringResource(R.string.w1c_sheet_history).overlineCase(), style = HrType.overline, color = HrColors.TextLow)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            weeks.forEach { week -> WeekCell(week, Modifier.weight(1f)) }
            // Keep cell width stable for a short history.
            repeat(WeekStreak.HISTORY_WEEKS - weeks.size) { Spacer(Modifier.weight(1f)) }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LegendItem(WeekOutcome.MET, R.string.w1c_legend_met)
            LegendItem(WeekOutcome.SAVED, R.string.w1c_legend_saved)
            LegendItem(WeekOutcome.FROZEN, R.string.w1c_legend_frozen)
            LegendItem(WeekOutcome.MISSED, R.string.w1c_legend_missed)
        }
    }
}

private data class OutcomeStyle(val bg: Color, val border: Color, val content: Color, val icon: ImageVector?)

@Composable
private fun outcomeStyle(outcome: WeekOutcome): OutcomeStyle = when (outcome) {
    WeekOutcome.MET -> OutcomeStyle(HrColors.AccentFill, HrColors.AccentFill, HrColors.OnAccent, null)
    WeekOutcome.SAVED -> OutcomeStyle(HrColors.SurfaceAccent, HrColors.BorderAccentDim, HrColors.Accent, FitVietIcons.Shield)
    WeekOutcome.FROZEN -> OutcomeStyle(HrColors.SurfaceAccent.copy(alpha = 0.5f), HrColors.Border, HrColors.TextLow, FitVietIcons.Pause)
    WeekOutcome.MISSED -> OutcomeStyle(Color.Transparent, HrColors.Border, HrColors.TextFaint, null)
    WeekOutcome.PENDING -> OutcomeStyle(Color.Transparent, HrColors.Accent, HrColors.Accent, null)
}

@Composable
private fun WeekCell(week: WeekRecord, modifier: Modifier = Modifier) {
    val style = outcomeStyle(week.outcome)
    val description = stringResource(R.string.w1c_week_cd, shortDate(week.monday), week.sessions, week.required)
    Column(modifier = modifier.clearAndSetSemantics { contentDescription = description }, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(HrShapes.CardSmall)
                .background(style.bg)
                .border(1.5.dp, style.border, HrShapes.CardSmall),
            contentAlignment = Alignment.Center,
        ) {
            if (style.icon != null) {
                Icon(imageVector = style.icon, contentDescription = null, tint = style.content, modifier = Modifier.size(16.dp))
            } else {
                Text(text = week.sessions.toString(), style = HrType.labelM, color = style.content)
            }
        }
        Text(
            text = "${week.monday.dayOfMonth}/${week.monday.monthValue}",
            style = HrType.caption,
            color = if (week.outcome == WeekOutcome.PENDING) HrColors.Accent else HrColors.TextFaint,
            maxLines = 1,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun LegendItem(outcome: WeekOutcome, @StringRes label: Int) {
    val style = outcomeStyle(outcome)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(style.bg)
                .border(1.dp, style.border, CircleShape),
        )
        Spacer(Modifier.width(4.dp))
        Text(text = stringResource(label), style = HrType.caption, color = HrColors.TextLow)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PauseSection(
    streak: WeekStreakState,
    today: LocalDate,
    onStartPause: (weeks: Int, reason: PauseReason, endLabel: String) -> Unit,
    onEndPause: () -> Unit,
) {
    val haptics = rememberHrHaptics()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Bg)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val pause = streak.activePause
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = FitVietIcons.Pause, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(if (pause != null) R.string.w1c_pause_active_title else R.string.w1c_pause_title),
                style = HrType.titleS,
                color = HrColors.TextHi,
                modifier = Modifier.semantics { heading() },
            )
        }
        if (pause != null) {
            Text(
                text = stringResource(R.string.w1c_pause_active_body, stringResource(pause.reason.labelRes()), shortDate(pause.end)),
                style = HrType.bodyM,
                color = HrColors.TextMid,
            )
            SheetButton(text = stringResource(R.string.w1c_pause_end), onClick = {
                haptics.perform(HapticEvent.Confirm)
                onEndPause()
            })
            return@Column
        }

        Text(text = stringResource(R.string.w1c_pause_body), style = HrType.bodyS, color = HrColors.TextMid)
        var expanded by rememberSaveable { mutableStateOf(false) }
        var reason by rememberSaveable { mutableStateOf(PauseReason.SICK) }
        var weeks by rememberSaveable { mutableIntStateOf(WeekStreak.PAUSE_LENGTH_WEEKS.first()) }
        val endLabel = shortDate(WeekStreak.newPause(today, weeks, reason).end)
        AnimatedVisibility(visible = expanded, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = stringResource(R.string.w1c_pause_reason_label).overlineCase(), style = HrType.overline, color = HrColors.TextLow)
                FlowRow(modifier = Modifier.selectableGroup()) {
                    PauseReason.entries.forEach { option ->
                        HrSelectableChip(label = stringResource(option.labelRes()), selected = reason == option, onClick = { reason = option })
                    }
                }
                Text(text = stringResource(R.string.w1c_pause_length_label).overlineCase(), style = HrType.overline, color = HrColors.TextLow)
                FlowRow(modifier = Modifier.selectableGroup()) {
                    WeekStreak.PAUSE_LENGTH_WEEKS.forEach { option ->
                        HrSelectableChip(
                            label = pluralStringResource(R.plurals.w1c_pause_weeks, option, option),
                            selected = weeks == option,
                            onClick = { weeks = option },
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.w1c_pause_until, endLabel),
                    style = HrType.bodyS,
                    color = HrColors.TextLow,
                )
            }
        }
        SheetButton(
            text = stringResource(if (expanded) R.string.w1c_pause_start else R.string.w1c_pause_title),
            filled = expanded,
            onClick = {
                if (expanded) {
                    haptics.perform(HapticEvent.Confirm)
                    onStartPause(weeks, reason, endLabel)
                } else {
                    expanded = true
                }
            },
        )
    }
}

@Composable
private fun SheetButton(text: String, onClick: () -> Unit, filled: Boolean = true) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .pressScale(onClick = onClick)
            .clip(HrShapes.ButtonCta)
            .background(if (filled) HrColors.AccentFill else Color.Transparent)
            .then(if (filled) Modifier else Modifier.border(1.dp, HrColors.BorderAccentDim, HrShapes.ButtonCta)),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = HrType.button, color = if (filled) HrColors.OnAccent else HrColors.Accent)
    }
}
