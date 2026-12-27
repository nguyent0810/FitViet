package com.fitviet.app.ui.nutrition

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.FoodEntity
import com.fitviet.app.domain.FoodFormError
import com.fitviet.app.domain.FoodPortion
import com.fitviet.app.domain.FoodPortions
import com.fitviet.app.domain.FoodSource
import com.fitviet.app.domain.FoodValueBasis
import com.fitviet.app.domain.ManualEntryInput
import com.fitviet.app.domain.ManualEntryResult
import com.fitviet.app.domain.ManualEntryValidator
import com.fitviet.app.domain.MealSlot
import com.fitviet.app.domain.NutritionTotals
import com.fitviet.app.domain.UserFoodInput
import com.fitviet.app.domain.UserFoodResult
import com.fitviet.app.domain.UserFoodValidator
import com.fitviet.app.domain.UserFoodValues
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.HrLoading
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
import kotlin.math.roundToInt

private sealed interface QuickAddMode {
    data object Browse : QuickAddMode
    data class Portion(val food: FoodEntity) : QuickAddMode
    data object Manual : QuickAddMode
    data class FoodForm(val existing: FoodEntity?, val prefillName: String) : QuickAddMode
}

/**
 * P1-5 "Thêm nhanh": search (accent-insensitive, ranked), Gần đây / Yêu thích / Món của tôi, a portion
 * picker with live kcal, manual entry, "Món của tôi" create/edit/delete, and "lặp lại bữa hôm qua".
 * A recent food is logged in three taps (open → food → Thêm) or two with the row's "+".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddSheet(
    state: QuickAddUiState,
    initialSlot: MealSlot,
    previousDay: Map<MealSlot, PreviousSlotSummary>,
    onQueryChange: (String) -> Unit,
    onTabChange: (QuickAddTab) -> Unit,
    onLogFood: (FoodEntity, FoodPortion, MealSlot) -> Unit,
    onLogManual: (String, NutritionTotals, MealSlot) -> Unit,
    onRepeat: (MealSlot) -> Unit,
    onToggleFavorite: (FoodEntity) -> Unit,
    onSaveFood: (existing: FoodEntity?, values: UserFoodValues, onSaved: (FoodEntity) -> Unit) -> Unit,
    onDeleteFood: (FoodEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    var slot by remember { mutableStateOf(initialSlot) }
    var mode by remember { mutableStateOf<QuickAddMode>(QuickAddMode.Browse) }
    val sheetState = rememberFullSheetState()
    val haptics = rememberHrHaptics()
    val reducedMotion = rememberReducedMotion()
    // Callers pass the food as it was before the tap, so its flag says which way the star turns.
    val toggleFavorite: (FoodEntity) -> Unit = { food ->
        haptics.perform(if (food.isFavorite) HapticEvent.ToggleOff else HapticEvent.ToggleOn)
        onToggleFavorite(food)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = HrColors.Surface) {
        BackHandler(enabled = mode != QuickAddMode.Browse) { mode = QuickAddMode.Browse }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .imePadding()
                .padding(horizontal = Dimens.ScreenPaddingHorizontal),
        ) {
            AnimatedContent(
                targetState = mode,
                // Material fade-through: the old step leaves fast, the new one waits for it.
                transitionSpec = {
                    fadeIn(Motion.tweenOrSnap(Motion.Duration.FadeThroughIn, Motion.Easing.EmphasizedDecelerate, Motion.Duration.FadeThroughOut, reducedMotion)) togetherWith
                        fadeOut(Motion.tweenOrSnap(Motion.Duration.FadeThroughOut, Motion.Easing.EmphasizedAccelerate, reduced = reducedMotion))
                },
                contentKey = { it::class },
                label = "quickAddMode",
            ) { current ->
                when (current) {
                    QuickAddMode.Browse -> BrowseContent(
                        state = state,
                        slot = slot,
                        onSlot = { slot = it },
                        previous = previousDay[slot],
                        onQueryChange = onQueryChange,
                        onTabChange = onTabChange,
                        onOpenFood = { mode = QuickAddMode.Portion(it) },
                        onQuickLog = { food ->
                            haptics.perform(HapticEvent.Confirm)
                            onLogFood(food, FoodPortions.defaultPortion(food), slot)
                        },
                        onToggleFavorite = toggleFavorite,
                        onManual = { mode = QuickAddMode.Manual },
                        onCreateFood = { name -> mode = QuickAddMode.FoodForm(null, name) },
                        onRepeat = {
                            haptics.perform(HapticEvent.Confirm)
                            onRepeat(slot)
                        },
                    )
                    is QuickAddMode.Portion -> PortionContent(
                        food = current.food,
                        slot = slot,
                        onSlot = { slot = it },
                        onBack = { mode = QuickAddMode.Browse },
                        onToggleFavorite = toggleFavorite,
                        onEdit = { mode = QuickAddMode.FoodForm(current.food, "") },
                        onDelete = {
                            onDeleteFood(current.food)
                            mode = QuickAddMode.Browse
                        },
                        onAdd = { portion ->
                            haptics.perform(HapticEvent.Confirm)
                            onLogFood(current.food, portion, slot)
                        },
                    )
                    QuickAddMode.Manual -> ManualContent(
                        slot = slot,
                        onSlot = { slot = it },
                        onBack = { mode = QuickAddMode.Browse },
                        onAdd = { name, totals ->
                            haptics.perform(HapticEvent.Confirm)
                            onLogManual(name, totals, slot)
                        },
                    )
                    is QuickAddMode.FoodForm -> FoodFormContent(
                        existing = current.existing,
                        prefillName = current.prefillName,
                        onBack = { mode = current.existing?.let { QuickAddMode.Portion(it) } ?: QuickAddMode.Browse },
                        onSave = { values ->
                            onSaveFood(current.existing, values) { saved -> mode = QuickAddMode.Portion(saved) }
                        },
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Browse

@Composable
private fun BrowseContent(
    state: QuickAddUiState,
    slot: MealSlot,
    onSlot: (MealSlot) -> Unit,
    previous: PreviousSlotSummary?,
    onQueryChange: (String) -> Unit,
    onTabChange: (QuickAddTab) -> Unit,
    onOpenFood: (FoodEntity) -> Unit,
    onQuickLog: (FoodEntity) -> Unit,
    onToggleFavorite: (FoodEntity) -> Unit,
    onManual: () -> Unit,
    onCreateFood: (String) -> Unit,
    onRepeat: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val searching = state.query.isNotBlank()
    val list = when {
        searching -> state.results
        state.tab == QuickAddTab.RECENT -> state.recent
        state.tab == QuickAddTab.FAVORITES -> state.favorites
        else -> state.mine
    }
    LazyColumn(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.food_log_sheet_title),
                    style = HrType.titleL,
                    color = HrColors.TextHi,
                    modifier = Modifier.semantics { heading() },
                )
                SlotChips(selected = slot, onSelect = onSlot)
                SearchField(query = state.query, onQueryChange = onQueryChange, onDone = { focusManager.clearFocus() })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FoodLogOutlineAction(FitVietIcons.Bolt, stringResource(R.string.food_log_manual_chip), onManual, Modifier.weight(1f))
                    FoodLogOutlineAction(FitVietIcons.Plus, stringResource(R.string.food_log_create_chip), { onCreateFood(state.query.trim()) }, Modifier.weight(1f))
                }
                if (!searching && previous != null && previous.count > 0) {
                    RepeatRow(slot = slot, summary = previous, onClick = onRepeat)
                }
                if (searching) {
                    if (state.results.isNotEmpty()) {
                        Text(
                            text = pluralStringResource(R.plurals.w3b_results_header, state.results.size, state.results.size),
                            style = HrType.overline,
                            color = HrColors.TextFaint,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                } else {
                    TabsRow(selected = state.tab, onSelect = onTabChange)
                }
            }
        }
        if (!state.isLoaded) {
            item(key = "loading") { HrLoading(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)) }
        } else if (list.isEmpty()) {
            item(key = "empty-${state.tab}-$searching") {
                when {
                    searching -> HrEmptyState(
                        title = stringResource(R.string.food_log_no_results, state.query.trim()),
                        body = stringResource(R.string.food_log_no_results_body),
                        icon = FitVietIcons.Search,
                        actionLabel = stringResource(R.string.food_log_no_results_action, state.query.trim()),
                        onAction = { onCreateFood(state.query.trim()) },
                    )
                    state.tab == QuickAddTab.RECENT -> HrEmptyState(
                        title = stringResource(R.string.food_log_recent_empty_title),
                        body = stringResource(R.string.food_log_recent_empty_body),
                        icon = FitVietIcons.Search,
                    )
                    state.tab == QuickAddTab.FAVORITES -> HrEmptyState(
                        title = stringResource(R.string.food_log_fav_empty_title),
                        body = stringResource(R.string.food_log_fav_empty_body),
                        icon = FitVietIcons.Star,
                    )
                    else -> HrEmptyState(
                        title = stringResource(R.string.food_log_mine_empty_title),
                        body = stringResource(R.string.food_log_mine_empty_body),
                        icon = FitVietIcons.Pencil,
                        actionLabel = stringResource(R.string.food_log_mine_empty_action),
                        onAction = { onCreateFood("") },
                    )
                }
            }
        } else {
            items(list, key = { it.id }) { food ->
                FoodRow(
                    food = food,
                    onOpen = { focusManager.clearFocus(); onOpenFood(food) },
                    onQuickLog = { onQuickLog(food) },
                    onToggleFavorite = { onToggleFavorite(food) },
                )
            }
        }
        item(key = "bottom") { Spacer(Modifier.size(24.dp)) }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, onDone: () -> Unit) {
    val hint = stringResource(R.string.food_log_search_hint)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(HrShapes.CardSmall)
            .background(HrColors.SurfaceInput)
            .border(1.dp, if (query.isNotEmpty()) HrColors.BorderAccentDim else HrColors.Border, HrShapes.CardSmall)
            .padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(FitVietIcons.Search, contentDescription = null, tint = HrColors.TextLow, modifier = Modifier.size(20.dp))
        Box(modifier = Modifier.weight(1f).padding(horizontal = 10.dp), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) Text(text = hint, style = HrType.bodyM, color = HrColors.TextFaint, maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = HrType.bodyL.copy(color = HrColors.TextHi),
                cursorBrush = SolidColor(HrColors.Accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onDone() }),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = hint },
            )
        }
        if (query.isNotEmpty()) {
            FoodLogIconButton(FitVietIcons.Close, stringResource(R.string.food_log_search_clear_cd), { onQueryChange("") })
        }
    }
}

@Composable
private fun RepeatRow(slot: MealSlot, summary: PreviousSlotSummary, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardSmall)
            .background(HrColors.SurfaceAccent)
            .border(1.dp, HrColors.BorderAccentDim, HrShapes.CardSmall)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(FitVietIcons.Repeat, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.food_log_repeat_row, stringResource(slot.labelRes()).lowercase()),
                style = HrType.labelM,
                color = HrColors.TextHi,
            )
            Text(
                text = pluralStringResource(R.plurals.w3b_repeat_row_sub, summary.count, summary.count, formatVi(summary.kcal)),
                style = HrType.bodyXS,
                color = HrColors.TextLow,
            )
        }
    }
}

@Composable
private fun TabsRow(selected: QuickAddTab, onSelect: (QuickAddTab) -> Unit) {
    val haptics = rememberHrHaptics()
    val tabs = listOf(
        QuickAddTab.RECENT to R.string.food_log_tab_recent,
        QuickAddTab.FAVORITES to R.string.food_log_tab_favorites,
        QuickAddTab.MINE to R.string.food_log_tab_mine,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .clip(HrShapes.ButtonSmall)
            .background(HrColors.SurfaceInput)
            .padding(3.dp)
            .selectableGroup(),
    ) {
        tabs.forEach { (tab, label) ->
            val isSelected = tab == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonSmall)
                    .background(if (isSelected) HrColors.Surface else HrColors.SurfaceInput)
                    .then(if (isSelected) Modifier.border(1.dp, HrColors.Border, HrShapes.ButtonSmall) else Modifier)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = {
                        if (!isSelected) haptics.perform(HapticEvent.Segment)
                        onSelect(tab)
                    }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(label),
                    style = HrType.labelS,
                    color = if (isSelected) HrColors.TextHi else HrColors.TextLow,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun FoodRow(food: FoodEntity, onOpen: () -> Unit, onQuickLog: () -> Unit, onToggleFavorite: () -> Unit) {
    val meta = foodMeta(food)
    val rowCd = stringResource(R.string.w3b_food_row_cd, food.nameVi, meta)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardSmall)
            .background(HrColors.Bg)
            .border(1.dp, HrColors.BorderSoft, HrShapes.CardSmall)
            .clickable(role = Role.Button, onClick = onOpen)
            .semantics(mergeDescendants = false) { contentDescription = rowCd }
            .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = food.nameVi,
                    style = HrType.labelL,
                    color = HrColors.TextHi,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (food.source == FoodSource.USER.name) {
                    Text(
                        text = stringResource(R.string.food_log_badge_mine),
                        style = HrType.caption,
                        color = HrColors.Accent,
                        modifier = Modifier
                            .clip(HrShapes.ButtonSmall)
                            .background(HrColors.SurfaceAccent)
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                    )
                }
            }
            Text(text = meta, style = HrType.bodyXS, color = HrColors.TextLow, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        FoodLogIconButton(
            icon = if (food.isFavorite) FitVietIcons.StarFilled else FitVietIcons.Star,
            contentDescription = stringResource(if (food.isFavorite) R.string.food_log_fav_remove_cd else R.string.food_log_fav_add_cd),
            onClick = onToggleFavorite,
            tint = if (food.isFavorite) HrColors.Accent else HrColors.TextFaint,
        )
        FoodLogIconButton(
            icon = FitVietIcons.Plus,
            contentDescription = stringResource(R.string.food_log_quick_log_cd, food.nameVi),
            onClick = onQuickLog,
            filled = true,
        )
    }
}

// ---------------------------------------------------------------- Portion

@Composable
internal fun PortionContent(
    food: FoodEntity,
    slot: MealSlot,
    onSlot: (MealSlot) -> Unit,
    onBack: () -> Unit,
    onToggleFavorite: (FoodEntity) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAdd: (FoodPortion) -> Unit,
    /** r2-browse-groups — false where editing "Món của tôi" is out of place (the food library). */
    manageable: Boolean = true,
) {
    var portion by remember(food.id) { mutableStateOf(FoodPortions.defaultPortion(food)) }
    var amountText by remember(food.id) {
        mutableStateOf(amountLabel((portion as? FoodPortion.Servings)?.servings ?: (portion as FoodPortion.Grams).grams))
    }
    var favorite by remember(food.id) { mutableStateOf(food.isFavorite) }
    var confirmDelete by remember { mutableStateOf(false) }
    val totals = FoodPortions.totals(food, portion)
    val valid = FoodPortions.grams(food, portion) > 0.0
    val isUserFood = manageable && food.source == FoodSource.USER.name

    // W2-J — the add button is pinned under the scrolling content: with the size picker the
    // portion editor no longer fits one screen, and the primary action must never scroll away.
    Column(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HrBackChip(onClick = onBack)
            Text(
                text = food.nameVi,
                style = HrType.titleL,
                color = HrColors.TextHi,
                modifier = Modifier.weight(1f).semantics { heading() },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            FoodLogIconButton(
                icon = if (favorite) FitVietIcons.StarFilled else FitVietIcons.Star,
                contentDescription = stringResource(if (favorite) R.string.food_log_fav_remove_cd else R.string.food_log_fav_add_cd),
                onClick = {
                    favorite = !favorite
                    onToggleFavorite(food.copy(isFavorite = !favorite))
                },
                tint = if (favorite) HrColors.Accent else HrColors.TextLow,
            )
        }
        Text(text = foodPer100Label(food), style = HrType.bodyXS, color = HrColors.TextLow)
        NutritionPreview(totals = totals)
        PortionEditor(food = food, portion = portion, amountText = amountText) { p, text ->
            portion = p
            amountText = text
        }
        Text(text = stringResource(R.string.food_log_sheet_add_to), style = HrType.labelXS, color = HrColors.TextLow)
        SlotChips(selected = slot, onSelect = onSlot)
        if (isUserFood) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FoodLogOutlineAction(FitVietIcons.Pencil, stringResource(R.string.food_log_edit_food), onEdit, Modifier.weight(1f))
                FoodLogOutlineAction(FitVietIcons.Trash, stringResource(R.string.food_log_delete_food), { confirmDelete = true }, Modifier.weight(1f), tint = HrColors.Danger)
            }
        }
        Spacer(Modifier.size(4.dp))
    }
    FoodLogPrimaryButton(
        text = stringResource(R.string.food_log_add_button, stringResource(slot.labelRes()).lowercase(), formatVi(totals.kcal)),
        enabled = valid,
        onClick = { onAdd(portion) },
        modifier = Modifier.padding(top = 10.dp, bottom = 16.dp),
    )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = HrColors.Surface,
            title = { Text(stringResource(R.string.food_log_delete_food_title, food.nameVi), style = HrType.titleM, color = HrColors.TextHi) },
            text = { Text(stringResource(R.string.food_log_delete_food_body), style = HrType.bodyM, color = HrColors.TextMid) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) {
                    Text(stringResource(R.string.food_log_delete_confirm), style = HrType.labelM, color = HrColors.Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.food_log_cancel), style = HrType.labelM, color = HrColors.TextMid)
                }
            },
        )
    }
}

