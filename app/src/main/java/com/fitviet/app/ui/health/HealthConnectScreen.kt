package com.fitviet.app.ui.health

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.health.AndroidHealthConnectGateway
import com.fitviet.app.health.HealthConnectAvailability
import com.fitviet.app.health.HealthPermissions
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.HrLoading
import com.fitviet.app.ui.common.HrMessageKind
import com.fitviet.app.ui.common.HrMessenger
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType

/**
 * Settings › Kết nối Health Connect (P1-10). Optional and off by default. Handles: Health Connect
 * missing or outdated (Play Store link), built into Android 14+, permission dialog denied, and
 * permissions revoked later in Health Connect (the switch stays on but explains that nothing is
 * written until they are granted again; the sync itself is a no-op then, never a crash).
 */
@Composable
fun HealthConnectScreen(viewModel: HealthConnectViewModel, onBack: () -> Unit, onOpenPrivacy: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val event by viewModel.event.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val messenger = LocalHrMessenger.current
    val haptics = LocalHapticFeedback.current

    val permissionLauncher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { granted ->
        viewModel.onPermissionResult(granted)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    LaunchedEffect(event) {
        val (kind, count) = event ?: return@LaunchedEffect
        when (kind) {
            HealthEvent.Enabled -> {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                messenger.show(R.string.hc_enabled_message, kind = HrMessageKind.Success)
            }
            HealthEvent.Disabled -> messenger.show(R.string.hc_disabled_message)
            HealthEvent.Imported -> messenger.show(R.string.hc_import_done, count, kind = HrMessageKind.Success)
            HealthEvent.ImportedNone -> messenger.show(R.string.hc_import_none)
            HealthEvent.ImportNoPermission -> messenger.showError(R.string.hc_import_no_permission)
            HealthEvent.ImportFailed -> messenger.showError(R.string.hc_import_failed, onRetry = viewModel::importWeights)
            HealthEvent.Unavailable -> messenger.showError(R.string.hc_status_not_installed)
        }
        viewModel.consumeEvent()
    }

    val requestPermissions: () -> Unit = {
        try {
            permissionLauncher.launch(HealthPermissions.REQUESTED)
        } catch (e: ActivityNotFoundException) {
            messenger.showError(R.string.hc_status_not_installed)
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
            Text(text = stringResource(R.string.hc_title), style = HrType.headlineM, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })
        }
        Card {
            Text(text = stringResource(R.string.hc_intro), style = HrType.bodyM, color = HrColors.TextMid)
            DataLine(mark = "↑", text = stringResource(R.string.hc_data_workouts))
            DataLine(mark = "↑", text = stringResource(R.string.hc_data_weight_write))
            DataLine(mark = "↓", text = stringResource(R.string.hc_data_weight_read))
        }
        when (state.availability) {
            null -> HrLoading()
            HealthConnectAvailability.NOT_SUPPORTED -> Card {
                Text(text = stringResource(R.string.hc_status_not_supported), style = HrType.bodyM, color = HrColors.TextMid)
            }
            HealthConnectAvailability.NOT_INSTALLED, HealthConnectAvailability.UPDATE_REQUIRED -> Card {
                Text(
                    text = stringResource(
                        if (state.availability == HealthConnectAvailability.NOT_INSTALLED) R.string.hc_status_not_installed else R.string.hc_status_update,
                    ),
                    style = HrType.bodyM,
                    color = HrColors.TextMid,
                )
                PrimaryButton(text = stringResource(R.string.hc_open_play)) { openPlayStore(context, messenger) }
            }
            HealthConnectAvailability.AVAILABLE -> Card {
                ToggleRow(
                    checked = state.enabled,
                    onToggle = { on ->
                        if (on) {
                            if (viewModel.requestEnable()) requestPermissions()
                        } else {
                            viewModel.disable()
                        }
                    },
                )
                when {
                    state.permissionsRevoked -> Notice(text = stringResource(R.string.hc_permissions_revoked)) {
                        SecondaryButton(text = stringResource(R.string.hc_grant_again), onClick = requestPermissions)
                    }
                    state.permissionDenied && !state.enabled -> Notice(text = stringResource(R.string.hc_permission_denied)) {
                        SecondaryButton(text = stringResource(R.string.hc_grant_again), onClick = requestPermissions)
                        SecondaryButton(text = stringResource(R.string.hc_open_settings)) { openManage(context, messenger) }
                    }
                    state.enabled -> {
                        Text(text = stringResource(R.string.hc_enabled_body), style = HrType.bodyS, color = HrColors.TextLow)
                        if (state.canRead) {
                            SecondaryButton(
                                text = stringResource(if (state.importing) R.string.hc_importing else R.string.hc_import_weights),
                                enabled = !state.importing,
                                onClick = viewModel::importWeights,
                            )
                        } else {
                            Text(text = stringResource(R.string.hc_read_not_granted), style = HrType.bodyXS, color = HrColors.TextLow)
                        }
                        SecondaryButton(text = stringResource(R.string.hc_open_settings)) { openManage(context, messenger) }
                    }
                }
            }
        }
        Text(text = stringResource(R.string.hc_privacy_footer), style = HrType.bodyXS, color = HrColors.TextLow)
        SecondaryButton(text = stringResource(R.string.legal_privacy_row), onClick = onOpenPrivacy)
    }
}

