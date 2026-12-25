package com.fitviet.app.ui.reminders

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ReminderEntity
import com.fitviet.app.reminders.AlarmReminderScheduler
import com.fitviet.app.reminders.ReminderNotifier
import com.fitviet.app.ui.theme.Danger
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrBody
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDisplay
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.PillShape
import com.fitviet.app.util.longLabelRes
import com.fitviet.app.util.shortLabelRes
import java.time.DayOfWeek
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun RemindersScreen(viewModel: RemindersViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<ReminderEntity?>(null) }
    val context = LocalContext.current

    // Whether a reminder notification would actually reach the user right now. Re-checked on every
    // resume because the answer changes outside the app (system settings, the permission dialog).
    var notificationsAvailable by remember { mutableStateOf(ReminderNotifier.canPostNotifications(context)) }
    var deliversOnTime by remember { mutableStateOf(AlarmReminderScheduler.canScheduleExact(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notificationsAvailable = ReminderNotifier.canPostNotifications(context)
        deliversOnTime = AlarmReminderScheduler.canScheduleExact(context)
    }
    // The activity's resources are in the in-app language, so this also keeps the channel's name in
    // system settings in that language (the application context alone can't on Android 12-).
    LaunchedEffect(context) { ReminderNotifier.ensureChannel(context, strings = context) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationsAvailable = ReminderNotifier.canPostNotifications(context)
    }
    // Set once the runtime permission has been requested during this visit, so the automatic ask
    // below and the ones tied to "add"/"turn on" never stack two requests on top of each other.
    var permissionAsked by rememberSaveable { mutableStateOf(false) }
    val askForNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            permissionAsked = true
            // Shows the system dialog while it still can; once the user has refused for good this
            // returns straight away and the warning card below takes over.
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Reminders that are already on when the screen opens (created before notifications existed,
    // or restored from a backup) deserve the same ask as a freshly added one.
    val hasEnabledReminder = uiState.rows.any { it.reminder.enabled }
    LaunchedEffect(hasEnabledReminder) {
        if (hasEnabledReminder && !permissionAsked) askForNotificationPermission()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HrColors.Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.ScreenPaddingHorizontal, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(Dimens.SectionGapLarge),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BackButton(onClick = onBack)
            Text(
                text = stringResource(R.string.reminders_title),
                fontFamily = HrDisplay,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp,
                color = HrColors.TextHi,
                modifier = Modifier.weight(1f),
            )
        }
        Text(text = stringResource(if (deliversOnTime) R.string.reminders_delivery_note else R.string.reminders_delivery_note_inexact), fontFamily = HrBody, fontSize = 12.sp, lineHeight = 17.sp, color = HrColors.TextLow)

        if (!notificationsAvailable && hasEnabledReminder) {
            DeliveryWarningCard(
                title = stringResource(R.string.reminders_notifications_off_title),
                body = stringResource(R.string.reminders_notifications_off_body),
                action = stringResource(R.string.reminders_notifications_off_action),
                onAction = { openNotificationSettings(context) },
            )
        } else if (!deliversOnTime && hasEnabledReminder) {
            DeliveryWarningCard(
                title = stringResource(R.string.reminders_inexact_title),
                body = stringResource(R.string.reminders_inexact_body),
                action = stringResource(R.string.reminders_inexact_action),
                onAction = { openExactAlarmSettings(context) },
            )
        }

        if (uiState.rows.isEmpty()) {
            Text(text = stringResource(R.string.reminders_empty), fontFamily = HrBody, fontSize = 13.sp, color = HrColors.TextLow)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                uiState.rows.forEach { row ->
                    val reminder = row.reminder
                    ReminderCard(
                        row = row,
                        onToggleEnabled = {
                            if (!reminder.enabled) askForNotificationPermission()
                            viewModel.toggleEnabled(reminder)
                        },
                        onToggleSnooze = { viewModel.toggleSnooze(reminder) },
                        onToggleDay = { day -> viewModel.toggleDay(reminder, day) },
                        onChangeTimeClick = { viewModel.openTimeSheet(reminder) },
                        onDelete = { pendingDelete = reminder },
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(HrShapes.CardRegular)
                .dashedBorder(Dimens.SelectedBorderWidth, HrColors.BorderSoft, HrShapes.CardRegular)
                .clickable(role = Role.Button) {
                    askForNotificationPermission()
                    viewModel.addReminder()
                }
                .padding(horizontal = 12.dp, vertical = 15.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = stringResource(R.string.reminders_add_button), fontFamily = HrBody, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = HrColors.TextLow, textAlign = TextAlign.Center)
        }
    }

    uiState.editingReminder?.let { reminder ->
        TimeChangeSheet(reminder = reminder, onSave = viewModel::saveTimeAndLabel, onDismiss = viewModel::dismissTimeSheet)
    }

    val toDelete = pendingDelete
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(text = stringResource(R.string.reminders_delete_confirm_title)) },
            text = { Text(text = stringResource(R.string.reminders_delete_confirm_body)) },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteReminder(toDelete); pendingDelete = null }) {
                    Text(text = stringResource(R.string.reminders_delete_confirm_yes), color = Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(text = stringResource(R.string.reminders_delete_confirm_cancel))
                }
            },
        )
    }
}

