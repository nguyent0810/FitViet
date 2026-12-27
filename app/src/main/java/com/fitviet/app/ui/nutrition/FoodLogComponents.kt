package com.fitviet.app.ui.nutrition

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.FoodEntity
import com.fitviet.app.data.local.entity.MealEntity
import com.fitviet.app.domain.FoodFormError
import com.fitviet.app.domain.FoodPortion
import com.fitviet.app.domain.FoodPortions
import com.fitviet.app.domain.MealEntryType
import com.fitviet.app.domain.MealSlot
import com.fitviet.app.domain.NutritionTotals
import com.fitviet.app.domain.PortionSize
import com.fitviet.app.domain.formatAmount
import com.fitviet.app.domain.parseAmountOrNull
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.ui.common.HrSelectableChip
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.Motion
import com.fitviet.app.util.formatVi

@StringRes
internal fun MealSlot.labelRes(): Int = when (this) {
    MealSlot.BREAKFAST -> R.string.food_log_slot_breakfast
    MealSlot.LUNCH -> R.string.food_log_slot_lunch
    MealSlot.DINNER -> R.string.food_log_slot_dinner
    MealSlot.SNACK -> R.string.food_log_slot_snack
}

@StringRes
internal fun FoodFormError.messageRes(): Int = when (this) {
    FoodFormError.NAME_REQUIRED -> R.string.food_log_err_name_required
    FoodFormError.NAME_TOO_LONG -> R.string.food_log_err_name_too_long
    FoodFormError.KCAL_REQUIRED -> R.string.food_log_err_kcal_required
    FoodFormError.KCAL_OUT_OF_RANGE -> R.string.food_log_err_kcal_range
    FoodFormError.MACRO_INVALID -> R.string.food_log_err_macro_invalid
    FoodFormError.SERVING_GRAMS_REQUIRED -> R.string.food_log_err_serving_required
}

/** Decimal for display with the Vietnamese comma: 1.5 -> "1,5". */
internal fun amountLabel(value: Double): String = formatAmount(value).replace('.', ',')

@Composable
internal fun servingUnitLabel(food: FoodEntity): String =
    FoodPortions.unitName(food.servingUnit) ?: stringResource(R.string.food_log_default_unit)

/** "1 tô (450 g) · 520 kcal" or "100 g · 130 kcal" — the default portion of a search result. */
@Composable
internal fun foodMeta(food: FoodEntity): String {
    val portion = FoodPortions.defaultPortion(food)
    val kcal = formatVi(FoodPortions.totals(food, portion).kcal)
    return if (FoodPortions.hasServing(food)) {
        val unit = servingUnitLabel(food)
        // r2-browse-groups: a serving that already counts its pieces ("2 lát", "4 cái") reads
        // "2 lát (20 g)", not "1 2 lát (20 g)".
        val res = if (unit.firstOrNull()?.isDigit() == true) R.string.foods_meta_serving_counted else R.string.food_log_food_meta_serving
        stringResource(res, unit, formatVi(food.servingSizeG ?: 0.0), kcal)
    } else {
        stringResource(R.string.food_log_food_meta_100g, kcal)
    }
}

/** How a logged entry's amount reads on the day view ("1,5 tô · 675 g", "120 g", "2 phần ăn"). */
@Composable
internal fun entryPortionLabel(meal: MealEntity, unit: String?, sized: Boolean = false): String = when (meal.entryType) {
    MealEntryType.FOOD.name -> when {
        // W2-J — a sized dish logged as "Nhỏ"/"Lớn" reads "tô nhỏ · 338 g", not "0,75 tô".
        sized && meal.grams != null && meal.servings != null && PortionSize.of(meal.servings) == PortionSize.SMALL ->
            stringResource(R.string.w2j_entry_size_small, unit ?: stringResource(R.string.food_log_default_unit), formatVi(meal.grams))
        sized && meal.grams != null && meal.servings != null && PortionSize.of(meal.servings) == PortionSize.LARGE ->
            stringResource(R.string.w2j_entry_size_large, unit ?: stringResource(R.string.food_log_default_unit), formatVi(meal.grams))
        meal.servings != null && meal.grams != null -> stringResource(
            R.string.food_log_serving_with_grams,
            amountLabel(meal.servings),
            unit ?: stringResource(R.string.food_log_default_unit),
            formatVi(meal.grams),
        )
        meal.grams != null -> stringResource(R.string.food_log_grams, formatVi(meal.grams))
        else -> stringResource(R.string.food_log_entry_manual)
    }
    MealEntryType.RECIPE.name -> stringResource(R.string.food_log_recipe_servings, amountLabel(meal.servings ?: 1.0))
    else -> stringResource(R.string.food_log_entry_manual)
}

