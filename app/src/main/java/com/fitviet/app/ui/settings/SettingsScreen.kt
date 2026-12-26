package com.fitviet.app.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.ui.common.overlineCase
import com.fitviet.app.data.backup.BackupManager
import com.fitviet.app.data.backup.BackupResult
import com.fitviet.app.data.export.CsvExportResult
import com.fitviet.app.data.export.CsvExporter
import com.fitviet.app.data.local.entity.SettingsEntity
import com.fitviet.app.data.preferences.ThemeMode
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.ui.common.HrMessageKind
import com.fitviet.app.ui.common.HrMessenger
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.ui.common.SettingsRow
import com.fitviet.app.ui.navigation.FitVietDestination
import com.fitviet.app.ui.nutrition.BodyProfileSheet
import com.fitviet.app.ui.profile.displayNameOrFallback
import com.fitviet.app.ui.theme.Danger
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.formatVi
import kotlinx.coroutines.delay

/** Lets the "restored, restarting" toast be seen before the process goes away. */
private const val RESTART_DELAY_MS = 900L

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onOpenProfileEdit: () -> Unit,
    onResetComplete: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenLegalPage: (route: String) -> Unit = {},
    themeMode: ThemeMode = ThemeMode.DEFAULT,
    onThemeModeChange: (ThemeMode) -> Unit = {},
    healthConnectEnabled: Boolean = false,
    onOpenHealthConnect: () -> Unit = {},
    crashReportsEnabled: Boolean = true,
    onCrashReportsChange: (Boolean) -> Unit = {},
    onOpenImport: (() -> Unit)? = null,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val dataOperation by viewModel.dataOperation.collectAsStateWithLifecycle()
    val backupReminder by viewModel.backupReminder.collectAsStateWithLifecycle()
    val lastBackupAt by viewModel.lastBackupAt.collectAsStateWithLifecycle()
    val exportLabels = rememberExportLabels()
    val csvFilePrefix = stringResource(R.string.data_export_file_prefix)
    val haptics = rememberHrHaptics()
    val backupEvent by viewModel.backupEvent.collectAsStateWithLifecycle()
    val bodyProfileForm by viewModel.bodyProfileForm.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val messenger = LocalHrMessenger.current
    val versionName = remember(context) { appVersionName(context) }

    var showRestPicker by rememberSaveable { mutableStateOf(false) }
    var showSetStylePicker by rememberSaveable { mutableStateOf(false) }
    var showThemePicker by rememberSaveable { mutableStateOf(false) }
    // The picked file, held until the user confirms overwriting their data. Saveable: the picker is
    // another activity, and the confirm dialog must survive a rotation too.
    var pendingRestoreUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(BackupManager.BACKUP_MIME_TYPE),
    ) { uri -> if (uri != null) viewModel.exportBackup(uri) }
    val csvExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(CsvExporter.ZIP_MIME_TYPE),
    ) { uri -> if (uri != null) viewModel.exportCsv(uri, exportLabels) }
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) pendingRestoreUri = uri }

    // See SettingsViewModel's class doc: an explicit imperative nav call, not the reactive
    // onboarding-completed check FitVietNavHost does on cold start (that path doesn't re-fire once
    // the graph's already composed and sitting somewhere deep in the back stack, like here).
    LaunchedEffect(uiState.resetComplete) {
        if (uiState.resetComplete) onResetComplete()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshBackupReminder() }

    LaunchedEffect(backupEvent) {
        val event = backupEvent ?: return@LaunchedEffect
        val succeeded = when (event) {
            is BackupEvent.ExportFinished -> event.result == BackupResult.Success
            is BackupEvent.RestoreFinished -> event.result == BackupResult.Success
            is BackupEvent.CsvExportFinished -> event.result is CsvExportResult.Success
        }
        // Failures are felt through the error message's own Reject haptic (HrSnackbar).
        if (succeeded) haptics.perform(HapticEvent.Confirm)
        val csvSummary = ((event as? BackupEvent.CsvExportFinished)?.result as? CsvExportResult.Success)?.summary
        when {
            csvSummary != null && csvSummary.sessions + csvSummary.measurements + csvSummary.meals == 0 ->
                messenger.show(R.string.data_export_csv_success_empty, kind = HrMessageKind.Success)
            csvSummary != null -> messenger.show(
                R.string.data_export_csv_success,
                csvSummary.sessions,
                csvSummary.measurements,
                csvSummary.meals,
                kind = HrMessageKind.Success,
            )
            else -> messenger.show(backupMessage(event), kind = if (succeeded) HrMessageKind.Success else HrMessageKind.Error)
        }
        if (event is BackupEvent.RestoreFinished && event.result == BackupResult.Success) {
            // Not consumed first: the staged file only takes effect after this restart.
            delay(RESTART_DELAY_MS)
            BackupManager.restartApp(context)
        } else {
            viewModel.consumeBackupEvent()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HrColors.Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.ScreenPaddingHorizontal, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(Dimens.SectionGapLarge),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HrBackChip(onClick = onBack)
            Text(text = stringResource(R.string.settings_title), style = HrType.headlineM, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })
        }

        SectionLabel(text = stringResource(R.string.settings_section_account))
        AccountSection(settings = uiState.settings, onOpenProfileEdit = onOpenProfileEdit)

        SectionLabel(text = stringResource(R.string.settings_section_workout))
        SettingsCard {
            SettingsRow(
                label = stringResource(R.string.settings_rest_row),
                value = stringResource(R.string.settings_rest_seconds, uiState.settings.restSeconds),
                chevron = true,
                valueColor = HrColors.Accent,
                valueBold = true,
                onClick = { showRestPicker = true },
            )
            SettingsRow(
                label = stringResource(R.string.settings_set_style_row),
                value = stringResource(
                    if (uiState.settings.ascendingSets) R.string.settings_set_style_ascending else R.string.settings_set_style_straight,
                ),
                chevron = true,
                valueColor = HrColors.Accent,
                valueBold = true,
                onClick = { showSetStylePicker = true },
                showDivider = false,
            )
        }

        SectionLabel(text = stringResource(R.string.settings_section_nutrition))
        SettingsCard {
            SettingsRow(
                label = stringResource(R.string.settings_body_profile_row),
                value = (
                    uiState.settings.targetKcal?.let { stringResource(R.string.settings_body_profile_value, formatVi(it)) }
                        ?: stringResource(R.string.settings_body_profile_missing)
                    ),
                chevron = true,
                valueColor = HrColors.Accent,
                valueBold = true,
                onClick = viewModel::openBodyProfileSheet,
                showDivider = false,
            )
        }

        SectionLabel(text = stringResource(R.string.settings_section_notifications))
        NotificationsSection(reminderCount = uiState.reminderCount, onOpenReminders = onOpenReminders)

        SectionLabel(text = stringResource(R.string.settings_section_display))
        DisplaySection(
            settings = uiState.settings,
            viewModel = viewModel,
            themeMode = themeMode,
            onOpenThemePicker = { showThemePicker = true },
        )

        // W2-F — haptics and sounds.
        SectionLabel(text = stringResource(R.string.settings_section_feedback))
        FeedbackSection()

        SectionLabel(text = stringResource(R.string.settings_section_connections))
        SettingsCard {
            SettingsRow(
                label = stringResource(R.string.settings_health_connect_row),
                value = stringResource(if (healthConnectEnabled) R.string.settings_health_connect_on else R.string.settings_health_connect_off),
                chevron = true,
                valueColor = if (healthConnectEnabled) HrColors.Accent else HrColors.TextLow,
                valueBold = healthConnectEnabled,
                onClick = onOpenHealthConnect,
                showDivider = false,
            )
        }

        SectionLabel(text = stringResource(R.string.settings_section_data))
        DataSection(
            operation = dataOperation,
            lastBackupAt = lastBackupAt,
            reminder = backupReminder,
            onBackup = {
                launchPicker(messenger) { exportLauncher.launch(BackupManager.suggestedFileName()) }
            },
            // Any type: providers label a .db file inconsistently, and BackupValidator is what
            // actually decides whether the file is acceptable.
            onRestore = { launchPicker(messenger) { restoreLauncher.launch(arrayOf("*/*")) } },
            onExportCsv = {
                launchPicker(messenger) { csvExportLauncher.launch(CsvExporter.suggestedFileName(csvFilePrefix)) }
            },
            onSnoozeReminder = viewModel::snoozeBackupReminder,
            onReset = viewModel::requestReset,
            onImport = onOpenImport,
        )

        SectionLabel(text = stringResource(R.string.settings_section_privacy))
        PrivacySection(crashReportsEnabled = crashReportsEnabled, onCrashReportsChange = onCrashReportsChange)

        SectionLabel(text = stringResource(R.string.legal_section))
        com.fitviet.app.ui.help.HelpSettingsEntry(onOpen = { onOpenLegalPage(com.fitviet.app.ui.help.HelpRoutes.CENTER) })
        LegalSection(onOpenLegalPage = onOpenLegalPage)

        Text(
            text = stringResource(R.string.settings_version, versionName),
            style = HrType.bodyXS,
            color = HrColors.TextFaint,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showRestPicker) {
        RestTimePickerSheet(
            selectedSeconds = uiState.settings.restSeconds,
            onSelect = { seconds ->
                viewModel.setRestSeconds(seconds)
                showRestPicker = false
            },
            onDismiss = { showRestPicker = false },
        )
    }

    bodyProfileForm?.let { form ->
        BodyProfileSheet(
            initial = form,
            onSave = viewModel::saveBodyProfile,
            onDismiss = viewModel::dismissBodyProfileSheet,
            showSkip = false,
        )
    }

    if (showThemePicker) {
        ThemePickerSheet(
            selected = themeMode,
            onSelect = { mode ->
                onThemeModeChange(mode)
                showThemePicker = false
            },
            onDismiss = { showThemePicker = false },
        )
    }

    if (showSetStylePicker) {
        SetStylePickerSheet(
            ascending = uiState.settings.ascendingSets,
            onSelect = { ascending ->
                viewModel.setAscendingSets(ascending)
                showSetStylePicker = false
            },
            onDismiss = { showSetStylePicker = false },
        )
    }

    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text(text = stringResource(R.string.settings_restore_confirm_title)) },
            text = { Text(text = stringResource(R.string.settings_restore_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRestoreUri = null
                        viewModel.restoreBackup(uri)
                    },
                ) {
                    Text(text = stringResource(R.string.settings_restore_confirm_yes), color = Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) {
                    Text(text = stringResource(R.string.settings_reset_confirm_cancel))
                }
            },
        )
    }

    if (uiState.showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissResetConfirm,
            title = { Text(text = stringResource(R.string.settings_reset_confirm_title)) },
            text = { Text(text = stringResource(R.string.settings_reset_confirm_body)) },
            confirmButton = {
                TextButton(onClick = viewModel::confirmReset) {
                    Text(text = stringResource(R.string.settings_reset_confirm_yes), color = Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissResetConfirm) {
                    Text(text = stringResource(R.string.settings_reset_confirm_cancel))
                }
            },
        )
    }
}

