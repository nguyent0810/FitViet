package com.fitviet.app.ui.workout

import com.fitviet.app.ui.common.overlineCase
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.domain.RowLabel
import com.fitviet.app.domain.SetType
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.ui.common.TestTags
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import androidx.compose.ui.platform.testTag

/** W2-G — the four set kinds, in the order the picker shows them. */
internal val SET_TYPE_ORDER = listOf(SetType.NORMAL, SetType.WARMUP, SetType.DROP, SetType.FAILURE)

@StringRes
fun SetType.nameRes(): Int = when (this) {
    SetType.NORMAL -> R.string.w2g_type_normal
    SetType.WARMUP -> R.string.w2g_type_warmup
    SetType.DROP -> R.string.w2g_type_drop
    SetType.FAILURE -> R.string.w2g_type_failure
}

@StringRes
internal fun SetType.descRes(): Int = when (this) {
    SetType.NORMAL -> R.string.w2g_type_normal_desc
    SetType.WARMUP -> R.string.w2g_type_warmup_desc
    SetType.DROP -> R.string.w2g_type_drop_desc
    SetType.FAILURE -> R.string.w2g_type_failure_desc
}

/** What the badge shows: "K1" / "1" / "D". A set to failure keeps its number (and gets a dot). */
@Composable
internal fun badgeText(label: RowLabel): String = when (label) {
    is RowLabel.Warmup -> stringResource(R.string.wp_warmup_row_label, label.number)
    is RowLabel.Working -> label.number.toString()
    is RowLabel.Drop -> stringResource(R.string.w2g_badge_drop)
}

/** How TalkBack says the row's label: "khởi động 1", "3, tới ngưỡng", "drop set sau set 2". */
@Composable
internal fun spokenLabel(label: RowLabel): String = when (label) {
    is RowLabel.Warmup -> stringResource(R.string.w2g_spoken_warmup, label.number)
    is RowLabel.Working -> stringResource(if (label.toFailure) R.string.w2g_spoken_failure else R.string.w2g_spoken_working, label.number)
    is RowLabel.Drop -> stringResource(R.string.w2g_spoken_drop, label.parentNumber)
}

/** The sheet title for a row: "Set 2", "Khởi động 1", "Drop set sau set 2". */
@Composable
internal fun rowTitle(label: RowLabel): String = when (label) {
    is RowLabel.Warmup -> stringResource(R.string.w2g_sheet_title_warmup, label.number)
    is RowLabel.Working -> stringResource(R.string.w2g_sheet_title_working, label.number)
    is RowLabel.Drop -> stringResource(R.string.w2g_sheet_title_drop, label.parentNumber)
}

/**
 * The round set badge at the start of every table row. Tapping it opens the set's sheet (type,
 * RPE, note). Warm-ups read lime, drops a lime "D" nudged right with a hook to their top set, sets
 * to failure keep their number with a red ring and dot. [emphasized] is the active row.
 */