@Composable
private fun foodPer100Label(food: FoodEntity): String =
    stringResource(R.string.food_log_per_100g, formatVi(food.kcalPer100g), food.proteinG.roundToInt(), food.carbG.roundToInt(), food.fatG.roundToInt())

// ---------------------------------------------------------------- Manual

@Composable
private fun ManualContent(slot: MealSlot, onSlot: (MealSlot) -> Unit, onBack: () -> Unit, onAdd: (String, NutritionTotals) -> Unit) {
    val haptics = rememberHrHaptics()
    var input by remember { mutableStateOf(ManualEntryInput()) }
    var showErrors by remember { mutableStateOf(false) }
    val defaultName = stringResource(R.string.food_log_manual_default_name)
    val result = ManualEntryValidator.validate(input)
    val errors = (result as? ManualEntryResult.Invalid)?.errors.orEmpty()

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SubHeader(title = stringResource(R.string.food_log_manual_title), onBack = onBack)
        Text(text = stringResource(R.string.food_log_manual_sub), style = HrType.bodyS, color = HrColors.TextLow)
        ManualFields(input = input, onChange = { input = it }, errors = if (showErrors) errors else emptySet())
        if (showErrors) FormErrors(errors)
        Text(text = stringResource(R.string.food_log_sheet_add_to), style = HrType.labelXS, color = HrColors.TextLow)
        SlotChips(selected = slot, onSelect = onSlot)
        val kcal = (result as? ManualEntryResult.Valid)?.totals?.kcal
        FoodLogPrimaryButton(
            text = if (kcal != null) {
                stringResource(R.string.food_log_add_button, stringResource(slot.labelRes()).lowercase(), formatVi(kcal))
            } else {
                stringResource(R.string.food_log_manual_add, stringResource(slot.labelRes()).lowercase())
            },
            enabled = true,
            onClick = {
                when (result) {
                    is ManualEntryResult.Valid -> onAdd(result.name ?: defaultName, result.totals)
                    is ManualEntryResult.Invalid -> {
                        haptics.perform(HapticEvent.Reject)
                        showErrors = true
                    }
                }
            },
        )
        Spacer(Modifier.size(16.dp))
    }
}