@Composable
internal fun macrosShort(proteinG: Int, carbG: Int, fatG: Int): String =
    stringResource(R.string.food_log_macros_short, proteinG, carbG, fatG)

/**
 * W3-B — every nutrition sheet opens fully expanded (at half height their bottom actions sat under the
 * navigation bar). Replaces the deprecated `rememberModalBottomSheetState(skipPartiallyExpanded = true)`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun rememberFullSheetState(): SheetState =
    rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))

/** Primary lime CTA (full width). */
@Composable
internal fun FoodLogPrimaryButton(text: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(HrShapes.ButtonCta)
            .background(if (enabled) HrColors.AccentFill else HrColors.Border)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = HrType.button,
            color = if (enabled) HrColors.OnAccent else HrColors.TextLow,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Outlined secondary action with a leading icon ("Nhập kcal", "Tạo món của tôi"). */
@Composable
internal fun FoodLogOutlineAction(icon: ImageVector, text: String, onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = HrColors.Accent) {
    Row(
        modifier = modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonSmall)
            .border(1.dp, HrColors.Border, HrShapes.ButtonSmall)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Text(text = text, style = HrType.labelS, color = tint, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

/** A 48dp round icon button. */
@Composable
internal fun FoodLogIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = HrColors.TextMid,
    filled: Boolean = false,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .size(Dimens.MinTouchTarget)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (filled) HrColors.AccentFill else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = when {
                    !enabled -> HrColors.TextFaint.copy(alpha = 0.4f)
                    filled -> HrColors.OnAccent
                    else -> tint
                },
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SlotChips(selected: MealSlot, onSelect: (MealSlot) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        MealSlot.entries.forEach { slot ->
            HrSelectableChip(label = stringResource(slot.labelRes()), selected = slot == selected, onClick = { onSelect(slot) }, horizontalPadding = 12.dp)
        }
    }
}

/** Single-line labelled input used by every food-log form. */
@Composable
internal fun FoodLogField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    isError: Boolean = false,
    maxLength: Int = 80,
    imeAction: ImeAction = ImeAction.Next,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = label, style = HrType.labelXS, color = if (isError) HrColors.Danger else HrColors.TextLow, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.MinTouchTarget)
                .clip(HrShapes.CardSmall)
                .background(HrColors.SurfaceInput)
                .border(1.dp, if (isError) HrColors.Danger else HrColors.Border, HrShapes.CardSmall)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty() && placeholder != null) {
                Text(text = placeholder, style = HrType.bodyM, color = HrColors.TextFaint, maxLines = 1)
            }
            BasicTextField(
                value = value,
                onValueChange = { onValueChange(it.take(maxLength)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = keyboardType,
                    imeAction = imeAction,
                    capitalization = if (keyboardType == KeyboardType.Text) KeyboardCapitalization.Sentences else KeyboardCapitalization.None,
                ),
                textStyle = HrType.bodyL.copy(color = HrColors.TextHi),
                cursorBrush = SolidColor(HrColors.Accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = label },
            )
        }
    }
}

/** Inline list of form errors (Danger tint). */
@Composable
internal fun FormErrors(errors: Set<FoodFormError>) {
    if (errors.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        errors.forEach { Text(text = stringResource(it.messageRes()), style = HrType.bodyXS, color = HrColors.Danger) }
    }
}

/** Big kcal figure + three macro tiles; animates between values. */
@Composable
internal fun NutritionPreview(totals: NutritionTotals, modifier: Modifier = Modifier) {
    val reducedMotion = rememberReducedMotion()
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AnimatedContent(
                targetState = totals.kcal,
                transitionSpec = {
                    fadeIn(Motion.tweenOrSnap(Motion.Duration.Short2, reduced = reducedMotion)) togetherWith
                        fadeOut(Motion.tweenOrSnap(Motion.Duration.Short2, reduced = reducedMotion))
                },
                label = "kcal",
            ) { kcal ->
                Text(text = formatVi(kcal), style = HrType.numericM, color = HrColors.TextHi)
            }
            Text(text = stringResource(R.string.food_log_kcal_unit), style = HrType.labelM, color = HrColors.TextLow, modifier = Modifier.padding(bottom = 4.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MacroTile(stringResource(R.string.nutrition_macro_protein), totals.proteinG, HrColors.Accent, Modifier.weight(1f))
            MacroTile(stringResource(R.string.nutrition_macro_carb), totals.carbG, HrColors.MacroCarb, Modifier.weight(1f))
            MacroTile(stringResource(R.string.nutrition_macro_fat), totals.fatG, HrColors.MacroFat, Modifier.weight(1f))
        }
    }
}

