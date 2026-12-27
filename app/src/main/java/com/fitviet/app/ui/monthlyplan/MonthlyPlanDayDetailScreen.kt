package com.fitviet.app.ui.monthlyplan

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.ui.exercise.ExerciseThumbnail
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.HrLoading
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.programs.setsRepsText
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.PillShape
import com.fitviet.app.ui.theme.tabular
import com.fitviet.app.util.sessionLabelText
import com.fitviet.app.util.shortLabelRes

/**
 * One day of the monthly plan: its exercises with sets × reps, and the regenerate/swap actions.
 *
 * W2-I — moved to HrType; header shows weekday + date and the day's totals; numbered exercise rows;
 * "Đổi bài" / "Không có dụng cụ này" are real 48dp buttons (they were bare 12sp text links).
 */
@Composable
fun MonthlyPlanDayDetailScreen(
    viewModel: MonthlyPlanDayDetailViewModel,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val messenger = LocalHrMessenger.current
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = uiState.sessionType?.let { sessionLabelText(it) } ?: stringResource(R.string.monthly_plan_rest_day),
                    style = HrType.headlineM,
                    color = HrColors.TextHi,
                    modifier = Modifier.semantics { heading() },
                )
                if (!uiState.isLoading) {
                    val totalSets = uiState.exercises.sumOf { it.targetSets }
                    val date = stringResource(R.string.w2i_plan_day_date, uiState.date.dayOfMonth, uiState.date.monthValue)
                    val meta = if (uiState.exercises.isEmpty()) "" else " · " + stringResource(R.string.w2i_day_meta, uiState.exercises.size, totalSets)
                    Text(
                        text = stringResource(uiState.dayOfWeek.shortLabelRes()) + " " + date + meta,
                        style = HrType.bodyS,
                        color = HrColors.TextLow,
                    )
                }
            }
        }

        when {
            uiState.isLoading -> HrLoading(modifier = Modifier.fillMaxSize().padding(HrDimens.ScreenPaddingHorizontal))
            uiState.isRestDay || uiState.exercises.isEmpty() -> HrEmptyState(
                title = stringResource(R.string.programs_upcoming_rest_day),
                icon = FitVietIcons.Calendar,
                modifier = Modifier.fillMaxSize(),
            )
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = HrDimens.ScreenPaddingHorizontal, end = HrDimens.ScreenPaddingHorizontal, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "action") {
                    if (uiState.isLocked) {
                        LockedBanner()
                    } else {
                        RegenerateDayButton(isRegenerating = uiState.isRegeneratingDay, onClick = viewModel::regenerateDay)
                    }
                }
                itemsIndexed(uiState.exercises, key = { _, item -> item.monthlyPlanExerciseId }) { index, exercise ->
                    ExerciseRow(
                        index = index + 1,
                        item = exercise,
                        locked = uiState.isLocked,
                        isSwapping = exercise.monthlyPlanExerciseId in uiState.swappingExerciseIds,
                        onSwap = { viewModel.swapExercise(exercise.monthlyPlanExerciseId) },
                        onSwapForEquipment = { viewModel.swapExercise(exercise.monthlyPlanExerciseId, avoidEquipment = exercise.exercise.equipment) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseRow(
    index: Int,
    item: MonthlyPlanDayExerciseUi,
    locked: Boolean,
    isSwapping: Boolean,
    onSwap: () -> Unit,
    onSwapForEquipment: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = if (locked) 12.dp else 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.semantics(mergeDescendants = true) {}) {
            Text(
                text = index.toString(),
                style = HrType.labelS.tabular(),
                color = HrColors.Accent,
                textAlign = TextAlign.Center,
                modifier = Modifier.size(26.dp).clip(PillShape).background(HrColors.SurfaceAccent).padding(top = 4.dp),
            )
            ExerciseThumbnail(exercise = item.exercise, size = 44.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(text = item.exercise.nameVi, style = HrType.labelL, color = HrColors.TextHi)
                Text(
                    text = setsRepsText(item.targetSets, item.targetRepsMin, item.targetRepsMax),
                    style = HrType.bodyXS.tabular(),
                    color = HrColors.TextLow,
                )
            }
        }
        if (!locked) {
            FlowRow(modifier = Modifier.padding(start = 82.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ActionPill(
                    icon = FitVietIcons.Swap,
                    label = stringResource(if (isSwapping) R.string.monthly_plan_regenerating else R.string.monthly_plan_exercise_swap),
                    enabled = !isSwapping,
                    onClick = onSwap,
                )
                ActionPill(
                    icon = FitVietIcons.Close,
                    label = stringResource(R.string.monthly_plan_exercise_swap_equipment),
                    enabled = !isSwapping,
                    onClick = onSwapForEquipment,
                )
            }
        }
    }
}

@Composable
private fun ActionPill(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    // 48dp target around a compact pill.
    Box(
        modifier = Modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .clickable(role = Role.Button, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .clip(PillShape)
                .border(1.dp, HrColors.Border, PillShape)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = if (enabled) HrColors.Accent else HrColors.TextFaint, modifier = Modifier.size(14.dp))
            Text(text = label, style = HrType.labelXS, color = if (enabled) HrColors.TextMid else HrColors.TextFaint)
        }
    }
}

@Composable
private fun RegenerateDayButton(isRegenerating: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonCta)
            .border(1.dp, if (isRegenerating) HrColors.BorderSoft else HrColors.BorderAccentDim, HrShapes.ButtonCta)
            .background(if (isRegenerating) HrColors.Surface else HrColors.SurfaceAccent)
            .clickable(role = Role.Button, enabled = !isRegenerating, onClick = onClick)
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(if (isRegenerating) R.string.monthly_plan_regenerating else R.string.monthly_plan_day_regenerate),
            style = HrType.labelM,
            color = if (isRegenerating) HrColors.TextLow else HrColors.Accent,
        )
    }
}

@Composable
private fun LockedBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = FitVietIcons.Shield, contentDescription = null, tint = HrColors.TextLow, modifier = Modifier.size(18.dp))
        Text(text = stringResource(R.string.monthly_plan_day_locked_banner), style = HrType.bodyS, color = HrColors.TextLow)
    }
}
