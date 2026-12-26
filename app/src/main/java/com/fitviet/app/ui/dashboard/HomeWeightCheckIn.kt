package com.fitviet.app.ui.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fitviet.app.R
import com.fitviet.app.data.repository.ProfileRepository
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.ui.common.HrMessageKind
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.ui.profile.ProfileViewModel
import com.fitviet.app.ui.profile.UpdateMeasurementSheet
import com.fitviet.app.util.formatWeight

/**
 * r2-craft-rest — Home's "Cập nhật cân nặng" quick action opens the check-in sheet right on Home and
 * keeps the user there: save confirms with a snackbar ("Đã lưu cân nặng: 68,5 kg", with "Xem" to open
 * the body measurements on Profile), dismiss just closes the sheet. It used to navigate to Profile and
 * leave the user there after saving.
 *
 * Call it from the Home destination; it renders the sheet while open and returns the "open" action
 * for the quick-action button.
 */
@Composable
fun homeWeightCheckIn(repository: ProfileRepository, onOpenProfile: () -> Unit): () -> Unit {
    val viewModel: ProfileViewModel = viewModel(key = "home_weight_check_in", factory = ProfileViewModel.Factory(repository))
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val messenger = LocalHrMessenger.current
    val haptics = rememberHrHaptics()
    if (uiState.showUpdateSheet) {
        UpdateMeasurementSheet(
            prefill = uiState.latestMeasurement,
            isEditing = false,
            onSave = { values ->
                viewModel.saveMeasurement(values) {
                    haptics.perform(HapticEvent.Confirm)
                    val weight = values.weightKg
                    if (weight != null) {
                        messenger.show(
                            R.string.r2cr_home_weight_saved,
                            formatWeight(weight),
                            kind = HrMessageKind.Success,
                            actionLabel = R.string.r2cr_home_weight_view,
                            onAction = onOpenProfile,
                        )
                    } else {
                        messenger.show(
                            R.string.r2cr_home_measurements_saved,
                            kind = HrMessageKind.Success,
                            actionLabel = R.string.r2cr_home_weight_view,
                            onAction = onOpenProfile,
                        )
                    }
                }
            },
            onDismiss = viewModel::dismissUpdateSheet,
        )
    }
    return viewModel::openUpdateSheet
}
