package com.fitviet.app.ui.workout

import com.fitviet.app.ui.common.overlineCase
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.data.repository.WorkoutTemplateSummary
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.HrSelectableChip
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * The start hub (P1-3). Reached when there is nothing planned to train right now (rest day, done,
 * no plan day) or opened on purpose: the plan's own "nothing today" message, then the three ways
 * to train anyway — an empty session, a saved template, or logging a past workout.
 */
@Composable
fun NoSessionTodayContent(
    reason: NoSessionReason,
    templates: List<WorkoutTemplateSummary>,
    showBackdatedPicker: Boolean,
    onExit: () -> Unit,
    onStartFree: () -> Unit,
    onStartTemplate: (Long) -> Unit,
    onDeleteTemplate: (Long) -> Unit,
    onOpenBackdated: () -> Unit,
    onDismissBackdated: () -> Unit,
    onStartBackdated: (startMillis: Long, durationMinutes: Int) -> Unit,
) {
    val (titleRes, metaRes) = when (reason) {
        NoSessionReason.REST_DAY -> R.string.dashboard_rest_day_title to R.string.dashboard_rest_day_meta
        NoSessionReason.UNAVAILABLE -> R.string.dashboard_unavailable_title to R.string.dashboard_unavailable_meta
        NoSessionReason.PLAN_FINISHED -> R.string.dashboard_plan_finished_title to R.string.dashboard_plan_finished_meta
        NoSessionReason.ALREADY_COMPLETED -> R.string.dashboard_already_completed_title to R.string.dashboard_already_completed_meta
        NoSessionReason.CHOOSE -> R.string.wp_hub_title to R.string.wp_hub_meta
    }
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HrDimens.ScreenPaddingHorizontal)
                .padding(top = 76.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = stringResource(titleRes), style = HrType.headlineL, color = HrColors.TextHi)
            Text(text = stringResource(metaRes), style = HrType.bodyM, color = HrColors.TextLow)
            Text(
                text = stringResource(R.string.wp_hub_section_start).overlineCase(),
                style = HrType.overline,
                color = HrColors.TextFaint,
                modifier = Modifier.padding(top = 12.dp),
            )
            HubOption(
                icon = FitVietIcons.Bolt,
                title = stringResource(R.string.wp_hub_free_title),
                body = stringResource(R.string.wp_hub_free_body),
                primary = true,
                onClick = onStartFree,
            )
            HubOption(
                icon = FitVietIcons.Calendar,
                title = stringResource(R.string.wp_hub_backdated_title),
                body = stringResource(R.string.wp_hub_backdated_body),
                onClick = onOpenBackdated,
            )
            Text(
                text = stringResource(R.string.wp_hub_section_templates).overlineCase(),
                style = HrType.overline,
                color = HrColors.TextFaint,
                modifier = Modifier.padding(top = 12.dp),
            )
            if (templates.isEmpty()) {
                Text(stringResource(R.string.wp_hub_templates_empty), style = HrType.bodyS, color = HrColors.TextLow)
            } else {
                templates.forEach { template ->
                    TemplateRow(template = template, onStart = { onStartTemplate(template.id) }, onDelete = { onDeleteTemplate(template.id) })
                }
            }
        }
        HrBackChip(
            onClick = onExit,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 16.dp),
        )
    }
    if (showBackdatedPicker) {
        BackdatedSessionDialog(onDismiss = onDismissBackdated, onConfirm = { start, minutes -> onDismissBackdated(); onStartBackdated(start, minutes) })
    }
}

@Composable
private fun HubOption(icon: ImageVector, title: String, body: String, onClick: () -> Unit, primary: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(if (primary) HrColors.SurfaceAccent else HrColors.Surface)
            .border(if (primary) 1.5.dp else 1.dp, if (primary) HrColors.Accent else HrColors.Border, HrShapes.CardRegular)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(HrShapes.CardSmall)
                .background(if (primary) HrColors.AccentFill else HrColors.BtnCircle),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = if (primary) HrColors.OnAccent else HrColors.Accent, modifier = Modifier.size(22.dp))
        }
        Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
            Text(title, style = HrType.titleS, color = HrColors.TextHi)
            Text(body, style = HrType.bodyS, color = HrColors.TextLow, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
private fun TemplateRow(template: WorkoutTemplateSummary, onStart: () -> Unit, onDelete: () -> Unit) {
    var confirmDelete by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardSmall)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardSmall)
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.wp_hub_template_start), onClick = onStart)
            .padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(FitVietIcons.Template, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(template.name, style = HrType.labelL, color = HrColors.TextHi, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(pluralStringResource(R.plurals.wp_hub_template_meta, template.exerciseCount, template.exerciseCount), style = HrType.bodyXS, color = HrColors.TextLow)
        }
        IconTapTarget(FitVietIcons.Trash, stringResource(R.string.wp_hub_template_delete), { confirmDelete = true }, tint = HrColors.TextLow)
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = HrColors.Surface,
            title = { Text(stringResource(R.string.wp_hub_template_delete_title, template.name), style = HrType.titleM, color = HrColors.TextHi) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) { Text(stringResource(R.string.wp_hub_template_delete), color = HrColors.Danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.workout_entry_cancel), color = HrColors.TextMid) }
            },
        )
    }
}