@Composable
private fun MacroTile(label: String, grams: Int, dot: Color, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(HrShapes.CardSmall)
            .background(HrColors.SurfaceInput)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dot))
            Text(text = label, style = HrType.caption, color = HrColors.TextLow, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(text = stringResource(R.string.food_log_gram_value, grams), style = HrType.labelL, color = HrColors.TextHi)
    }
}

/**
 * The portion picker: serving/gram unit toggle, a stepper with a typed amount, and the ½/1/1½/2
 * quick multipliers. [amountText] is the raw field text so typing "1," doesn't fight the parser.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PortionEditor(
    food: FoodEntity,
    portion: FoodPortion,
    amountText: String,
    onChange: (portion: FoodPortion, amountText: String) -> Unit,
) {
    val haptics = rememberHrHaptics()
    val hasServing = FoodPortions.hasServing(food)
    val isServings = portion is FoodPortion.Servings
    val unit = servingUnitLabel(food)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (PortionSize.appliesTo(food)) {
            PortionSizePicker(food = food, unit = unit, portion = portion) { size ->
                onChange(PortionSize.portion(size), amountLabel(size.factor))
            }
        }
        if (hasServing) {
            Row(modifier = Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HrSelectableChip(
                    label = stringResource(R.string.food_log_unit_serving, unit, formatVi(food.servingSizeG ?: 0.0)),
                    selected = isServings,
                    onClick = {
                        if (!isServings) {
                            val servings = (FoodPortions.grams(food, portion) / (food.servingSizeG ?: 100.0)).coerceAtLeast(0.5)
                            val rounded = Math.round(servings * 2) / 2.0
                            onChange(FoodPortion.Servings(rounded), amountLabel(rounded))
                        }
                    },
                )
                HrSelectableChip(
                    label = stringResource(R.string.food_log_unit_grams),
                    selected = !isServings,
                    onClick = {
                        if (isServings) {
                            val grams = FoodPortions.grams(food, portion).let { Math.round(it).toDouble() }
                            onChange(FoodPortion.Grams(grams), amountLabel(grams))
                        }
                    },
                )
            }
        }
        val step = if (isServings) 0.5 else 10.0
        val current = when (portion) {
            is FoodPortion.Servings -> portion.servings
            is FoodPortion.Grams -> portion.grams
        }
        fun emit(value: Double) {
            val v = value.coerceIn(0.0, if (isServings) 50.0 else 5000.0)
            onChange(if (isServings) FoodPortion.Servings(v) else FoodPortion.Grams(v), amountLabel(v))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FoodLogIconButton(
                icon = FitVietIcons.Minus,
                contentDescription = stringResource(R.string.food_log_decrease_cd),
                onClick = {
                    haptics.perform(HapticEvent.Tick)
                    emit(current - step)
                },
                enabled = current - step > 0.0,
                tint = HrColors.TextHi,
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .clip(HrShapes.CardSmall)
                    .background(HrColors.SurfaceInput)
                    .border(1.dp, HrColors.Border, HrShapes.CardSmall)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                val amountCd = stringResource(R.string.food_log_amount_cd)
                BasicTextField(
                    value = amountText,
                    onValueChange = { text ->
                        val clean = text.filter { it.isDigit() || it == ',' || it == '.' }.take(6)
                        val parsed = parseAmountOrNull(clean)
                        val p = if (isServings) FoodPortion.Servings(parsed ?: 0.0) else FoodPortion.Grams(parsed ?: 0.0)
                        onChange(p, clean)
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions.Default,
                    textStyle = HrType.numericS.copy(color = HrColors.TextHi, textAlign = TextAlign.End),
                    cursorBrush = SolidColor(HrColors.Accent),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentDescription = amountCd },
                )
                Text(
                    text = if (isServings) unit else stringResource(R.string.food_log_unit_g),
                    style = HrType.labelM,
                    color = HrColors.TextLow,
                    modifier = Modifier.padding(start = 6.dp).weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            FoodLogIconButton(
                icon = FitVietIcons.Plus,
                contentDescription = stringResource(R.string.food_log_increase_cd),
                onClick = {
                    haptics.perform(HapticEvent.Tick)
                    emit(current + step)
                },
                tint = HrColors.TextHi,
            )
        }
        FlowRow(modifier = Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FoodPortions.QUICK_MULTIPLIERS.forEach { m ->
                val value = if (isServings) m else m * FoodPortions.DEFAULT_GRAMS
                HrSelectableChip(
                    label = if (isServings) multiplierLabel(m) else stringResource(R.string.food_log_grams, formatVi(value)),
                    selected = current == value,
                    onClick = { emit(value) },
                    horizontalPadding = 16.dp,
                )
            }
        }
    }
}

/** Servings-only stepper for recipe entries (and food entries whose food was deleted). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ServingsEditor(servings: Double, onChange: (Double) -> Unit) {
    val haptics = rememberHrHaptics()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(text = stringResource(R.string.food_log_servings_label), style = HrType.labelXS, color = HrColors.TextLow)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FoodLogIconButton(
                FitVietIcons.Minus,
                stringResource(R.string.food_log_decrease_cd),
                {
                    haptics.perform(HapticEvent.Tick)
                    onChange((servings - 0.5).coerceAtLeast(0.5))
                },
                enabled = servings > 0.5,
                tint = HrColors.TextHi,
            )
            Text(
                text = amountLabel(servings),
                style = HrType.numericS,
                color = HrColors.TextHi,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            FoodLogIconButton(
                FitVietIcons.Plus,
                stringResource(R.string.food_log_increase_cd),
                {
                    haptics.perform(HapticEvent.Tick)
                    onChange((servings + 0.5).coerceAtMost(20.0))
                },
                tint = HrColors.TextHi,
            )
        }
        FlowRow(modifier = Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FoodPortions.QUICK_MULTIPLIERS.forEach { m ->
                HrSelectableChip(label = multiplierLabel(m), selected = servings == m, onClick = { onChange(m) }, horizontalPadding = 16.dp)
            }
        }
    }
}

private fun multiplierLabel(m: Double): String = when (m) {
    0.5 -> "½"
    1.5 -> "1½"
    else -> formatAmount(m)
}

/**
 * W2-J — "Cỡ tô: Nhỏ / Vừa / Lớn", three big segments with the grams under each. Picking one sets the
 * portion in servings; the stepper and the grams toggle below still fine-tune it.
 */