private fun launchPicker(messenger: HrMessenger, launch: () -> Unit) {
    try {
        launch()
    } catch (e: ActivityNotFoundException) {
        // Some stripped-down devices ship without the system document picker.
        messenger.showError(R.string.settings_file_picker_unavailable)
    }
}

private fun appVersionName(context: Context): String =
    context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()

@StringRes
private fun backupMessage(event: BackupEvent): Int = when (event) {
    is BackupEvent.ExportFinished ->
        if (event.result == BackupResult.Success) R.string.settings_backup_success else R.string.settings_backup_failed
    is BackupEvent.CsvExportFinished ->
        if (event.result is CsvExportResult.Success) R.string.settings_backup_success else R.string.data_export_csv_failed
    is BackupEvent.RestoreFinished -> when (event.result) {
        BackupResult.Success -> R.string.settings_restore_success
        BackupResult.InvalidFile -> R.string.settings_restore_invalid
        BackupResult.NewerVersion -> R.string.settings_restore_newer
        BackupResult.IoError -> R.string.settings_restore_failed
    }
}

@Composable
internal fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular),
    ) { content() }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.overlineCase(),
        style = HrType.overline,
        color = HrColors.TextFaint,
        modifier = Modifier.padding(bottom = 2.dp).semantics { heading() },
    )
}

