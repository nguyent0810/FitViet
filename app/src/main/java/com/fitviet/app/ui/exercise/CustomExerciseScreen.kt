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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.domain.CustomExerciseError
import com.fitviet.app.domain.MovementType
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.HrSelectableChip
import com.fitviet.app.ui.theme.Danger
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrBody
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDisplay
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.util.labelRes

/** P1-7 — "Tạo bài tập riêng": name, muscle group, type, equipment and optional notes. On save it
 * hands the new exercise's id to [onSaved] (the nav host opens its detail screen). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomExerciseScreen(viewModel: CustomExerciseViewModel, onBack: () -> Unit, onSaved: (Long) -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.savedExerciseId) {
        uiState.savedExerciseId?.let(onSaved)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HrColors.Bg)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.ScreenPaddingHorizontal, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(Dimens.SectionGapLarge),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HrBackChip(onClick = onBack)
        }
        Text(
            text = stringResource(R.string.custom_exercise_title),
            fontFamily = HrDisplay,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 26.sp,
            color = HrColors.TextHi,
        )

        FormSection(label = stringResource(R.string.custom_exercise_name_label)) {
            FormTextField(
                value = uiState.name,
                onValueChange = viewModel::updateName,
                placeholder = stringResource(R.string.custom_exercise_name_placeholder),
                singleLine = true,
            )
            nameErrorRes(uiState.errors)?.let { ErrorText(stringResource(it)) }
        }

        FormSection(label = stringResource(R.string.custom_exercise_group_label)) {
            FlowRow(
                modifier = Modifier.selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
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
            Row(modifier = Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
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
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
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

        FormSection(label = stringResource(R.string.custom_exercise_notes_label)) {
            FormTextField(
                value = uiState.notes,
                onValueChange = viewModel::updateNotes,
                placeholder = stringResource(R.string.custom_exercise_notes_placeholder),
                singleLine = false,
            )
        }

        val canSave = uiState.name.isNotBlank() && !uiState.isSaving && uiState.savedExerciseId == null
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.MinTouchTarget)
                .clip(HrShapes.ButtonCta)
                .background(if (canSave) HrColors.Accent else HrColors.Surface)
                .let { if (canSave) it.clickable(role = Role.Button, onClick = viewModel::save) else it }
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.custom_exercise_save),
                fontFamily = HrBody,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = if (canSave) HrColors.OnAccent else HrColors.TextFaint,
            )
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
        Text(text = label, fontFamily = HrBody, fontSize = 13.sp, color = HrColors.TextLow)
        content()
    }
}

@Composable
private fun ErrorText(text: String) {
    Text(text = text, fontFamily = HrBody, fontSize = 12.sp, color = Danger)
}

/** Same look as the profile name field (SurfaceInput box, placeholder overlay). */
@Composable
private fun FormTextField(value: String, onValueChange: (String) -> Unit, placeholder: String, singleLine: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (singleLine) Dimens.MinTouchTarget else 110.dp)
            .clip(HrShapes.CardSmall)
            .background(HrColors.SurfaceInput)
            .border(1.dp, HrColors.Border, HrShapes.CardSmall)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        if (value.isEmpty()) {
            Text(text = placeholder, fontFamily = HrBody, fontSize = 15.sp, lineHeight = 21.sp, color = HrColors.TextFaint)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = TextStyle(fontFamily = HrBody, fontSize = 15.sp, lineHeight = 21.sp, color = HrColors.TextHi),
            cursorBrush = SolidColor(HrColors.Accent),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