@Composable
internal fun SetBadge(
    label: RowLabel,
    emphasized: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    index: Int = -1,
) {
    val isDrop = label is RowLabel.Drop
    val toFailure = label is RowLabel.Working && label.toFailure
    val isWarmup = label is RowLabel.Warmup
    val ring by animateColorAsState(
        when {
            emphasized -> Color.Transparent
            toFailure -> HrColors.DangerBorder
            isWarmup || isDrop -> HrColors.BorderAccentDim
            else -> HrColors.BorderSoft
        },
        label = "badgeRing",
    )
    val textColor = when {
        emphasized -> HrColors.OnAccent
        toFailure -> HrColors.Danger
        isWarmup || isDrop -> HrColors.Accent
        else -> HrColors.TextMid
    }
    val spoken = spokenLabel(label)
    val changeLabel = stringResource(R.string.w2g_change_type_a11y)
    Box(
        modifier = modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(HrShapes.CardSmall)
                        .clickable(role = Role.Button, onClickLabel = changeLabel, onClick = onClick)
                        .then(if (index >= 0) Modifier.testTag(TestTags.setBadge(index)) else Modifier)
                } else {
                    Modifier
                },
            )
            .semantics { contentDescription = spoken },
        contentAlignment = Alignment.CenterStart,
    ) {
        if (isDrop) {
            // The "↳" hook back up to the set this drop continues.
            val hook = HrColors.Accent.copy(alpha = 0.55f)
            Canvas(modifier = Modifier.size(width = 10.dp, height = 28.dp).clearAndSetSemantics { }) {
                val stroke = 1.5.dp.toPx()
                val x = 3.dp.toPx()
                val y = size.height / 2f
                drawLine(hook, Offset(x, 0f), Offset(x, y - 3.dp.toPx()), strokeWidth = stroke, cap = StrokeCap.Round)
                drawArc(
                    color = hook,
                    startAngle = 180f,
                    sweepAngle = -90f,
                    useCenter = false,
                    topLeft = Offset(x, y - 6.dp.toPx()),
                    size = Size(6.dp.toPx(), 6.dp.toPx()),
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                drawLine(hook, Offset(x + 3.dp.toPx(), y), Offset(size.width, y), strokeWidth = stroke, cap = StrokeCap.Round)
            }
        }
        Box(
            modifier = Modifier
                .padding(start = if (isDrop) 10.dp else 0.dp)
                .size(if (isDrop) 24.dp else 28.dp)
                .clip(CircleShape)
                .background(if (emphasized) HrColors.AccentFill else Color.Transparent)
                .border(1.dp, ring, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = badgeText(label), style = HrType.labelXS, color = textColor, modifier = Modifier.clearAndSetSemantics { })
        }
        if (toFailure) {
            Box(
                modifier = Modifier
                    .offset(x = 22.dp, y = (-10).dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(HrColors.Danger)
                    .border(1.5.dp, HrColors.Bg, CircleShape),
            )
        }
    }
}

/**
 * W2-G — the sheet behind a set's badge: its kind (four radio cards, drop disabled with the reason
 * when nothing comes before it), and for a logged set its RPE and a note. The RPE switch lives
 * here too, so turning RPE on is found where RPE is used. Kind changes apply at once; RPE and the
 * note are saved when the sheet closes.
 */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
internal fun SetDetailsSheet(
    title: String,
    type: SetType,
    canBeDrop: Boolean,
    isLogged: Boolean,
    rpeEnabled: Boolean,
    rpe: Double?,
    note: String?,
    onTypeChange: (SetType) -> Unit,
    onRpeEnabledChange: (Boolean) -> Unit,
    onSaveDetails: (rpe: Double?, note: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberHrHaptics()
    var draftRpe by rememberSaveable { mutableStateOf(rpe) }
    var draftNote by rememberSaveable { mutableStateOf(note.orEmpty()) }
    val close = {
        if (isLogged) onSaveDetails(draftRpe, draftNote)
        onDismiss()
    }
    ModalBottomSheet(onDismissRequest = close, sheetState = sheetState, containerColor = HrColors.Surface) {
        Column(
            modifier = Modifier
                // A sheet is its own window: export its test tags for UI Automator/Maestro too.
                .semantics { testTagsAsResourceId = true }
                .padding(horizontal = HrDimens.ScreenPaddingHorizontal)
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState()),
        ) {
            Text(title, style = HrType.titleM, color = HrColors.TextHi)
            SectionLabel(stringResource(R.string.w2g_sheet_type_section))
            Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SET_TYPE_ORDER.forEach { option ->
                    val enabled = option != SetType.DROP || canBeDrop || type == SetType.DROP
                    SetTypeOption(
                        type = option,
                        selected = option == type,
                        enabled = enabled,
                        onClick = {
                            haptics.perform(HapticEvent.Tick)
                            onTypeChange(option)
                        },
                    )
                }
            }
            if (isLogged && (rpeEnabled || rpe != null)) {
                SectionLabel(stringResource(R.string.w2g_rpe_section))
                RpeStrip(selected = draftRpe, onSelect = { draftRpe = it })
                Text(
                    text = rpeCaption(draftRpe),
                    style = HrType.bodyS,
                    color = HrColors.TextLow,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            if (isLogged) {
                SectionLabel(stringResource(R.string.w2g_note_label))
                OutlinedTextField(
                    value = draftNote,
                    onValueChange = { draftNote = it.take(MAX_SET_NOTE_LENGTH) },
                    modifier = Modifier.fillMaxWidth().testTag(TestTags.SET_NOTE_FIELD),
                    textStyle = HrType.bodyM.copy(color = HrColors.TextHi),
                    placeholder = { Text(stringResource(R.string.w2g_note_placeholder), style = HrType.bodyM, color = HrColors.TextFaint) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    maxLines = 3,
                    shape = HrShapes.CardSmall,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HrColors.Accent,
                        unfocusedBorderColor = HrColors.BorderSoft,
                        cursorColor = HrColors.Accent,
                    ),
                )
            }
            RpeSwitchRow(checked = rpeEnabled, onCheckedChange = onRpeEnabledChange)
            Spacer(modifier = Modifier.height(8.dp))
            HrPrimaryActionButton(text = stringResource(R.string.w2g_sheet_done), onClick = close, modifier = Modifier.testTag(TestTags.SET_SHEET_DONE))
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text.overlineCase(), style = HrType.overline, color = HrColors.TextLow, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
}

@Composable
private fun SetTypeOption(type: SetType, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val border by animateColorAsState(if (selected) HrColors.Accent else HrColors.Border, label = "typeBorder")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(HrShapes.CardSmall)
            .background(if (selected) HrColors.SurfaceAccent else HrColors.Surface)
            .border(if (selected) Dimens.SelectedBorderWidth else Dimens.IdleBorderWidth, border, HrShapes.CardSmall)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .testTag(TestTags.setTypeOption(type.name))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val preview = when (type) {
            SetType.WARMUP -> RowLabel.Warmup(1)
            SetType.NORMAL -> RowLabel.Working(1)
            SetType.FAILURE -> RowLabel.Working(1, toFailure = true)
            SetType.DROP -> RowLabel.Drop(1, 1)
        }
        Box(modifier = Modifier.width(44.dp)) { SetBadge(label = preview, emphasized = false, onClick = null) }
        Column(modifier = Modifier.weight(1f).padding(start = 6.dp)) {
            Text(
                stringResource(type.nameRes()),
                style = HrType.labelL,
                color = if (enabled) HrColors.TextHi else HrColors.TextFaint,
            )
            Text(
                stringResource(if (enabled) type.descRes() else R.string.w2g_type_drop_unavailable),
                style = HrType.bodyXS,
                color = if (enabled) HrColors.TextLow else HrColors.TextFaint,
            )
        }
        Box(
            modifier = Modifier
                .padding(start = 10.dp)
                .size(20.dp)
                .clip(CircleShape)
                .background(if (selected) HrColors.AccentFill else Color.Transparent)
                .border(1.5.dp, if (selected) Color.Transparent else HrColors.Border, CircleShape),
        )
    }
}

/** "RPE 8 · còn khoảng 2 rep" for the picked value, a prompt when none. */
@Composable
internal fun rpeCaption(rpe: Double?): String = when {
    rpe == null -> stringResource(R.string.w2g_rpe_none)
    rpe >= 10.0 -> stringResource(R.string.w2g_rpe_rir_max)
    else -> stringResource(R.string.w2g_rpe_rir, formatSetWeight(rpe), formatSetWeight(10.0 - rpe))
}

/**
 * RPE 6–10 in half steps as one swipeable row of pills (8 is scrolled into view first). Tapping
 * the picked value again clears it. 48dp targets.
 */
@Composable
internal fun RpeStrip(selected: Double?, onSelect: (Double?) -> Unit, modifier: Modifier = Modifier) {
    val haptics = rememberHrHaptics()
    val listState = rememberLazyListState()
    LaunchedEffect(Unit) {
        val target = RPE_VALUES.indexOf(selected ?: 8.0).coerceAtLeast(0)
        listState.scrollToItem((target - 2).coerceAtLeast(0))
    }
    LazyRow(
        state = listState,
        modifier = modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(end = 8.dp),
    ) {
        items(RPE_VALUES) { value ->
            val isSelected = value == selected
            val a11y = stringResource(R.string.w2g_rpe_chip_a11y, formatSetWeight(value))
            Box(
                modifier = Modifier
                    .size(width = 52.dp, height = Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonSmall)
                    .background(if (isSelected) HrColors.AccentFill else Color.Transparent)
                    .border(1.dp, if (isSelected) Color.Transparent else HrColors.Border, HrShapes.ButtonSmall)
                    .selectable(selected = isSelected, role = Role.RadioButton) {
                        haptics.perform(HapticEvent.Tick)
                        onSelect(if (isSelected) null else value)
                    }
                    .semantics { contentDescription = a11y },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    formatSetWeight(value),
                    style = HrType.labelM,
                    color = if (isSelected) HrColors.OnAccent else HrColors.TextMid,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.clearAndSetSemantics { },
                )
            }
        }
    }
}

@Composable
private fun RpeSwitchRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp)
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.CardSmall)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .testTag(TestTags.RPE_SWITCH)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.w2g_rpe_toggle), style = HrType.labelL, color = HrColors.TextHi)
            Text(stringResource(R.string.w2g_rpe_toggle_desc), style = HrType.bodyXS, color = HrColors.TextLow)
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = HrColors.OnAccent,
                checkedTrackColor = HrColors.AccentFill,
                uncheckedThumbColor = HrColors.TextLow,
                uncheckedTrackColor = HrColors.BarDim,
                uncheckedBorderColor = HrColors.Border,
            ),
        )
    }
}

/** The small "@8" under a logged set's reps, and the note marker. */
@Composable
internal fun SetExtrasLine(rpe: Double?, hasNote: Boolean, modifier: Modifier = Modifier) {
    if (rpe == null && !hasNote) return
    Row(modifier = modifier, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        if (rpe != null) {
            Text(stringResource(R.string.w2g_rpe_value, formatSetWeight(rpe)), style = HrType.caption, color = HrColors.Accent)
        }
        if (hasNote) {
            androidx.compose.material3.Icon(
                com.fitviet.app.ui.icons.FitVietIcons.Note,
                contentDescription = null,
                tint = HrColors.TextLow,
                modifier = Modifier.padding(start = if (rpe != null) 4.dp else 0.dp).size(12.dp),
            )
        }
    }
}