@Composable
private fun AccountSection(settings: SettingsEntity, onOpenProfileEdit: () -> Unit) {
    SettingsCard {
        SettingsRow(
            label = stringResource(R.string.settings_profile_row),
            value = displayNameOrFallback(settings.displayName),
            chevron = true,
            onClick = onOpenProfileEdit,
            showDivider = false,
        )
    }
}

@Composable
private fun NotificationsSection(reminderCount: Int, onOpenReminders: () -> Unit) {
    SettingsCard {
        SettingsRow(
            label = stringResource(R.string.settings_reminders_row),
            value = stringResource(R.string.settings_reminders_value, reminderCount),
            chevron = true,
            valueColor = HrColors.Accent,
            valueBold = true,
            onClick = onOpenReminders,
            showDivider = false,
        )
    }
}

@Composable
private fun DisplaySection(
    settings: SettingsEntity,
    viewModel: SettingsViewModel,
    themeMode: ThemeMode,
    onOpenThemePicker: () -> Unit,
) {
    SettingsCard {
        SettingsRow(
            label = stringResource(R.string.settings_theme_row),
            value = stringResource(
                when (themeMode) {
                    ThemeMode.System -> R.string.settings_theme_system
                    ThemeMode.Dark -> R.string.settings_theme_dark
                    ThemeMode.Light -> R.string.settings_theme_light
                },
            ),
            chevron = true,
            valueColor = HrColors.Accent,
            valueBold = true,
            onClick = onOpenThemePicker,
        )
        // English is labelled "Beta": some content (program names, tags) is still Vietnamese only.
        SettingsRow(
            label = stringResource(R.string.profile_settings_language),
            value = stringResource(if (settings.languageIsEnglish) R.string.profile_lang_en_beta else R.string.profile_lang_vi),
            chevron = true,
            onClick = viewModel::cycleLanguage,
            showDivider = false,
        )
        // The kg/cm ⇄ lb/in row is hidden: units are only applied on the Profile screen, so
        // switching would show mixed units across the app. Profile shows metric until units are
        // applied everywhere (see ProfileScreen's IMPERIAL_UNITS_ENABLED).
    }
}

