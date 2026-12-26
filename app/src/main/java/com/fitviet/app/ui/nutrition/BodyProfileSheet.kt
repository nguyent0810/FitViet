package com.fitviet.app.ui.nutrition

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.domain.ActivityLevel
import com.fitviet.app.domain.BiologicalSex
import com.fitviet.app.domain.BodyProfile
import com.fitviet.app.domain.BodyProfileForm
import com.fitviet.app.domain.NutritionGoal
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.ui.common.HrSelectableChip
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.formatVi
import java.time.LocalDate

/**
 * P0-4 — the body profile the daily nutrition targets are computed from. Opened from the Nutrition
 * tab's prompt card / targets row, onboarding (with a "later" option) and Settings › Dinh dưỡng. The
 * computed targets preview live as the user types; saving is only possible with a valid profile.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BodyProfileSheet(
    initial: BodyProfileForm,
    onSave: (BodyProfile) -> Unit,
    onDismiss: () -> Unit,
    showSkip: Boolean,
) {
    var form by remember(initial) { mutableStateOf(initial) }
    val currentYear = remember { LocalDate.now().year }
    val profile = form.toProfile(currentYear)
    // W2-J — the same weight-gain rule as saving, so the preview never differs from what is stored.
    val preview = form.previewTargets(currentYear)

    val sheetState = rememberFullSheetState()
    val haptics = rememberHrHaptics()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = HrColors.Surface) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = Dimens.ScreenPaddingHorizontal, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.body_profile_title),
                style = HrType.titleM,
                color = HrColors.TextHi,
                modifier = Modifier.semantics { heading() },
            )
            Text(text = stringResource(R.string.body_profile_subtitle), style = HrType.bodyS, color = HrColors.TextLow)

            FieldLabel(R.string.body_profile_sex)
            ChipRow {
                SEX_OPTIONS.forEach { (sex, labelRes) ->
                    HrSelectableChip(label = stringResource(labelRes), selected = form.sex == sex, onClick = { form = form.copy(sex = sex) })
                }
            }

            // W3-B — three narrow columns can't hold "Chiều cao (cm)" at large font scales: stack them.
            if (LocalDensity.current.fontScale > 1.3f) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberField(R.string.body_profile_birth_year, form.birthYear, KeyboardType.Number, Modifier.fillMaxWidth(), labelLines = 1) { form = form.copy(birthYear = it) }
                    NumberField(R.string.body_profile_height, form.heightCm, KeyboardType.Decimal, Modifier.fillMaxWidth(), labelLines = 1) { form = form.copy(heightCm = it) }
                    NumberField(R.string.body_profile_weight, form.weightKg, KeyboardType.Decimal, Modifier.fillMaxWidth(), labelLines = 1) { form = form.copy(weightKg = it) }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberField(R.string.body_profile_birth_year, form.birthYear, KeyboardType.Number, Modifier.weight(1f)) { form = form.copy(birthYear = it) }
                    NumberField(R.string.body_profile_height, form.heightCm, KeyboardType.Decimal, Modifier.weight(1f)) { form = form.copy(heightCm = it) }
                    NumberField(R.string.body_profile_weight, form.weightKg, KeyboardType.Decimal, Modifier.weight(1f)) { form = form.copy(weightKg = it) }
                }
            }

            FieldLabel(R.string.body_profile_activity)
            ChipRow {
                ACTIVITY_OPTIONS.forEach { option ->
                    HrSelectableChip(
                        label = stringResource(option.labelRes),
                        selected = form.activityLevel == option.level,
                        onClick = { form = form.copy(activityLevel = option.level) },
                    )
                }
            }
            ACTIVITY_OPTIONS.firstOrNull { it.level == form.activityLevel }?.let { option ->
                Text(text = stringResource(option.descriptionRes), style = HrType.bodyXS, color = HrColors.TextLow)
            }

            FieldLabel(R.string.body_profile_goal)
            ChipRow {
                GOAL_OPTIONS.forEach { (goal, labelRes) ->
                    // The stored "Tăng cân" flag rides on BULK: name the chip after what will be saved.
                    val label = if (goal == NutritionGoal.BULK && form.weightGain) R.string.w1f_goal_gain_weight_title else labelRes
                    HrSelectableChip(label = stringResource(label), selected = form.goal == goal, onClick = { form = form.copy(goal = goal) })
                }
            }

            Text(
                text = if (preview != null) {
                    stringResource(R.string.body_profile_preview, formatVi(preview.kcal), preview.proteinG, preview.carbG, preview.fatG)
                } else {
                    stringResource(R.string.body_profile_incomplete)
                },
                style = if (preview != null) HrType.labelM else HrType.bodyM,
                color = if (preview != null) HrColors.Accent else HrColors.TextLow,
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonCta)
                    .background(if (profile != null) HrColors.AccentFill else HrColors.Border)
                    .clickable(enabled = profile != null, role = Role.Button) {
                        profile?.let {
                            haptics.perform(HapticEvent.Confirm)
                            onSave(it)
                        }
                    }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.body_profile_save),
                    style = HrType.button,
                    color = if (profile != null) HrColors.OnAccent else HrColors.TextLow,
                )
            }
            if (showSkip) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .clip(HrShapes.ButtonSmall)
                        .clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = stringResource(R.string.body_profile_skip), style = HrType.labelM, color = HrColors.TextLow)
                }
            }
        }
    }
}

private data class ActivityOption(val level: ActivityLevel, @StringRes val labelRes: Int, @StringRes val descriptionRes: Int)

private val SEX_OPTIONS = listOf(
    BiologicalSex.MALE to R.string.body_profile_sex_male,
    BiologicalSex.FEMALE to R.string.body_profile_sex_female,
)

private val ACTIVITY_OPTIONS = listOf(
    ActivityOption(ActivityLevel.SEDENTARY, R.string.body_profile_activity_sedentary, R.string.body_profile_activity_sedentary_desc),
    ActivityOption(ActivityLevel.LIGHT, R.string.body_profile_activity_light, R.string.body_profile_activity_light_desc),
    ActivityOption(ActivityLevel.MODERATE, R.string.body_profile_activity_moderate, R.string.body_profile_activity_moderate_desc),
    ActivityOption(ActivityLevel.ACTIVE, R.string.body_profile_activity_active, R.string.body_profile_activity_active_desc),
    ActivityOption(ActivityLevel.VERY_ACTIVE, R.string.body_profile_activity_very_active, R.string.body_profile_activity_very_active_desc),
)

private val GOAL_OPTIONS = listOf(
    NutritionGoal.CUT to R.string.body_profile_goal_cut,
    NutritionGoal.MAINTAIN to R.string.body_profile_goal_maintain,
    NutritionGoal.BULK to R.string.body_profile_goal_bulk,
)

@Composable
private fun FieldLabel(@StringRes textRes: Int) {
    Text(text = stringResource(textRes), style = HrType.labelXS, color = HrColors.TextLow)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
private fun NumberField(
    @StringRes labelRes: Int,
    value: String,
    keyboardType: KeyboardType,
    modifier: Modifier,
    labelLines: Int = 2,
    onValueChange: (String) -> Unit,
) {
    val label = stringResource(labelRes)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = label, style = HrType.labelXS, color = HrColors.TextLow, minLines = labelLines, maxLines = labelLines, overflow = TextOverflow.Ellipsis)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(HrShapes.CardSmall)
                .background(HrColors.SurfaceInput)
                .border(1.dp, HrColors.Border, HrShapes.CardSmall)
                .heightIn(min = Dimens.MinTouchTarget)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicTextField(
                value = value,
                onValueChange = { onValueChange(it.take(MAX_FIELD_LENGTH)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                textStyle = HrType.bodyL.copy(color = HrColors.TextHi),
                cursorBrush = SolidColor(HrColors.Accent),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            )
        }
    }
}

private const val MAX_FIELD_LENGTH = 6