/** Name + kcal + macro fields, shared by the quick-add manual form and the entry editor. */
@Composable
internal fun ManualFields(input: ManualEntryInput, onChange: (ManualEntryInput) -> Unit, errors: Set<FoodFormError>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FoodLogField(
            label = stringResource(R.string.food_log_field_name_optional),
            value = input.name,
            onValueChange = { onChange(input.copy(name = it)) },
            placeholder = stringResource(R.string.food_log_field_name_hint),
            isError = FoodFormError.NAME_TOO_LONG in errors,
            maxLength = ManualEntryValidator.MAX_NAME + 1,
        )
        val auto = autoKcal(input)
        FoodLogField(
            label = stringResource(R.string.food_log_field_kcal),
            value = input.kcal,
            onValueChange = { onChange(input.copy(kcal = it)) },
            placeholder = auto?.let { stringResource(R.string.food_log_manual_kcal_auto, formatVi(it)) },
            keyboardType = KeyboardType.Decimal,
            isError = FoodFormError.KCAL_REQUIRED in errors || FoodFormError.KCAL_OUT_OF_RANGE in errors,
            maxLength = 6,
        )
        MacroFieldsRow(
            protein = input.protein,
            carb = input.carb,
            fat = input.fat,
            isError = FoodFormError.MACRO_INVALID in errors,
            onProtein = { onChange(input.copy(protein = it)) },
            onCarb = { onChange(input.copy(carb = it)) },
            onFat = { onChange(input.copy(fat = it)) },
        )
        Text(text = stringResource(R.string.food_log_manual_hint), style = HrType.caption, color = HrColors.TextFaint)
    }
}