/** P1-15 — crash reports. On (default) = ask after each crash whether to email the report; off =
 * never ask. The app has no internet permission, so the hint says how a report can leave. */
@Composable
private fun PrivacySection(crashReportsEnabled: Boolean, onCrashReportsChange: (Boolean) -> Unit) {
    val haptics = rememberHrHaptics()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.MinTouchTarget)
                    .toggleable(
                        value = crashReportsEnabled,
                        role = Role.Switch,
                        onValueChange = { enabled ->
                            haptics.perform(if (enabled) HapticEvent.ToggleOn else HapticEvent.ToggleOff)
                            onCrashReportsChange(enabled)
                        },
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(text = stringResource(R.string.settings_crash_reports_row), style = HrType.labelL, color = HrColors.TextHi)
                    AnimatedContent(
                        targetState = crashReportsEnabled,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "crashReportsSubtitle",
                    ) { enabled ->
                        Text(
                            text = stringResource(if (enabled) R.string.settings_crash_reports_on else R.string.settings_crash_reports_off),
                            style = HrType.bodyXS,
                            color = if (enabled) HrColors.Accent else HrColors.TextLow,
                        )
                    }
                }
                Switch(
                    checked = crashReportsEnabled,
                    onCheckedChange = null,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = HrColors.OnAccent,
                        checkedTrackColor = HrColors.AccentFill,
                        uncheckedThumbColor = HrColors.TextLow,
                        uncheckedTrackColor = HrColors.SurfaceInput,
                        uncheckedBorderColor = HrColors.Border,
                    ),
                )
            }
        }
        Text(
            text = stringResource(R.string.settings_crash_reports_hint),
            style = HrType.bodyXS,
            color = HrColors.TextLow,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

/** P0-8 — Legal & About. Rows navigate by route so this screen needs no knowledge of the pages. */
@Composable
private fun LegalSection(onOpenLegalPage: (route: String) -> Unit) {
    val open = stringResource(R.string.legal_row_open)
    SettingsCard {
        SettingsRow(
            label = stringResource(R.string.legal_disclaimer_row),
            value = open,
            chevron = true,
            onClick = { onOpenLegalPage(FitVietDestination.MedicalDisclaimer.route) },
        )
        SettingsRow(
            label = stringResource(R.string.legal_privacy_row),
            value = open,
            chevron = true,
            onClick = { onOpenLegalPage(FitVietDestination.PrivacyPolicy.route) },
        )
        SettingsRow(
            label = stringResource(R.string.legal_credits_row),
            value = open,
            chevron = true,
            onClick = { onOpenLegalPage(FitVietDestination.Credits.route) },
        )
        SettingsRow(
            label = stringResource(R.string.legal_about_row),
            value = open,
            chevron = true,
            onClick = { onOpenLegalPage(FitVietDestination.About.route) },
            showDivider = false,
        )
    }
}
