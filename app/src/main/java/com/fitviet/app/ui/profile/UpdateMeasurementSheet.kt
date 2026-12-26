package com.fitviet.app.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.ui.common.overlineCase
import com.fitviet.app.data.local.entity.MeasurementEntity
import com.fitviet.app.domain.BodyMetric
import com.fitviet.app.domain.MeasurementValues
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.formatWeight
import java.time.LocalDate
import com.fitviet.app.ui.common.TestTags
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.ExperimentalComposeUiApi

/** Parses either "72.5" or the Vietnamese-typed "72,5". Blank/invalid -> null (field left unset). */
private fun String.toMeasurementOrNull(): Double? = trim().replace(',', '.').toDoubleOrNull()

private val BODY_METRICS = listOf(BodyMetric.WEIGHT, BodyMetric.BODY_FAT)
private val GIRTH_METRICS = listOf(BodyMetric.CHEST, BodyMetric.WAIST, BodyMetric.HIPS, BodyMetric.THIGH, BodyMetric.ARM)

/**
 * The check-in sheet (P1-9): weight and body fat, then five girths, two per row. Every field is
 * optional; a value outside the metric's plausible range is flagged inline and blocks saving rather
 * than storing a typo like "720 kg". When editing, the entry's date is shown (it is kept as-is).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun UpdateMeasurementSheet(
    prefill: MeasurementEntity?,
    isEditing: Boolean,
    onSave: (MeasurementValues) -> Unit,
    onDismiss: () -> Unit,
) {
    val initial = remember(prefill) { MeasurementValues.of(prefill) }
    val texts = remember(prefill) {
        mutableStateMapOf<BodyMetric, String>().apply {
            BodyMetric.entries.forEach { put(it, initial[it]?.let(::formatWeight).orEmpty()) }
        }
    }
    val values = MeasurementValues(
        weightKg = texts[BodyMetric.WEIGHT]?.toMeasurementOrNull(),
        bodyFatPercent = texts[BodyMetric.BODY_FAT]?.toMeasurementOrNull(),
        chestCm = texts[BodyMetric.CHEST]?.toMeasurementOrNull(),
        waistCm = texts[BodyMetric.WAIST]?.toMeasurementOrNull(),
        hipsCm = texts[BodyMetric.HIPS]?.toMeasurementOrNull(),
        thighCm = texts[BodyMetric.THIGH]?.toMeasurementOrNull(),
        armCm = texts[BodyMetric.ARM]?.toMeasurementOrNull(),
    )
    val invalid = values.invalidMetrics().toSet()
    val canSave = invalid.isEmpty() && (isEditing || !values.isEmpty)
    val haptics = LocalHapticFeedback.current

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = HrColors.Surface) {
        Column(
            modifier = Modifier
                // P1-14: a sheet is its own window, so re-expose testTags (see TestTags).
                .semantics { testTagsAsResourceId = true }
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = Dimens.ScreenPaddingHorizontal, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(if (isEditing) R.string.profile_update_sheet_edit_title else R.string.profile_update_sheet_title),
                    style = HrType.titleL,
                    color = HrColors.TextHi,
                    modifier = Modifier.semantics { heading() },
                )
                val date = prefill?.takeIf { isEditing }?.let { LocalDate.ofEpochDay(it.epochDay) } ?: LocalDate.now()
                Text(
                    text = stringResource(R.string.measure_sheet_subtitle, "${date.dayOfMonth}/${date.monthValue}/${date.year}"),
                    style = HrType.bodyS,
                    color = HrColors.TextLow,
                )
            }
            SheetSectionLabel(stringResource(R.string.measure_section_body))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BODY_METRICS.forEach { metric ->
                    MeasurementField(metric, texts[metric].orEmpty(), metric in invalid, { texts[metric] = it }, Modifier.weight(1f))
                }
            }
            SheetSectionLabel(stringResource(R.string.measure_section_girth))
            GIRTH_METRICS.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { metric ->
                        MeasurementField(metric, texts[metric].orEmpty(), metric in invalid, { texts[metric] = it }, Modifier.weight(1f))
                    }
                    if (pair.size == 1) Box(Modifier.weight(1f))
                }
            }
            Text(text = stringResource(R.string.measure_sheet_hint), style = HrType.bodyXS, color = HrColors.TextLow)
            val saveLabel = stringResource(R.string.profile_update_save)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonCta)
                    .background(if (canSave) HrColors.AccentFill else HrColors.SurfaceInput)
                    .pressScale(enabled = canSave, role = Role.Button) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave(values)
                    }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = saveLabel, style = HrType.button, color = if (canSave) HrColors.OnAccent else HrColors.TextFaint)
            }
        }
    }
}

@Composable
private fun SheetSectionLabel(text: String) {
    Text(text = text.overlineCase(), style = HrType.overline, color = HrColors.TextFaint, modifier = Modifier.semantics { heading() })
}

@Composable
private fun MeasurementField(
    metric: BodyMetric,
    value: String,
    isInvalid: Boolean,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = LocalFocusManager.current
    val label = stringResource(metric.labelRes())
    val unit = stringResource(metric.unitRes(), "").trim()
    val errorText = stringResource(R.string.measure_invalid, formatWeight(metric.validRange.start), formatWeight(metric.validRange.endInclusive))
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = label, style = HrType.labelXS, color = HrColors.TextLow, maxLines = 1)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.MinTouchTarget)
                .clip(HrShapes.CardSmall)
                .background(HrColors.SurfaceInput)
                .border(if (isInvalid) 1.5.dp else 1.dp, if (isInvalid) HrColors.Danger else HrColors.Border, HrShapes.CardSmall)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = value,
                onValueChange = { input -> onValueChange(input.filter { it.isDigit() || it == ',' || it == '.' }.take(6)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Next) }),
                textStyle = HrType.bodyL.copy(color = HrColors.TextHi),
                cursorBrush = SolidColor(HrColors.Accent),
                modifier = Modifier
                    .weight(1f)
                    .testTag(TestTags.measureField(metric.name))
                    .semantics {
                        contentDescription = label
                        if (isInvalid) error(errorText)
                    },
            )
            Text(text = unit, style = HrType.bodyS, color = HrColors.TextFaint)
        }
        if (isInvalid) {
            Text(text = errorText, style = HrType.caption, color = HrColors.Danger)
        }
    }
}