private val BACKDATED_DURATIONS = listOf(30, 45, 60, 90)

/** "Thêm buổi đã qua": pick the day, the start time and how long it took. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BackdatedSessionDialog(onDismiss: () -> Unit, onConfirm: (Long, Int) -> Unit) {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    var date by remember { mutableStateOf(today.minusDays(1)) }
    var time by remember { mutableStateOf(LocalTime.of(18, 0)) }
    var minutes by remember { mutableIntStateOf(60) }
    var pickingDate by remember { mutableStateOf(false) }
    var pickingTime by remember { mutableStateOf(false) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val start = LocalDateTime.of(date, time).atZone(zone)
    val isFuture = start.toInstant().toEpochMilli() > System.currentTimeMillis()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HrColors.Surface,
        title = { Text(stringResource(R.string.wp_backdated_title), style = HrType.titleM, color = HrColors.TextHi) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HrSelectableChip(label = stringResource(R.string.wp_backdated_yesterday), selected = date == today.minusDays(1), onClick = { date = today.minusDays(1) })
                    HrSelectableChip(label = stringResource(R.string.wp_backdated_two_days), selected = date == today.minusDays(2), onClick = { date = today.minusDays(2) })
                    HrSelectableChip(label = stringResource(R.string.wp_backdated_today), selected = date == today, onClick = { date = today })
                }
                PickerField(label = stringResource(R.string.wp_backdated_date), value = date.format(dateFormatter), onClick = { pickingDate = true })
                PickerField(label = stringResource(R.string.wp_backdated_time), value = time.format(timeFormatter), onClick = { pickingTime = true })
                Text(stringResource(R.string.wp_backdated_duration), style = HrType.labelS, color = HrColors.TextMid)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BACKDATED_DURATIONS.forEach { option ->
                        HrSelectableChip(
                            label = stringResource(R.string.wp_minutes_short, option),
                            selected = minutes == option,
                            onClick = { minutes = option },
                            horizontalPadding = 10.dp,
                        )
                    }
                }
                if (isFuture) {
                    Text(stringResource(R.string.wp_backdated_future), style = HrType.bodyXS, color = HrColors.Danger)
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !isFuture, onClick = { onConfirm(start.toInstant().toEpochMilli(), minutes) }) {
                Text(stringResource(R.string.wp_backdated_start), color = if (isFuture) HrColors.TextFaint else HrColors.Accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.workout_entry_cancel), color = HrColors.TextMid) }
        },
    )

    if (pickingDate) {
        val todayUtcMillis = today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= todayUtcMillis
            },
        )
        DatePickerDialog(
            onDismissRequest = { pickingDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                    pickingDate = false
                }) { Text(stringResource(R.string.workout_entry_confirm), color = HrColors.Accent) }
            },
            dismissButton = { TextButton(onClick = { pickingDate = false }) { Text(stringResource(R.string.workout_entry_cancel), color = HrColors.TextMid) } },
            colors = DatePickerDefaults.colors(containerColor = HrColors.Surface),
        ) {
            DatePicker(
                state = state,
                colors = DatePickerDefaults.colors(
                    containerColor = HrColors.Surface,
                    selectedDayContainerColor = HrColors.AccentFill,
                    selectedDayContentColor = HrColors.OnAccent,
                    todayDateBorderColor = HrColors.Accent,
                    todayContentColor = HrColors.Accent,
                ),
            )
        }
    }
    if (pickingTime) {
        val state = rememberTimePickerState(initialHour = time.hour, initialMinute = time.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickingTime = false },
            containerColor = HrColors.Surface,
            text = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(
                        state = state,
                        colors = TimePickerDefaults.colors(
                            clockDialColor = HrColors.SurfaceInput,
                            selectorColor = HrColors.AccentFill,
                            timeSelectorSelectedContainerColor = HrColors.SurfaceAccent,
                            timeSelectorSelectedContentColor = HrColors.Accent,
                        ),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { time = LocalTime.of(state.hour, state.minute); pickingTime = false }) {
                    Text(stringResource(R.string.workout_entry_confirm), color = HrColors.Accent)
                }
            },
            dismissButton = { TextButton(onClick = { pickingTime = false }) { Text(stringResource(R.string.workout_entry_cancel), color = HrColors.TextMid) } },
        )
    }
}

@Composable
private fun PickerField(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(HrShapes.CardSmall)
            .background(HrColors.SurfaceInput)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = HrType.labelM, color = HrColors.TextLow, modifier = Modifier.weight(1f))
        Text(value, style = HrType.titleS, color = HrColors.TextHi, textAlign = TextAlign.End)
    }
}