/** Same 40dp chip as the Settings screen this is opened from, inside a 44dp
 * ([Dimens.MinTouchTarget]) tap target that only grows on the trailing side so the chip's left edge
 * stays on the screen margin. */
@Composable
private fun BackButton(onClick: () -> Unit) {
    val description = stringResource(R.string.common_back)
    Box(
        modifier = Modifier
            .size(Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonSmall)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(HrShapes.ButtonSmall)
                .background(HrColors.Surface)
                .border(1.dp, HrColors.Border, HrShapes.ButtonSmall),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = "‹", fontFamily = HrBody, fontSize = 18.sp, color = HrColors.TextMid, modifier = Modifier.clearAndSetSemantics { })
        }
    }
}

/** Shown while reminders are switched on but a system setting gets in their way: notifications are
 * blocked (permission, app or channel), or they may only be delivered late (no exact-alarm access). */
@Composable
private fun DeliveryWarningCard(title: String, body: String, action: String, onAction: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.SurfaceAccent)
            .border(1.dp, HrColors.BorderAccentDim, HrShapes.CardRegular)
            .padding(Dimens.CardPaddingSmall),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = title, fontFamily = HrBody, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = HrColors.TextHi)
        Text(text = body, fontFamily = HrBody, fontSize = 12.sp, lineHeight = 17.sp, color = HrColors.TextMid)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
                .heightIn(min = Dimens.MinTouchTarget)
                .clip(HrShapes.ButtonSmall)
                .background(HrColors.Accent)
                .clickable(role = Role.Button, onClick = onAction)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = action, fontFamily = HrBody, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = HrColors.OnAccent, textAlign = TextAlign.Center)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderCard(
    row: ReminderRow,
    onToggleEnabled: () -> Unit,
    onToggleSnooze: () -> Unit,
    onToggleDay: (Int) -> Unit,
    onChangeTimeClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val reminder = row.reminder
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            // Less bottom padding than the other sides: the action row below already carries its
            // own breathing room, being a full 44dp touch-target tall around 13sp labels.
            .padding(start = Dimens.CardPaddingSmall, top = Dimens.CardPaddingSmall, end = Dimens.CardPaddingSmall, bottom = 2.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = formatTime(reminder.hour, reminder.minute),
                    fontFamily = HrDisplay,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp,
                    color = if (reminder.enabled) HrColors.TextHi else HrColors.TextFaint,
                )
                NextOccurrenceLine(row = row)
            }
            StatePill(row = row, onClick = onToggleEnabled)
        }
        // Seven equal-width cells rather than fixed-size circles with fixed gaps: the row then
        // fits any card width (it used to rely on 7x32dp + 6x6dp happening to fit), and each day
        // gets a 44dp-tall touch target around its 34dp circle.
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (isoDay in 1..7) {
                DayToggle(
                    dayOfWeek = DayOfWeek.of(isoDay),
                    selected = isoDay in reminder.daysOfWeek,
                    onToggle = { onToggleDay(isoDay) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (reminder.label.isNotBlank()) {
            Text(text = reminder.label, fontFamily = HrBody, fontSize = 12.sp, lineHeight = 17.sp, color = HrColors.TextLow)
        }
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(HrColors.Border))
            // FlowRow, not Row — three labels fit on one line at 360dp with default text size, but
            // not once the system font scale goes up (or in English), and a Row would squeeze the
            // last one. The -8dp offset cancels the first action's own horizontal padding so its
            // text lines up with the rest of the card's content.
            FlowRow(
                modifier = Modifier.fillMaxWidth().offset(x = (-8).dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ReminderAction(text = stringResource(R.string.reminders_change_time), onClick = onChangeTimeClick)
                ReminderAction(
                    text = stringResource(if (row.snoozedToday) R.string.reminders_unsnooze else R.string.reminders_snooze),
                    onClick = onToggleSnooze,
                )
                ReminderAction(text = stringResource(R.string.reminders_delete), onClick = onDelete, color = HrColors.TextLow)
            }
        }
    }
}

/** "Lần tới: Thứ Sáu 07:00" under the time — or, for a reminder that is on but has no day
 * selected, the reason it will never fire. Nothing at all for a reminder that is switched off. */