private fun autoKcal(input: ManualEntryInput): Int? {
    if (input.kcal.isNotBlank()) return null
    val r = ManualEntryValidator.validate(input)
    return (r as? ManualEntryResult.Valid)?.totals?.kcal
}

@Composable
private fun MacroFieldsRow(
    protein: String,
    carb: String,
    fat: String,
    isError: Boolean,
    onProtein: (String) -> Unit,
    onCarb: (String) -> Unit,
    onFat: (String) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FoodLogField(stringResource(R.string.food_log_field_protein), protein, onProtein, Modifier.weight(1f), keyboardType = KeyboardType.Decimal, isError = isError, maxLength = 6)
        FoodLogField(stringResource(R.string.food_log_field_carb), carb, onCarb, Modifier.weight(1f), keyboardType = KeyboardType.Decimal, isError = isError, maxLength = 6)
        FoodLogField(stringResource(R.string.food_log_field_fat), fat, onFat, Modifier.weight(1f), keyboardType = KeyboardType.Decimal, isError = isError, maxLength = 6, imeAction = ImeAction.Done)
    }
}

@Composable
private fun SubHeader(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HrBackChip(onClick = onBack)
        Text(text = title, style = HrType.titleL, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })
    }
}

// ---------------------------------------------------------------- Món của tôi

