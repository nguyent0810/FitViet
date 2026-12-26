package com.fitviet.app.ui.common

import com.fitviet.app.feedback.HapticEvent

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrBody
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.PillShape

/**
 * A compact selected/idle pill (filter chips, small range toggles) whose *visible* size stays at
 * the mock's ~30dp while its *touch target* is a full [Dimens.MinTouchTarget] — the same
 * small-visual/large-target split [HrBackChip] uses. The outer box owns the click and the
 * selection semantics; the inner pill only draws, and shows the ripple through the shared
 * interaction source so the press feedback follows the pill's shape rather than the invisible
 * 44dp box around it.
 *
 * Wrap a row of these in `Modifier.selectableGroup()` so a screen reader can announce position
 * ("2 of 5").
 */
@Composable
fun HrSelectableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: Role = Role.RadioButton,
    horizontalPadding: Dp = 14.dp,
    verticalPadding: Dp = 7.dp,
    fontSize: TextUnit = 12.sp,
    idleTextColor: Color = HrColors.TextMid,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val haptics = rememberHrHaptics()
    Box(
        modifier = modifier
            .hrMinTouchTarget()
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = role,
                onClick = {
                    // W2-F — a light detent when the selection actually changes.
                    if (!selected) haptics.perform(HapticEvent.Tick)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(PillShape)
                .background(if (selected) HrColors.AccentFill else Color.Transparent)
                .border(1.dp, if (selected) HrColors.AccentFill else HrColors.Border, PillShape)
                .indication(interactionSource, LocalIndication.current)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        ) {
            Text(
                text = label,
                fontFamily = HrBody,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                color = if (selected) HrColors.OnAccent else idleTextColor,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
