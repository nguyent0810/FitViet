package com.fitviet.app.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import com.fitviet.app.R
import com.fitviet.app.data.export.BackupReminder
import com.fitviet.app.data.export.ExportLabels
import com.fitviet.app.domain.MealSlot
import com.fitviet.app.domain.SetType
import com.fitviet.app.ui.workout.nameRes
import com.fitviet.app.ui.common.SettingsRow
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Danger
import com.fitviet.app.ui.theme.DangerBorder
import com.fitviet.app.ui.theme.DangerSurfaceSelected
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import java.text.DateFormat
import java.text.DecimalFormatSymbols
import java.util.Date
import java.util.Locale

/**
 * W1-D — Settings › Dữ liệu: everything about the user's data in one place. A backup reminder (only
 * when due), the file actions (backup, restore, CSV export, and the Hevy/Strong import when
 * [onImport] is given),
 * a short "where is my data" explainer, and the destructive reset at the bottom.
 */
@Composable
internal fun DataSection(
    operation: DataOperation?,
    lastBackupAt: Long?,
    reminder: BackupReminder?,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onExportCsv: () -> Unit,
    onSnoozeReminder: () -> Unit,
    onReset: () -> Unit,
    onImport: (() -> Unit)? = null,
) {
    val isBusy = operation != null
    val reducedMotion = rememberReducedMotion()
    val locale = currentLocale()
    // Keeps the last reminder while the card animates out.
    var lastReminder by remember { mutableStateOf(reminder) }
    if (reminder != null) lastReminder = reminder
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AnimatedVisibility(
            visible = reminder != null,
            enter = if (reducedMotion) fadeIn() else fadeIn() + expandVertically(),
            exit = if (reducedMotion) fadeOut() else fadeOut() + shrinkVertically(),
        ) {
            val shown = lastReminder ?: return@AnimatedVisibility
            BackupReminderCard(reminder = shown, enabled = !isBusy, onBackup = onBackup, onLater = onSnoozeReminder)
        }
        SettingsCard {
            SettingsRow(
                label = stringResource(R.string.profile_settings_backup),
                value = when {
                    operation == DataOperation.Backup -> stringResource(R.string.data_backup_value_busy)
                    lastBackupAt != null -> stringResource(R.string.data_backup_value_last, formatDate(lastBackupAt, locale))
                    else -> stringResource(R.string.settings_backup_value)
                },
                valueColor = if (operation == DataOperation.Backup) HrColors.Accent else HrColors.TextLow,
                onClick = onBackup.takeUnless { isBusy },
                chevron = !isBusy,
            )
            SettingsRow(
                label = stringResource(R.string.settings_restore_row),
                value = stringResource(
                    if (operation == DataOperation.Restore) R.string.data_restore_value_busy else R.string.settings_restore_value,
                ),
                valueColor = if (operation == DataOperation.Restore) HrColors.Accent else HrColors.TextLow,
                onClick = onRestore.takeUnless { isBusy },
                chevron = !isBusy,
            )
            SettingsRow(
                label = stringResource(R.string.data_export_csv_row),
                value = stringResource(
                    if (operation == DataOperation.CsvExport) R.string.data_export_csv_busy else R.string.data_export_csv_value,
                ),
                valueColor = if (operation == DataOperation.CsvExport) HrColors.Accent else HrColors.TextLow,
                onClick = onExportCsv.takeUnless { isBusy },
                chevron = !isBusy,
                showDivider = onImport != null,
            )
            if (onImport != null) {
                SettingsRow(
                    label = stringResource(R.string.import_row),
                    value = stringResource(R.string.import_row_value),
                    onClick = onImport.takeUnless { isBusy },
                    chevron = !isBusy,
                    showDivider = false,
                )
            }
        }
        WhereIsMyDataCard(reducedMotion = reducedMotion)
        ResetDataRow(onClick = onReset)
    }
}

@Composable
private fun BackupReminderCard(reminder: BackupReminder, enabled: Boolean, onBackup: () -> Unit, onLater: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.SurfaceAccent)
            .border(1.dp, HrColors.BorderAccentDim, HrShapes.CardRegular)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier.size(36.dp).clip(CircleShape).background(HrColors.Bg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = FitVietIcons.Alert, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = reminder.daysSinceBackup?.let { pluralStringResource(R.plurals.data_reminder_title_days, it, it) }
                        ?: stringResource(R.string.data_reminder_title_never),
                    style = HrType.labelL,
                    color = HrColors.TextHi,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = pluralStringResource(R.plurals.data_reminder_body, reminder.newSessions, reminder.newSessions),
                    style = HrType.bodyS,
                    color = HrColors.TextMid,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonCta)
                    .background(if (enabled) HrColors.AccentFill else HrColors.BarDim)
                    .clickable(enabled = enabled, role = Role.Button, onClick = onBackup)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = stringResource(R.string.data_reminder_backup_now), style = HrType.labelM, color = HrColors.OnAccent)
            }
            Box(
                modifier = Modifier
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonCta)
                    .clickable(role = Role.Button, onClick = onLater)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = stringResource(R.string.data_reminder_later), style = HrType.labelM, color = HrColors.TextMid)
            }
        }
    }
}

