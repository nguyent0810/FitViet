package com.fitviet.app.ui.nutrition

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.MealEntity
import com.fitviet.app.domain.FoodPortion
import com.fitviet.app.domain.FoodPortions
import com.fitviet.app.domain.ManualEntryResult
import com.fitviet.app.domain.ManualEntryValidator
import com.fitviet.app.domain.MealEntryType
import com.fitviet.app.domain.MealSlot
import com.fitviet.app.domain.NutritionTotals
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.formatVi

/**
 * Edit a logged entry: FOOD entries get the portion picker, RECIPE entries (and foods since deleted)
 * a servings stepper, MANUAL entries their typed values. Any entry can move to another slot or be
 * deleted (soft, with undo on the day view).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryEditSheet(
    state: EditEntryState,
    onSave: (MealEntity) -> Unit,
    onDelete: (MealEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    val meal = state.meal
    val food = state.food
    var slot by remember(meal.id) { mutableStateOf(MealSlot.fromStored(meal.slot)) }
    val sheetState = rememberFullSheetState()
    val haptics = rememberHrHaptics()

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = HrColors.Surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = Dimens.ScreenPaddingHorizontal),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // W2-J — delete sits in the header so it stays reachable now that the portion editor
            // (with the bowl-size picker) runs past one screen.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = meal.nameVi,
                    style = HrType.titleL,
                    color = HrColors.TextHi,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                FoodLogIconButton(
                    icon = FitVietIcons.Trash,
                    contentDescription = stringResource(R.string.food_log_delete_entry),
                    onClick = { onDelete(meal) },
                    tint = HrColors.Danger,
                )
            }
            Text(text = stringResource(R.string.food_log_edit_move), style = HrType.labelXS, color = HrColors.TextLow)
            SlotChips(selected = slot, onSelect = { slot = it })

            when {
                meal.entryType == MealEntryType.FOOD.name && food != null -> {
                    var portion by remember(meal.id) { mutableStateOf(FoodPortions.portionOf(meal)) }
                    var amountText by remember(meal.id) {
                        mutableStateOf(amountLabel((portion as? FoodPortion.Servings)?.servings ?: (portion as FoodPortion.Grams).grams))
                    }
                    val totals = FoodPortions.totals(food, portion)
                    NutritionPreview(totals)
                    PortionEditor(food = food, portion = portion, amountText = amountText) { p, t ->
                        portion = p
                        amountText = t
                    }
                    FoodLogPrimaryButton(
                        text = stringResource(R.string.food_log_save_button, formatVi(totals.kcal)),
                        enabled = FoodPortions.grams(food, portion) > 0.0,
                        onClick = {
                            haptics.perform(HapticEvent.Confirm)
                            onSave(FoodPortions.reportion(meal, food, portion).copy(slot = slot.stored))
                        },
                    )
                }
                meal.entryType == MealEntryType.MANUAL.name -> {
                    val defaultName = stringResource(R.string.food_log_manual_default_name)
                    var input by remember(meal.id) { mutableStateOf(ManualEntryValidator.inputOf(meal, defaultName)) }
                    var showErrors by remember(meal.id) { mutableStateOf(false) }
                    val result = ManualEntryValidator.validate(input)
                    val errors = (result as? ManualEntryResult.Invalid)?.errors.orEmpty()
                    ManualFields(input = input, onChange = { input = it }, errors = if (showErrors) errors else emptySet())
                    if (showErrors) FormErrors(errors)
                    val totals = (result as? ManualEntryResult.Valid)?.totals
                    FoodLogPrimaryButton(
                        text = stringResource(R.string.food_log_save_button, formatVi(totals?.kcal ?: meal.kcal)),
                        enabled = true,
                        onClick = {
                            when (result) {
                                is ManualEntryResult.Valid -> {
                                    haptics.perform(HapticEvent.Confirm)
                                    onSave(
                                    meal.copy(
                                        nameVi = result.name ?: defaultName,
                                        kcal = result.totals.kcal,
                                        proteinG = result.totals.proteinG,
                                        carbG = result.totals.carbG,
                                        fatG = result.totals.fatG,
                                        slot = slot.stored,
                                    ),
                                )
                                }
                                is ManualEntryResult.Invalid -> {
                                    haptics.perform(HapticEvent.Reject)
                                    showErrors = true
                                }
                            }
                        },
                    )
                }
                else -> {
                    // RECIPE, or a FOOD entry whose food no longer resolves: scale the snapshot.
                    if (meal.entryType == MealEntryType.FOOD.name) {
                        Text(text = stringResource(R.string.food_log_food_missing), style = HrType.bodyXS, color = HrColors.TextLow)
                    }
                    var servings by remember(meal.id) { mutableStateOf(meal.servings?.takeIf { it > 0.0 } ?: 1.0) }
                    val scaled = FoodPortions.rescale(meal, servings)
                    NutritionPreview(NutritionTotals(scaled.kcal, scaled.proteinG, scaled.carbG, scaled.fatG))
                    ServingsEditor(servings = servings, onChange = { servings = it })
                    FoodLogPrimaryButton(
                        text = stringResource(R.string.food_log_save_button, formatVi(scaled.kcal)),
                        enabled = servings > 0.0,
                        onClick = {
                            haptics.perform(HapticEvent.Confirm)
                            onSave(scaled.copy(slot = slot.stored))
                        },
                    )
                }
            }
            Spacer(Modifier.size(20.dp))
        }
    }
}