private fun openPlayStore(context: Context, messenger: HrMessenger) {
    try {
        context.startActivity(AndroidHealthConnectGateway.playStoreIntent())
    } catch (e: ActivityNotFoundException) {
        try {
            context.startActivity(AndroidHealthConnectGateway.playStoreWebIntent())
        } catch (e2: ActivityNotFoundException) {
            messenger.showError(R.string.hc_play_unavailable)
        }
    }
}

private fun openManage(context: Context, messenger: HrMessenger) {
    try {
        context.startActivity(AndroidHealthConnectGateway.manageIntent(context).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: ActivityNotFoundException) {
        messenger.showError(R.string.hc_status_not_installed)
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .padding(Dimens.CardPaddingLarge),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) { content() }
}

@Composable
private fun DataLine(mark: String, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.semantics(mergeDescendants = true) {}) {
        Box(
            modifier = Modifier.clip(HrShapes.ButtonSmall).background(HrColors.SurfaceAccent).padding(horizontal = 8.dp, vertical = 2.dp),
        ) { Text(text = mark, style = HrType.labelM, color = HrColors.Accent) }
        Text(text = text, style = HrType.bodyS, color = HrColors.TextHi)
    }
}

@Composable
private fun ToggleRow(checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onToggle),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = stringResource(R.string.hc_toggle), style = HrType.labelL, color = HrColors.TextHi)
            Text(
                text = stringResource(if (checked) R.string.hc_toggle_on else R.string.hc_toggle_off),
                style = HrType.bodyXS,
                color = if (checked) HrColors.Accent else HrColors.TextLow,
            )
        }
        Switch(
            checked = checked,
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

@Composable
private fun Notice(text: String, actions: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardSmall)
            .background(HrColors.DangerSurface)
            .border(1.dp, HrColors.DangerBorder, HrShapes.CardSmall)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(text = text, style = HrType.bodyS, color = HrColors.TextHi)
        actions()
    }
}

@Composable
private fun PrimaryButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonCta)
            .background(HrColors.AccentFill)
            .pressScale(onClick = onClick)
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text = text, style = HrType.button, color = HrColors.OnAccent) }
}

@Composable
private fun SecondaryButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonCta)
            .border(1.dp, HrColors.BorderAccentDim, HrShapes.ButtonCta)
            .pressScale(enabled = enabled, onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text = text, style = HrType.labelM, color = if (enabled) HrColors.Accent else HrColors.TextFaint) }
}
