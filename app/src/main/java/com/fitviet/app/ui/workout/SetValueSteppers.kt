package com.fitviet.app.ui.workout

import com.fitviet.app.ui.common.overlineCase
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitviet.app.R
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDisplay
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.common.rememberHrHaptics

private const val WEIGHT_STEP_KG = 2.5
private const val REPS_STEP = 1

// Below this much room for the pair, the two steppers stack instead of sitting side by side. Side
// by side, each stepper is two 44dp buttons + two gaps + the number: 280dp leaves the number about
// 40dp, the least a 2-digit value still reads comfortably in. A 360dp-wide phone clears it for
// both the straight card and the (more padded) superset card; a 320dp one stacks.
private val SideBySideMinWidth = 280.dp
private val StepperPairGap = 10.dp
private val StepperInnerGap = 4.dp

private const val VALUE_MAX_FONT_SP = 28f
private const val VALUE_MIN_FONT_SP = 12f
// Rough advance widths (in em) of HrDisplay's ExtraBold digits and of the decimal separator —
// only a first guess for [StepperValueText]'s font size; a real overflow still shrinks it further.
private const val VALUE_DIGIT_EM = 0.6f
private const val VALUE_SEPARATOR_EM = 0.3f
private val ValueSidePadding = 3.dp

private enum class SetValueField { WEIGHT, REPS }

/**
 * The KG and REPS steppers for the set being logged, shared by the straight log card and the
 * active superset row so both get the same layout rules, direct entry and accessibility labels.
 *
 * Layout: the ± buttons are fixed 44dp circles and the number takes whatever is left (it used to
 * be the other way round — a fixed-minimum number squeezed the trailing "+" into an oval on a
 * 360dp screen). When even that leaves too little for the number, the pair stacks vertically.
 *
 * Tapping a number opens a small dialog to type the value directly ([onSetWeight]/[onSetReps]).
 * The dialog state lives here, so it goes away with this composable when the phase changes.
 */
@Composable
internal fun SetValueSteppers(
    weightKg: Double,
    reps: Int,
    onAdjustWeight: (Double) -> Unit,
    onAdjustReps: (Int) -> Unit,
    onSetWeight: (Double) -> Unit,
    onSetReps: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editing by remember { mutableStateOf<SetValueField?>(null) }
    // W3-A — a step ticks; a step past 0 kg / 1 rep / the ceiling is refused with a Reject buzz.
    val haptics = rememberHrHaptics()
    val stepWeight: (Double) -> Unit = { delta ->
        haptics.perform(WorkoutFeedback.weightStep(weightKg, delta))
        onAdjustWeight(delta)
    }
    val stepReps: (Int) -> Unit = { delta ->
        haptics.perform(WorkoutFeedback.repsStep(reps, delta))
        onAdjustReps(delta)
    }

    BoxWithConstraints(modifier = modifier) {
        if (maxWidth < SideBySideMinWidth) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                WeightStepper(weightKg = weightKg, onAdjustWeight = stepWeight, onEdit = { editing = SetValueField.WEIGHT }, modifier = Modifier.fillMaxWidth())
                RepsStepper(reps = reps, onAdjustReps = stepReps, onEdit = { editing = SetValueField.REPS }, modifier = Modifier.fillMaxWidth())
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(StepperPairGap)) {
                WeightStepper(weightKg = weightKg, onAdjustWeight = stepWeight, onEdit = { editing = SetValueField.WEIGHT }, modifier = Modifier.weight(1f))
                RepsStepper(reps = reps, onAdjustReps = stepReps, onEdit = { editing = SetValueField.REPS }, modifier = Modifier.weight(1f))
            }
        }
    }

    when (editing) {
        SetValueField.WEIGHT -> WeightEntryDialog(currentKg = weightKg, onConfirm = onSetWeight, onDismiss = { editing = null })
        SetValueField.REPS -> RepsEntryDialog(currentReps = reps, onConfirm = onSetReps, onDismiss = { editing = null })
        null -> Unit
    }
}

@Composable
private fun WeightStepper(weightKg: Double, onAdjustWeight: (Double) -> Unit, onEdit: () -> Unit, modifier: Modifier = Modifier) {
    HrStepper(
        label = stringResource(R.string.workout_stepper_kg_label),
        value = formatSetWeight(weightKg),
        decrementDescription = stringResource(R.string.workout_a11y_decrease_weight),
        incrementDescription = stringResource(R.string.workout_a11y_increase_weight),
        editDescription = stringResource(R.string.workout_entry_weight_title),
        onDecrement = { onAdjustWeight(-WEIGHT_STEP_KG) },
        onIncrement = { onAdjustWeight(WEIGHT_STEP_KG) },
        onEdit = onEdit,
        modifier = modifier,
    )
}

