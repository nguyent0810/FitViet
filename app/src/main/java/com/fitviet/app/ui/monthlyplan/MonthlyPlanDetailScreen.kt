package com.fitviet.app.ui.monthlyplan

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.domain.PlanPhase
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.HrLoading
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.programs.splitTemplateLabelRes
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.PillShape
import com.fitviet.app.util.sessionLabelText
import com.fitviet.app.util.shortLabelRes

/**
 * The full month: every week (phase named, the deload week marked, the current week highlighted) and
 * every day (date, session in Vietnamese, done/today/locked state), plus per-week and whole-month
 * regenerate. Reached from the Giáo án tab's "Xem cả tháng" and from a program's "Mở lịch tháng".
 *
 * W2-I — moved to HrType; header with plan progress; regenerating asks first (it used to run on a
 * single tap); "locked" feedback goes through the app messenger.
 */
@Composable
fun MonthlyPlanDetailScreen(
    viewModel: MonthlyPlanDetailViewModel,
    onBack: () -> Unit,
    onDayClick: (dayId: Long) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val messenger = LocalHrMessenger.current
    var confirmMonth by rememberSaveable { mutableStateOf(false) }
    var confirmWeek by rememberSaveable { mutableStateOf<Long?>(null) }

    LaunchedEffect(uiState.lockedActionMessage) {
        if (uiState.lockedActionMessage) {
            messenger.show(R.string.monthly_plan_locked_message)
            viewModel.dismissLockedMessage()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(HrColors.Bg)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HrBackChip(onClick = onBack)
            Text(
                text = stringResource(R.string.monthly_plan_detail_title),
                style = HrType.headlineM,
                color = HrColors.TextHi,
                modifier = Modifier.semantics { heading() },
            )
        }

        when {
            uiState.isLoading -> HrLoading(modifier = Modifier.fillMaxSize().padding(HrDimens.ScreenPaddingHorizontal))
            uiState.planId == null -> HrEmptyState(
                title = stringResource(R.string.monthly_plan_empty),
                body = stringResource(R.string.w2i_plan_empty_body),
                icon = FitVietIcons.Calendar,
                actionLabel = stringResource(R.string.common_back),
                onAction = onBack,
                modifier = Modifier.fillMaxSize(),
            )
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = HrDimens.ScreenPaddingHorizontal, end = HrDimens.ScreenPaddingHorizontal, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(HrDimens.CardGapVertical),
            ) {
                item(key = "header") {
                    PlanHeader(
                        splitLabel = uiState.splitTemplate?.let { stringResource(splitTemplateLabelRes(it)) }.orEmpty(),
                        weeks = uiState.weeks.size,
                        completed = uiState.completedSessions,
                        total = uiState.totalSessions,
                    )
                }
                items(uiState.weeks, key = { it.weekId }) { week ->
                    WeekCard(
                        week = week,
                        isRegenerating = uiState.isRegeneratingMonth || week.weekId in uiState.regeneratingWeekIds,
                        onRegenerateWeek = { confirmWeek = week.weekId },
                        onDayClick = onDayClick,
                    )
                }
                item(key = "regenerate-month") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Dimens.MinTouchTarget)
                            .clip(HrShapes.ButtonCta)
                            .border(1.dp, HrColors.Border, HrShapes.ButtonCta)
                            .clickable(role = Role.Button, enabled = !uiState.isRegeneratingMonth) { confirmMonth = true }
                            .padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(if (uiState.isRegeneratingMonth) R.string.monthly_plan_regenerating else R.string.monthly_plan_regenerate_month),
                            style = HrType.labelM,
                            color = if (uiState.isRegeneratingMonth) HrColors.TextFaint else HrColors.TextMid,
                        )
                    }
                }
            }
        }
    }

    if (confirmMonth) {
        ConfirmRegenerate(
            title = stringResource(R.string.w2i_plan_regen_month_title),
            body = stringResource(R.string.w2i_plan_regen_month_body),
            onConfirm = {
                confirmMonth = false
                viewModel.regenerateMonth()
            },
            onDismiss = { confirmMonth = false },
        )
    }
    confirmWeek?.let { weekId ->
        val weekNumber = (uiState.weeks.firstOrNull { it.weekId == weekId }?.weekIndex ?: 0) + 1
        ConfirmRegenerate(
            title = stringResource(R.string.w2i_plan_regen_week_title, weekNumber),
            body = stringResource(R.string.w2i_plan_regen_week_body),
            onConfirm = {
                confirmWeek = null
                viewModel.regenerateWeek(weekId)
            },
            onDismiss = { confirmWeek = null },
        )
    }
}

@Composable
private fun ConfirmRegenerate(title: String, body: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = { Text(text = body) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(text = stringResource(R.string.w2i_plan_regen_confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(text = stringResource(R.string.w2i_cancel)) } },
    )
}

@Composable
private fun PlanHeader(splitLabel: String, weeks: Int, completed: Int, total: Int) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardHero)
            .background(Brush.linearGradient(listOf(HrColors.GradientCardStart, HrColors.GradientCardEnd), start = Offset(0f, 0f)))
            .border(1.dp, HrColors.BorderGradient, HrShapes.CardHero)
            .padding(18.dp)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = stringResource(R.string.w2i_plan_overline, splitLabel, weeks).uppercase(), style = HrType.overline, color = HrColors.Accent)
        Text(text = stringResource(R.string.w2i_plan_progress, completed, total), style = HrType.titleL, color = HrColors.TextHi)
        val fraction = if (total > 0) completed.toFloat() / total else 0f
        Box(modifier = Modifier.fillMaxWidth().height(6.dp).clip(PillShape).background(HrColors.Border)) {
            Box(modifier = Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(6.dp).clip(PillShape).background(HrColors.Accent))
        }
    }
}