@Composable
private fun WhereIsMyDataCard(reducedMotion: Boolean) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val stateText = stringResource(if (expanded) R.string.data_where_less else R.string.data_where_more)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .clickable(role = Role.Button, onClickLabel = stateText) { expanded = !expanded }
            .semantics { stateDescription = stateText }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(imageVector = FitVietIcons.Tray, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(18.dp))
            Text(
                text = stringResource(R.string.data_where_title),
                style = HrType.labelL,
                color = HrColors.TextHi,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            Text(text = stateText, style = HrType.labelS, color = HrColors.Accent)
        }
        Text(text = stringResource(R.string.data_where_summary), style = HrType.bodyS, color = HrColors.TextMid)
        AnimatedVisibility(
            visible = expanded,
            enter = if (reducedMotion) fadeIn() else fadeIn() + expandVertically(),
            exit = if (reducedMotion) fadeOut() else fadeOut() + shrinkVertically(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 2.dp)) {
                WhereBullet(R.string.data_where_backup)
                WhereBullet(R.string.data_where_csv)
                WhereBullet(R.string.data_where_system)
            }
        }
    }
}

@Composable
private fun WhereBullet(textRes: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .padding(top = 7.dp)
                .size(5.dp)
                .clip(CircleShape)
                .background(HrColors.Accent),
        )
        Text(text = stringResource(textRes), style = HrType.bodyS, color = HrColors.TextLow, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ResetDataRow(onClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.MinTouchTarget)
                .clip(HrShapes.CardSmall)
                .background(DangerSurfaceSelected)
                .border(1.5.dp, DangerBorder, HrShapes.CardSmall)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = stringResource(R.string.settings_reset_button), style = HrType.labelM, fontWeight = FontWeight.Bold, color = Danger)
        }
        Text(
            text = stringResource(R.string.data_reset_hint),
            style = HrType.bodyXS,
            color = HrColors.TextLow,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun currentLocale(): Locale =
    ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.ROOT

private fun formatDate(millis: Long, locale: Locale): String =
    DateFormat.getDateInstance(DateFormat.SHORT, locale).format(Date(millis))

/** File names, headers and words for the CSV export, in the language the UI is showing. */
@Composable
internal fun rememberExportLabels(): ExportLabels {
    val locale = currentLocale()
    val workoutHeaders = stringArrayResource(R.array.data_export_workout_headers).toList()
    val measurementHeaders = stringArrayResource(R.array.data_export_measurement_headers).toList()
    val nutritionHeaders = stringArrayResource(R.array.data_export_nutrition_headers).toList()
    val workoutsFile = stringResource(R.string.data_export_file_workouts)
    val measurementsFile = stringResource(R.string.data_export_file_measurements)
    val nutritionFile = stringResource(R.string.data_export_file_nutrition)
    val yes = stringResource(R.string.data_export_yes)
    val no = stringResource(R.string.data_export_no)
    val slots = mapOf(
        MealSlot.BREAKFAST to stringResource(R.string.food_log_slot_breakfast),
        MealSlot.LUNCH to stringResource(R.string.food_log_slot_lunch),
        MealSlot.DINNER to stringResource(R.string.food_log_slot_dinner),
        MealSlot.SNACK to stringResource(R.string.food_log_slot_snack),
    )
    // W2-G: the CSV's set-type column.
    val setTypes = SetType.entries.associateWith { stringResource(it.nameRes()) }
    return remember(locale, workoutHeaders, slots, setTypes) {
        ExportLabels(
            workoutsFileName = workoutsFile,
            measurementsFileName = measurementsFile,
            nutritionFileName = nutritionFile,
            workoutHeaders = workoutHeaders,
            measurementHeaders = measurementHeaders,
            nutritionHeaders = nutritionHeaders,
            yes = yes,
            no = no,
            decimalSeparator = DecimalFormatSymbols.getInstance(locale).decimalSeparator,
            mealSlotLabels = slots,
            setTypeLabels = setTypes,
        )
    }
}
