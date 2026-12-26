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
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitviet.app.R
import com.fitviet.app.domain.ActivityLevel
import com.fitviet.app.domain.BiologicalSex
import com.fitviet.app.domain.BodyProfile
import com.fitviet.app.domain.BodyProfileForm
import com.fitviet.app.domain.NutritionGoal
import com.fitviet.app.domain.NutritionTargetsCalculator
import com.fitviet.app.ui.common.HrSelectableChip
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrBody
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDisplay
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.util.formatVi
import java.time.LocalDate

/**
 * P0-4 — the body profile the daily nutrition targets are computed from. Shown automatically the
 * first time the Nutrition tab opens (with a "later" option) and from Settings › Dinh dưỡng. The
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
    val preview = profile?.let { NutritionTargetsCalculator.targetsFor(it, currentYear) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = HrColors.Surface) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = Dimens.ScreenPaddingHorizontal, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(text = stringResource(R.string.body_profile_title), fontFamily = HrDisplay, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = HrColors.TextHi)
            Text(text = stringResource(R.string.body_profile_subtitle), fontFamily = HrBody, fontSize = 13.sp, color = HrColors.TextLow)

            FieldLabel(R.string.body_profile_sex)
            ChipRow {
                SEX_OPTIONS.forEach { (sex, labelRes) ->
                    HrSelectableChip(label = stringResource(labelRes), selected = form.sex == sex, onClick = { form = form.copy(sex = sex) })
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumberField(R.string.body_profile_birth_year, form.birthYear, KeyboardType.Number, Modifier.weight(1f)) { form = form.copy(birthYear = it) }
                NumberField(R.string.body_profile_height, form.heightCm, KeyboardType.Decimal, Modifier.weight(1f)) { form = form.copy(heightCm = it) }
                NumberField(R.string.body_profile_weight, form.weightKg, KeyboardType.Decimal, Modifier.weight(1f)) { form = form.copy(weightKg = it) }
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
                Text(text = stringResource(option.descriptionRes), fontFamily = HrBody, fontSize = 12.sp, color = HrColors.TextLow)
            }

            FieldLabel(R.string.body_profile_goal)
            ChipRow {
                GOAL_OPTIONS.forEach { (goal, labelRes) ->
                    HrSelectableChip(label = stringResource(labelRes), selected = form.goal == goal, onClick = { form = form.copy(goal = goal) })
                }
            }

            Text(
                text = if (preview != null) {
                    stringResource(R.string.body_profile_preview, formatVi(preview.kcal), preview.proteinG, preview.carbG, preview.fatG)
                } else {
                    stringResource(R.string.body_profile_incomplete)
                },
                fontFamily = HrBody,
                fontWeight = if (preview != null) FontWeight.Bold else FontWeight.Normal,
                fontSize = 14.sp,
                color = if (preview != null) HrColors.Accent else HrColors.TextLow,
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonCta)
                    .background(if (profile != null) HrColors.AccentFill else HrColors.Border)
                    .clickable(enabled = profile != null, role = Role.Button) { profile?.let(onSave) }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.body_profile_save),
                    fontFamily = HrBody,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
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
                    Text(text = stringResource(R.string.body_profile_skip), fontFamily = HrBody, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = HrColors.TextLow)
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
    Text(text = stringResource(textRes), fontFamily = HrBody, fontSize = 12.sp, color = HrColors.TextLow)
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
private fun NumberField(@StringRes labelRes: Int, value: String, keyboardType: KeyboardType, modifier: Modifier, onValueChange: (String) -> Unit) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = stringResource(labelRes), fontFamily = HrBody, fontSize = 12.sp, color = HrColors.TextLow, minLines = 2, maxLines = 2)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(HrShapes.CardSmall)
                .background(HrColors.SurfaceInput)
                .border(1.dp, HrColors.Border, HrShapes.CardSmall)
                .padding(horizontal = 12.dp, vertical = 12.dp),
        ) {
            BasicTextField(
                value = value,
                onValueChange = { onValueChange(it.take(MAX_FIELD_LENGTH)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                textStyle = TextStyle(fontFamily = HrBody, fontSize = 15.sp, color = HrColors.TextHi),
                cursorBrush = SolidColor(HrColors.Accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private const val MAX_FIELD_LENGTH = 6