@Composable
private fun PortionSizePicker(food: FoodEntity, unit: String, portion: FoodPortion, onPick: (PortionSize) -> Unit) {
    val haptics = rememberHrHaptics()
    val selected = (portion as? FoodPortion.Servings)?.let { PortionSize.of(it.servings) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = stringResource(R.string.w2j_size_label, unit), style = HrType.labelXS, color = HrColors.TextLow)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(HrShapes.CardSmall)
                .background(HrColors.SurfaceInput)
                .padding(3.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            PortionSize.entries.forEach { size ->
                val isSelected = size == selected
                val label = stringResource(size.labelRes())
                val grams = formatVi(FoodPortions.grams(food, PortionSize.portion(size)))
                val cd = stringResource(R.string.w2j_size_cd, label, grams)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .clip(HrShapes.ButtonSmall)
                        .background(if (isSelected) HrColors.AccentFill else HrColors.SurfaceInput)
                        .selectable(selected = isSelected, role = Role.RadioButton) {
                            haptics.perform(HapticEvent.Segment)
                            onPick(size)
                        }
                        .semantics(mergeDescendants = true) { contentDescription = cd }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(text = label, style = HrType.labelM, color = if (isSelected) HrColors.OnAccent else HrColors.TextHi, maxLines = 1)
                    Text(
                        text = stringResource(R.string.w2j_size_grams, grams),
                        style = HrType.caption,
                        color = if (isSelected) HrColors.OnAccent.copy(alpha = 0.75f) else HrColors.TextLow,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@StringRes
private fun PortionSize.labelRes(): Int = when (this) {
    PortionSize.SMALL -> R.string.w2j_size_small
    PortionSize.MEDIUM -> R.string.w2j_size_medium
    PortionSize.LARGE -> R.string.w2j_size_large
}