@Composable
private fun NextOccurrenceLine(row: ReminderRow) {
    val reminder = row.reminder
    val next = row.next
    val text = when {
        !reminder.enabled -> null
        next == null -> stringResource(R.string.reminders_no_days_hint)
        else -> {
            // The occurrence's own time, not the reminder's: on a daylight-saving changeover day
            // the two can differ, and this line should say when the notification really comes.
            val time = formatTime(next.at.hour, next.at.minute)
            when (next.daysFromToday) {
                0L -> stringResource(R.string.reminders_next_today, time)
                1L -> stringResource(R.string.reminders_next_tomorrow, time)
                else -> stringResource(R.string.reminders_next_weekday, stringResource(next.at.dayOfWeek.longLabelRes()), time)
            }
        }
    }
    if (text != null) {
        Text(text = text, fontFamily = HrBody, fontSize = 12.sp, color = HrColors.TextLow)
    }
}

@Composable
private fun DayToggle(dayOfWeek: DayOfWeek, selected: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val dayName = stringResource(dayOfWeek.longLabelRes())
    Box(
        modifier = modifier
            .height(Dimens.MinTouchTarget)
            .clip(PillShape)
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onToggle() })
            .semantics { contentDescription = dayName },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (selected) HrColors.Accent else HrColors.SurfaceInput),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(dayOfWeek.shortLabelRes()),
                fontFamily = HrBody,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                fontSize = 11.sp,
                color = if (selected) HrColors.OnAccent else HrColors.TextLow,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                // Screen readers get the full day name from the toggle itself instead of "T2".
                modifier = Modifier.clearAndSetSemantics { },
            )
        }
    }
}

@Composable
private fun StatePill(row: ReminderRow, onClick: () -> Unit) {
    val enabled = row.reminder.enabled
    val activelyOn = enabled && !row.snoozedToday
    val (labelRes, bg, textColor) = when {
        !enabled -> Triple(R.string.reminders_state_off, HrColors.Surface, HrColors.TextLow)
        row.snoozedToday -> Triple(R.string.reminders_state_snoozed, HrColors.SurfaceInput, HrColors.TextLow)
        else -> Triple(R.string.reminders_state_on, HrColors.SurfaceAccent, HrColors.Accent)
    }
    // The visible pill keeps its compact size; the box around it is what's tappable, so the
    // on/off control gets a full-height touch target.
    Box(
        modifier = Modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(PillShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(PillShape)
                .background(bg)
                .border(1.dp, if (activelyOn) HrColors.Accent else HrColors.Border, PillShape)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Text(text = stringResource(labelRes), fontFamily = HrBody, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = textColor, maxLines = 1)
        }
    }
}

@Composable
private fun ReminderAction(text: String, onClick: () -> Unit, color: Color = HrColors.Accent) {
    Box(
        modifier = Modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonSmall)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, fontFamily = HrBody, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = color, maxLines = 1)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeChangeSheet(reminder: ReminderEntity, onSave: (hour: Int, minute: Int, label: String) -> Unit, onDismiss: () -> Unit) {
    var hour by remember(reminder.id) { mutableIntStateOf(reminder.hour) }
    var minute by remember(reminder.id) { mutableIntStateOf(reminder.minute) }
    var label by remember(reminder.id) { mutableStateOf(reminder.label) }

    // Fully expanded from the start: at half height the bottom actions sit under the navigation bar.
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = HrColors.Surface) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = Dimens.ScreenPaddingHorizontal, end = Dimens.ScreenPaddingHorizontal, top = 8.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(text = stringResource(R.string.reminders_time_sheet_title), fontFamily = HrDisplay, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = HrColors.TextHi)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                TimeStepper(
                    label = stringResource(R.string.reminders_time_sheet_hour),
                    value = hour,
                    onDecrement = { hour = (hour + 23) % 24 },
                    onIncrement = { hour = (hour + 1) % 24 },
                    modifier = Modifier.weight(1f),
                )
                TimeStepper(
                    label = stringResource(R.string.reminders_time_sheet_minute),
                    value = minute,
                    onDecrement = { minute = (minute + 59) % 60 },
                    onIncrement = { minute = (minute + 1) % 60 },
                    modifier = Modifier.weight(1f),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.reminders_time_sheet_label),
                    fontFamily = HrBody,
                    fontSize = 12.sp,
                    color = HrColors.TextLow,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(HrShapes.CardSmall)
                        .background(HrColors.SurfaceInput)
                        .border(1.dp, HrColors.Border, HrShapes.CardSmall)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    if (label.isEmpty()) {
                        Text(
                            text = stringResource(R.string.reminders_time_sheet_label_placeholder),
                            fontFamily = HrBody,
                            fontSize = 14.sp,
                            color = HrColors.TextFaint,
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = label,
                        // The note doubles as the notification's text, so it is kept to a length
                        // that still reads well there.
                        onValueChange = { label = it.take(RemindersViewModel.MAX_LABEL_LENGTH) },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = HrBody, fontSize = 14.sp, color = HrColors.TextHi),
                        cursorBrush = SolidColor(HrColors.Accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(HrShapes.ButtonCta)
                    .background(HrColors.Accent)
                    .clickable(role = Role.Button) { onSave(hour, minute, label) }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = stringResource(R.string.reminders_time_sheet_save), fontFamily = HrBody, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = HrColors.OnAccent)
            }
        }
    }
}