@Composable
private fun RepsStepper(reps: Int, onAdjustReps: (Int) -> Unit, onEdit: () -> Unit, modifier: Modifier = Modifier) {
    HrStepper(
        label = stringResource(R.string.workout_stepper_reps_label),
        value = reps.toString(),
        decrementDescription = stringResource(R.string.workout_a11y_decrease_reps),
        incrementDescription = stringResource(R.string.workout_a11y_increase_reps),
        editDescription = stringResource(R.string.workout_entry_reps_title),
        onDecrement = { onAdjustReps(-REPS_STEP) },
        onIncrement = { onAdjustReps(REPS_STEP) },
        onEdit = onEdit,
        modifier = modifier,
    )
}

/** A bare numeral under an uppercase "KG"/"REPS" label, flanked by ±, per the mock — the unit lives
 * in the label above rather than next to the number. The number sits in a slightly recessed well:
 * the only visual hint that it can be tapped to type a value. */
@Composable
private fun HrStepper(
    label: String,
    value: String,
    decrementDescription: String,
    incrementDescription: String,
    editDescription: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = label.overlineCase(),
            style = HrType.overline,
            color = HrColors.TextLow,
            // The value well below already announces "<value> <label>".
            modifier = Modifier.clearAndSetSemantics { },
        )
        // A Row measures its unweighted children first, so the two fixed-size buttons always get
        // their full 44dp and only the weighted value slot absorbs a narrow parent.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(StepperInnerGap),
        ) {
            HrStepperButton(symbol = "–", description = decrementDescription, onClick = onDecrement)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .height(Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonSmall)
                    .background(HrColors.SurfaceInput)
                    .clickable(role = Role.Button, onClickLabel = editDescription, onClick = onEdit)
                    .semantics { contentDescription = "$value $label" },
                contentAlignment = Alignment.Center,
            ) {
                StepperValueText(value = value, availableWidth = maxWidth - ValueSidePadding * 2)
            }
            HrStepperButton(symbol = "+", description = incrementDescription, onClick = onIncrement)
        }
    }
}

/**
 * The stepper's number, sized to fit [availableWidth] on one line. Compose UI 1.7 has no built-in
 * text autosize, so the size is estimated up front from the character count (no shrink-over-several-
 * frames flicker on every ± tap); if the estimate was still too generous for the real glyphs or the
 * user's font scale, the overflow callback steps it down until it fits.
 */
@Composable
private fun StepperValueText(value: String, availableWidth: Dp) {
    val fontScale = LocalDensity.current.fontScale
    var widthEm = 0f
    for (char in value) {
        widthEm += if (char.isDigit()) VALUE_DIGIT_EM else VALUE_SEPARATOR_EM
    }
    // dp available / (em needed * dp per sp) = the largest sp size whose estimated width still fits.
    val estimatedSp = if (widthEm > 0f && fontScale > 0f) availableWidth.value / (widthEm * fontScale) else VALUE_MAX_FONT_SP
    var shrinkStepsSp by remember(value, availableWidth, fontScale) { mutableIntStateOf(0) }
    val fontSizeSp = (estimatedSp.coerceIn(VALUE_MIN_FONT_SP, VALUE_MAX_FONT_SP) - shrinkStepsSp).coerceAtLeast(VALUE_MIN_FONT_SP)

    Text(
        text = value,
        fontFamily = HrDisplay,
        fontWeight = FontWeight.ExtraBold,
        fontSize = fontSizeSp.sp,
        color = HrColors.TextHi,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        onTextLayout = { result ->
            if (result.hasVisualOverflow && fontSizeSp > VALUE_MIN_FONT_SP) shrinkStepsSp += 1
        },
        // The well's own semantics already carry the value.
        modifier = Modifier.clearAndSetSemantics { },
    )
}

@Composable
private fun HrStepperButton(symbol: String, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(Dimens.MinTouchTarget)
            .clip(CircleShape)
            .background(HrColors.BtnCircle)
            .clickable(role = Role.Button, onClick = onClick)
            // The glyph alone reads as "dash"/"plus" to a screen reader — say what it changes.
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            style = HrType.titleM,
            color = HrColors.Accent,
            modifier = Modifier.clearAndSetSemantics { },
        )
    }
}
