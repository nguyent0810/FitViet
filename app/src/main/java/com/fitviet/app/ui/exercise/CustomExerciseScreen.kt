package com.fitviet.app.ui.exercise

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.domain.CustomExerciseError
import com.fitviet.app.domain.MovementType
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.HrLoading
import com.fitviet.app.ui.common.HrSelectableChip
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.labelRes

/**
 * P1-7 — "Tạo bài tập riêng": name, muscle group, type, equipment and optional notes. On save it
 * hands the exercise's id to [onSaved] (the nav host opens its detail screen).
 *
 * W3-A — the same form edits an existing custom exercise ("Sửa bài tập riêng") and can delete it,
 * after a confirmation; [onDeleted] then leaves both the form and the exercise's detail.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomExerciseScreen(
    viewModel: CustomExerciseViewModel,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit,
    onDeleted: () -> Unit = onBack,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = rememberHrHaptics()
    val messenger = LocalHrMessenger.current
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.savedExerciseId) {
        uiState.savedExerciseId?.let {
            haptics.perform(HapticEvent.Confirm)
            onSaved(it)
        }
    }
    // A refused save (blank/taken name, no muscle group) buzzes Reject next to the inline error.
    LaunchedEffect(uiState.errors, uiState.missingMuscleGroup) {
        if (uiState.errors.isNotEmpty() || uiState.missingMuscleGroup) haptics.perform(HapticEvent.Reject)
    }
    LaunchedEffect(uiState.deleted) {
        if (uiState.deleted) {
            haptics.perform(HapticEvent.Confirm)
            messenger.show(R.string.w3a_custom_deleted, uiState.name.trim())
            onDeleted()
        }
    }
    LaunchedEffect(uiState.deleteFailed) {
        if (uiState.deleteFailed) {
            messenger.showError(R.string.w3a_custom_delete_failed)
            viewModel.consumeDeleteFailed()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(HrColors.Bg)) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.ScreenPaddingHorizontal, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HrBackChip(onClick = onBack)
        }
        when {
            uiState.isLoading -> HrLoading(modifier = Modifier.padding(horizontal = Dimens.ScreenPaddingHorizontal))
            uiState.notFound && uiState.isEditing -> HrEmptyState(
                title = stringResource(R.string.w3_exercise_not_found),
                actionLabel = stringResource(R.string.w3_common_back),
                onAction = onBack,
            )
            else -> CustomExerciseForm(
                uiState = uiState,
                viewModel = viewModel,
                onDelete = { confirmDelete = true },
            )
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = HrColors.Surface,
            title = { Text(stringResource(R.string.w3a_custom_delete_title, uiState.name.trim()), style = HrType.titleM, color = HrColors.TextHi) },
            text = { Text(stringResource(R.string.w3a_custom_delete_body), style = HrType.bodyM, color = HrColors.TextMid) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; viewModel.delete() }) {
                    Text(stringResource(R.string.w3a_custom_delete_confirm), style = HrType.labelL, color = HrColors.Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.workout_entry_cancel), style = HrType.labelL, color = HrColors.TextMid)
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomExerciseForm(uiState: CustomExerciseUiState, viewModel: CustomExerciseViewModel, onDelete: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(start = Dimens.ScreenPaddingHorizontal, end = Dimens.ScreenPaddingHorizontal, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(Dimens.SectionGapLarge),
    ) {
        Text(
            text = stringResource(if (uiState.isEditing) R.string.w3a_custom_edit_title else R.string.custom_exercise_title),
            style = HrType.headlineL,
            color = HrColors.TextHi,
            modifier = Modifier.semantics { heading() },
        )

        val nameLabel = stringResource(R.string.custom_exercise_name_label)
        FormSection(label = nameLabel) {
            val nameError = nameErrorRes(uiState.errors)?.let { stringResource(it) }
            FormTextField(
                value = uiState.name,
                onValueChange = viewModel::updateName,
                placeholder = stringResource(R.string.custom_exercise_name_placeholder),
                label = nameLabel,
                error = nameError,
                singleLine = true,
            )
            nameError?.let { ErrorText(it) }
        }

        FormSection(label = stringResource(R.string.custom_exercise_group_label)) {
            FlowRow(
                modifier = Modifier.selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MuscleGroup.entries.forEach { group ->
                    HrSelectableChip(
                        label = stringResource(group.labelRes()),
                        selected = uiState.muscleGroup == group,
                        onClick = { viewModel.selectMuscleGroup(group) },
                    )
                }
            }
            if (uiState.missingMuscleGroup) ErrorText(stringResource(R.string.custom_exercise_error_group))
        }

        FormSection(label = stringResource(R.string.custom_exercise_type_label)) {
            FlowRow(
                modifier = Modifier.selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HrSelectableChip(
                    label = stringResource(R.string.custom_exercise_type_compound),
                    selected = uiState.movementType == MovementType.COMPOUND,
                    onClick = { viewModel.selectMovementType(MovementType.COMPOUND) },
                )
                HrSelectableChip(
                    label = stringResource(R.string.custom_exercise_type_isolation),
                    selected = uiState.movementType == MovementType.ISOLATION,
                    onClick = { viewModel.selectMovementType(MovementType.ISOLATION) },
                )
            }
        }

        FormSection(label = stringResource(R.string.custom_exercise_equipment_label)) {
            FlowRow(
                modifier = Modifier.selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CUSTOM_EXERCISE_EQUIPMENT.forEach { value ->
                    HrSelectableChip(
                        label = stringResource(equipmentLabelRes(value)),
                        selected = uiState.equipment == value,
                        onClick = { viewModel.selectEquipment(value) },
                    )
                }
            }
        }

        // r2-motion-polish: how it moves, with a live preview of the animation it will get.
        CustomMotionSection(
            uiState = uiState,
            muscleLabel = uiState.muscleGroup?.let { stringResource(it.labelRes()) },
            equipmentLabel = stringResource(equipmentLabelRes(uiState.equipment)),
            onSelect = viewModel::selectMotion,
            onClear = viewModel::clearMotion,
        )

        val notesLabel = stringResource(R.string.custom_exercise_notes_label)
        FormSection(label = notesLabel) {
            FormTextField(
                value = uiState.notes,
                onValueChange = viewModel::updateNotes,
                placeholder = stringResource(R.string.custom_exercise_notes_placeholder),
                label = notesLabel,
                error = null,
                singleLine = false,
            )
        }

        val canSave = uiState.name.isNotBlank() && !uiState.isSaving && uiState.savedExerciseId == null && !uiState.isDeleting
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = HrDimens.CtaHeight)
                .clip(HrShapes.ButtonCta)
                .background(if (canSave) HrColors.AccentFill else HrColors.BarDim)
                .clickable(enabled = canSave, role = Role.Button, onClick = viewModel::save)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (uiState.isSaving) {
                CircularProgressIndicator(color = HrColors.OnAccent, strokeWidth = 2.dp, modifier = Modifier.size(18.dp).padding(end = 2.dp))
            }
            Text(
                text = stringResource(if (uiState.isEditing) R.string.w3a_custom_save_changes else R.string.custom_exercise_save),
                style = HrType.button,
                color = if (canSave || uiState.isSaving) HrColors.OnAccent else HrColors.TextLow,
                modifier = Modifier.padding(start = if (uiState.isSaving) 10.dp else 0.dp),
            )
        }
        if (uiState.isEditing) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonCta)
                    .border(1.dp, HrColors.DangerBorder, HrShapes.ButtonCta)
                    .clickable(enabled = !uiState.isDeleting && !uiState.isSaving, role = Role.Button, onClick = onDelete)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(FitVietIcons.Trash, contentDescription = null, tint = HrColors.Danger, modifier = Modifier.size(18.dp))
                Text(
                    text = stringResource(R.string.w3a_custom_delete),
                    style = HrType.labelL,
                    color = HrColors.Danger,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

private fun nameErrorRes(errors: Set<CustomExerciseError>): Int? = when {
    CustomExerciseError.NAME_BLANK in errors -> R.string.custom_exercise_error_name_blank
    CustomExerciseError.NAME_TOO_LONG in errors -> R.string.custom_exercise_error_name_too_long
    CustomExerciseError.NAME_TAKEN in errors -> R.string.custom_exercise_error_name_taken
    else -> null
}

private fun equipmentLabelRes(value: String): Int = when (value) {
    "Tạ đơn" -> R.string.program_equipment_dumbbells
    "Tạ đòn" -> R.string.program_equipment_barbell
    "Máy tập" -> R.string.custom_equipment_machine
    "Máy cáp" -> R.string.custom_equipment_cable
    "Dây kháng lực" -> R.string.custom_equipment_band
    "Tạ ấm" -> R.string.custom_equipment_kettlebell
    else -> R.string.program_equipment_none
}

@Composable
private fun FormSection(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(text = label, style = HrType.labelS, color = HrColors.TextLow)
        content()
    }
}

@Composable
private fun ErrorText(text: String) {
    Text(
        text = text,
        style = HrType.bodyXS,
        color = HrColors.Danger,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** Same look as the profile name field (SurfaceInput box, placeholder overlay). The field carries
 * its section label (TalkBack otherwise reads only "edit box") and any error. */
@Composable
private fun FormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    label: String,
    error: String?,
    singleLine: Boolean,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (singleLine) Dimens.MinTouchTarget else 110.dp)
            .clip(HrShapes.CardSmall)
            .background(HrColors.SurfaceInput)
            .border(1.dp, if (error != null) HrColors.Danger else HrColors.Border, HrShapes.CardSmall)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
    ) {
        if (value.isEmpty()) {
            Text(text = placeholder, style = HrType.bodyL, color = HrColors.TextFaint)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = HrType.bodyL.copy(color = HrColors.TextHi),
            cursorBrush = SolidColor(HrColors.Accent),
            modifier = Modifier.fillMaxWidth().semantics {
                contentDescription = label
                if (error != null) error(error)
            },
        )
    }
}