@Composable
private fun TimeStepper(label: String, value: Int, onDecrement: () -> Unit, onIncrement: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = label, fontFamily = HrBody, fontSize = 12.sp, color = HrColors.TextLow)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TimeStepperButton(symbol = "–", onClick = onDecrement)
            Text(
                text = String.format(Locale.ROOT, "%02d", value),
                fontFamily = HrDisplay,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp,
                color = HrColors.TextHi,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            TimeStepperButton(symbol = "+", onClick = onIncrement)
        }
    }
}

/**
 * One tap = one step; holding the button keeps stepping, so getting from :00 to :45 doesn't take
 * 45 separate taps. Built on a plain [clickable] (so ripple and accessibility click stay intact)
 * plus its press state driving the repeat loop.
 */
@Composable
private fun TimeStepperButton(symbol: String, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val currentOnClick by rememberUpdatedState(onClick)
    // True once the current press has auto-repeated: the click that `clickable` reports when the
    // finger finally lifts is then the end of the hold, not one more step.
    var repeatedDuringPress by remember { mutableStateOf(false) }
    LaunchedEffect(pressed) {
        if (pressed) {
            delay(HOLD_REPEAT_INITIAL_DELAY_MILLIS)
            while (true) {
                repeatedDuringPress = true
                currentOnClick()
                delay(HOLD_REPEAT_INTERVAL_MILLIS)
            }
        } else {
            // Runs after the release click (if any) has been handled; also covers a press that was
            // cancelled by dragging away, which reports no click at all.
            repeatedDuringPress = false
        }
    }
    Box(
        modifier = Modifier
            .size(Dimens.MinTouchTarget)
            .clip(CircleShape)
            .background(HrColors.SurfaceInput)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = {
                    if (repeatedDuringPress) repeatedDuringPress = false else onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = symbol, fontFamily = HrBody, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = HrColors.Accent)
    }
}

private const val HOLD_REPEAT_INITIAL_DELAY_MILLIS = 450L
private const val HOLD_REPEAT_INTERVAL_MILLIS = 90L

/** Always two-digit, Latin-digit `HH:mm` regardless of the device locale. */
private fun formatTime(hour: Int, minute: Int): String = String.format(Locale.ROOT, "%02d:%02d", hour, minute)

/** Opens this app's notification settings page; falls back to the app's general "App info" page on
 * the rare device that doesn't expose the former. */
private fun openNotificationSettings(context: Context) {
    val notificationSettings = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    openFirstAvailable(context, notificationSettings, appDetailsIntent(context))
}

/** The "Alarms & reminders" switch for this app. The screen only offers it on Android 12+. */
private fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val exactAlarms = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.fromParts("package", context.packageName, null))
    openFirstAvailable(context, exactAlarms, appDetailsIntent(context))
}

private fun appDetailsIntent(context: Context): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))

private fun openFirstAvailable(context: Context, vararg intents: Intent) {
    for (intent in intents) {
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
            return
        } catch (e: Exception) {
            // No activity for this intent on this device (or it refused us) — try the next one.
        }
    }
}

/** Matches `LockedListItem.kt`'s own `dashedBorder` idiom (same [PathEffect] approach) — this
 * screen's "+ Thêm giờ nhắc" add-row is the mock's own second dashed-border spot, so this is a
 * second, separately-scoped copy of that small modifier rather than a shared extraction: neither
 * call site is large enough on its own to justify promoting it out of the file that actually needs
 * it, and [LockedListItem]'s own copy is `private` inside a component this app doesn't wire up
 * live yet (Gate 36's own doc: "unused-by-design"). */
private fun Modifier.dashedBorder(width: Dp, color: Color, shape: Shape): Modifier = drawWithContent {
    drawContent()
    val outline = shape.createOutline(size, layoutDirection, this)
    drawOutline(
        outline = outline,
        color = color,
        style = Stroke(
            width = width.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()), 0f),
        ),
    )
}