@Composable
private fun WeekCard(
    week: MonthlyPlanWeekUi,
    isRegenerating: Boolean,
    onRegenerateWeek: () -> Unit,
    onDayClick: (Long) -> Unit,
) {
    val deload = week.phase == PlanPhase.DELOAD
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(if (week.isCurrent) 1.5.dp else 1.dp, if (week.isCurrent) HrColors.Accent else HrColors.Border, HrShapes.CardRegular)
            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f).padding(top = 6.dp, end = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.monthly_plan_week_label, week.weekIndex + 1),
                        style = HrType.titleS,
                        color = HrColors.TextHi,
                        modifier = Modifier.semantics { heading() },
                    )
                    PhaseChip(phase = week.phase)
                    if (week.isCurrent) {
                        Text(text = stringResource(R.string.w2i_plan_this_week), style = HrType.labelXS, color = HrColors.Accent, maxLines = 1)
                    }
                }
                if (deload) {
                    Text(text = stringResource(R.string.w2i_detail_deload_hint), style = HrType.bodyXS, color = HrColors.TextLow)
                }
            }
            Text(
                text = stringResource(if (isRegenerating) R.string.monthly_plan_regenerating else R.string.monthly_plan_regenerate_week),
                style = HrType.labelXS,
                color = if (isRegenerating) HrColors.TextFaint else HrColors.Accent,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clickable(role = Role.Button, enabled = !isRegenerating, onClick = onRegenerateWeek)
                    .padding(horizontal = 8.dp, vertical = 15.dp),
            )
        }
        Column(modifier = Modifier.padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            week.days.forEach { day -> DayRow(day = day, onClick = { onDayClick(day.dayId) }) }
        }
    }
}

@Composable
private fun PhaseChip(phase: PlanPhase) {
    val deload = phase == PlanPhase.DELOAD
    Text(
        text = stringResource(phaseLabelRes(phase)),
        style = HrType.labelXS,
        color = if (deload) HrColors.OnAccent else HrColors.TextMid,
        maxLines = 1,
        modifier = Modifier
            .clip(PillShape)
            .background(if (deload) HrColors.AccentFill else HrColors.SurfaceInput)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
private fun DayRow(day: MonthlyPlanDayUi, onClick: () -> Unit) {
    val doneLabel = stringResource(R.string.w2i_plan_done_cd)
    val todayLabel = stringResource(R.string.w2i_plan_today)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardSmall)
            .background(if (day.isToday) HrColors.SurfaceAccent else if (day.isRestDay) HrColors.Surface else HrColors.SurfaceInput)
            .clickable(enabled = !day.isRestDay, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                stateDescription = listOfNotNull(todayLabel.takeIf { day.isToday }, doneLabel.takeIf { day.isCompleted }).joinToString(", ")
            }
            .heightIn(min = if (day.isRestDay) 36.dp else Dimens.MinTouchTarget)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.width(44.dp)) {
            Text(
                text = stringResource(day.dayOfWeek.shortLabelRes()),
                style = HrType.labelXS,
                color = if (day.isToday) HrColors.Accent else HrColors.TextLow,
            )
            Text(
                text = stringResource(R.string.w2i_plan_day_date, day.date.dayOfMonth, day.date.monthValue),
                style = HrType.caption,
                color = HrColors.TextFaint,
            )
        }
        Text(
            text = if (day.isRestDay) stringResource(R.string.monthly_plan_rest_day) else sessionLabelText(day.sessionType),
            style = if (day.isRestDay) HrType.bodyS else HrType.labelL,
            color = if (day.isRestDay) HrColors.TextFaint else HrColors.TextHi,
            modifier = Modifier.weight(1f),
        )
        when {
            day.isCompleted -> Box(
                modifier = Modifier.size(22.dp).clip(PillShape).background(HrColors.AccentFill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = FitVietIcons.Check, contentDescription = null, tint = HrColors.OnAccent, modifier = Modifier.size(14.dp))
            }
            day.isLocked -> Text(
                text = stringResource(R.string.monthly_plan_locked_badge),
                style = HrType.caption,
                color = HrColors.TextFaint,
                modifier = Modifier.clip(HrShapes.CardSmall).background(HrColors.BarDim).padding(horizontal = 6.dp, vertical = 2.dp),
            )
            !day.isRestDay -> Icon(imageVector = FitVietIcons.ChevronRight, contentDescription = null, tint = HrColors.TextFaint, modifier = Modifier.size(16.dp))
        }
    }
}

private fun phaseLabelRes(phase: PlanPhase): Int = when (phase) {
    PlanPhase.BASE -> R.string.monthly_plan_phase_base
    PlanPhase.BUILD -> R.string.monthly_plan_phase_build
    PlanPhase.PEAK -> R.string.monthly_plan_phase_peak
    PlanPhase.DELOAD -> R.string.monthly_plan_phase_deload
}