@Composable
private fun FoodFormContent(existing: FoodEntity?, prefillName: String, onBack: () -> Unit, onSave: (UserFoodValues) -> Unit) {
    val haptics = rememberHrHaptics()
    var input by remember(existing?.id) {
        mutableStateOf(existing?.let(UserFoodValidator::inputOf) ?: UserFoodInput(name = prefillName))
    }
    var showErrors by remember { mutableStateOf(false) }
    val defaultUnit = stringResource(R.string.food_log_default_unit)
    val result = UserFoodValidator.validate(input, defaultUnit)
    val errors = (result as? UserFoodResult.Invalid)?.errors.orEmpty()
    val shown = if (showErrors) errors else emptySet()

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SubHeader(
            title = stringResource(if (existing == null) R.string.food_log_food_form_new else R.string.food_log_food_form_edit),
            onBack = onBack,
        )
        FoodLogField(
            label = stringResource(R.string.food_log_field_name),
            value = input.name,
            onValueChange = { input = input.copy(name = it) },
            placeholder = stringResource(R.string.food_log_field_food_name_hint),
            isError = FoodFormError.NAME_REQUIRED in shown || FoodFormError.NAME_TOO_LONG in shown,
            maxLength = ManualEntryValidator.MAX_NAME + 1,
        )
        Text(text = stringResource(R.string.food_log_basis_label), style = HrType.labelXS, color = HrColors.TextLow)
        Row(modifier = Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HrSelectableChip(
                label = stringResource(R.string.food_log_basis_serving),
                selected = input.basis == FoodValueBasis.PER_SERVING,
                onClick = { input = input.copy(basis = FoodValueBasis.PER_SERVING) },
            )
            HrSelectableChip(
                label = stringResource(R.string.food_log_basis_100g),
                selected = input.basis == FoodValueBasis.PER_100G,
                onClick = { input = input.copy(basis = FoodValueBasis.PER_100G) },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FoodLogField(
                label = stringResource(R.string.food_log_field_serving_unit),
                value = input.servingUnit,
                onValueChange = { input = input.copy(servingUnit = it) },
                placeholder = stringResource(R.string.food_log_field_serving_unit_hint),
                modifier = Modifier.weight(1f),
                maxLength = 20,
            )
            FoodLogField(
                label = stringResource(
                    if (input.basis == FoodValueBasis.PER_SERVING) R.string.food_log_field_serving_grams else R.string.food_log_field_serving_grams_optional,
                ),
                value = input.servingGrams,
                onValueChange = { input = input.copy(servingGrams = it) },
                placeholder = "350",
                keyboardType = KeyboardType.Decimal,
                isError = FoodFormError.SERVING_GRAMS_REQUIRED in shown,
                modifier = Modifier.weight(1f),
                maxLength = 6,
            )
        }
        FoodLogField(
            label = stringResource(
                if (input.basis == FoodValueBasis.PER_SERVING) R.string.food_log_field_kcal_serving else R.string.food_log_field_kcal_100g,
            ),
            value = input.kcal,
            onValueChange = { input = input.copy(kcal = it) },
            keyboardType = KeyboardType.Decimal,
            isError = FoodFormError.KCAL_REQUIRED in shown || FoodFormError.KCAL_OUT_OF_RANGE in shown,
            maxLength = 6,
        )
        MacroFieldsRow(
            protein = input.protein,
            carb = input.carb,
            fat = input.fat,
            isError = FoodFormError.MACRO_INVALID in shown,
            onProtein = { input = input.copy(protein = it) },
            onCarb = { input = input.copy(carb = it) },
            onFat = { input = input.copy(fat = it) },
        )
        if (result is UserFoodResult.Valid && input.basis == FoodValueBasis.PER_SERVING) {
            Text(
                text = stringResource(R.string.food_log_food_form_per100_preview, formatVi(result.values.kcalPer100g)),
                style = HrType.bodyXS,
                color = HrColors.TextLow,
            )
        }
        FormErrors(shown)
        FoodLogPrimaryButton(
            text = stringResource(if (existing == null) R.string.food_log_food_form_save else R.string.food_log_food_form_save_edit),
            enabled = true,
            onClick = {
                when (result) {
                    is UserFoodResult.Valid -> {
                        haptics.perform(HapticEvent.Confirm)
                        onSave(result.values)
                    }
                    is UserFoodResult.Invalid -> {
                        haptics.perform(HapticEvent.Reject)
                        showErrors = true
                    }
                }
            },
        )
        Spacer(Modifier.size(16.dp))
    }
}
