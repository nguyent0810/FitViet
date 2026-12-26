package com.fitviet.app.ui.programs

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ProgramEntity
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.longLabelRes
import java.time.LocalDate

/**
 * W2-I — the one confirmation before a program becomes the monthly plan. It says exactly what
 * happens: the new 4-week plan starts today; the current plan (named, with its progress) stops and
 * is replaced; logged workouts, PRs and history stay; everything stays editable. Two ways in: train
 * now (today is always a training day of a fresh plan) or just set it up.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgramStartSheet(
    program: ProgramEntity,
    sessionsPerWeek: Int,
    currentPlan: CurrentPlanUi?,
    /** The current plan came from this same program: the sheet reads "restart", not "switch". */
    isRestart: Boolean,
    isStarting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (trainNow: Boolean) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current
    val title = programTitle(program)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = HrColors.Surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = HrDimens.ScreenPaddingHorizontal)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(
                    when {
                        currentPlan == null -> R.string.w2i_start_title_new
                        isRestart -> R.string.w2i_start_title_restart
                        else -> R.string.w2i_start_title_switch
                    },
                    title,
                ),
                style = HrType.titleL,
                color = HrColors.TextHi,
                modifier = Modifier.semantics { heading() },
            )
            val today = stringResource(LocalDate.now().dayOfWeek.longLabelRes())
            Point(icon = FitVietIcons.Calendar, text = stringResource(R.string.w2i_start_point_new_plan, sessionsPerWeek, today))
            if (currentPlan != null) {
                Point(
                    icon = FitVietIcons.Swap,
                    text = stringResource(
                        R.string.w2i_start_point_replace,
                        stringResource(splitTemplateLabelRes(currentPlan.splitTemplate)),
                        currentPlan.currentWeek,
                        currentPlan.totalWeeks,
                        currentPlan.completedSessions,
                        currentPlan.totalSessions,
                    ),
                    emphasized = true,
                )
                Point(icon = FitVietIcons.Shield, text = stringResource(R.string.w2i_start_point_keep))
            }
            Point(icon = FitVietIcons.Pencil, text = stringResource(R.string.w2i_start_point_editable))

            Column(modifier = Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimaryButton(
                    label = stringResource(if (isStarting) R.string.w2i_start_generating else R.string.w2i_start_now),
                    enabled = !isStarting,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        onConfirm(true)
                    },
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .clip(HrShapes.ButtonCta)
                        .border(1.dp, HrColors.Border, HrShapes.ButtonCta)
                        .clickable(role = Role.Button, enabled = !isStarting) {
                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                            onConfirm(false)
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = stringResource(R.string.w2i_start_later), style = HrType.labelM, color = HrColors.TextMid)
                }
                Text(
                    text = stringResource(R.string.w2i_cancel),
                    style = HrType.labelS,
                    color = HrColors.TextLow,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .clickable(role = Role.Button, onClick = onDismiss)
                        .padding(vertical = 14.dp),
                )
            }
        }
    }
}

@Composable
private fun Point(icon: ImageVector, text: String, emphasized: Boolean = false) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (emphasized) HrColors.Accent else HrColors.TextLow,
            modifier = Modifier.padding(top = 2.dp).size(18.dp),
        )
        Text(text = text, style = HrType.bodyM, color = if (emphasized) HrColors.TextHi else HrColors.TextMid, modifier = Modifier.weight(1f))
    }
}
