package com.fitviet.app.ui.nutrition.recipedetail

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.data.repository.RecipeIngredientDetail
import com.fitviet.app.domain.MealSlot
import com.fitviet.app.domain.NutritionActionResult
import com.fitviet.app.domain.NutritionTotals
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.HrErrorState
import com.fitviet.app.ui.common.HrMessageKind
import com.fitviet.app.ui.common.LoadingSkeleton
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.nutrition.labelRes
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.PillShape
import com.fitviet.app.util.formatVi
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * Redesign Gate 5c — Recipe Detail rebuilt per the mock's own literal markup (§11 in the handoff
 * README; `FitViet Redesign Hit & Run.dc.html` lines ~823-849). Actual composed order: breadcrumb
 * + title → 4-stat grid (kcal/protein/carb/fat) → servings card → variant pills (if the recipe has
 * more than one) → ingredient rows → instruction steps → "fits your goal" line → two slot-aware
 * CTAs pinned to the bottom.
 *
 * Two deliberate deviations from the literal mock, both from the Phase 5 plan-check's Judgment
 * Call D ("keep instructions, variants, and scaled ingredient rows... re-skinned, above the mock's
 * own 'fits your goal' block" — dropping them would have been a real capability regression, not
 * just a copy simplification, per the Gate 3c `GenerateSheet` precedent this call cites):
 * - The mock collapses all ingredients into one static prose line ("Thành phần chính"). This screen
 *   keeps the pre-existing per-ingredient row list instead — scrollable, and each row's grams
 *   scale live with the servings stepper, which a static sentence can't do.
 * - The mock has no instructions section, no variant pills, and no favorite toggle at all (a
 *   simpler screen than what shipped in Part C). Both are kept, re-skinned: variant pills sit
 *   directly under the servings card (above the ingredient block), and instructions are inserted
 *   between the ingredient block and the mock's own "fits your goal" line. The favorite toggle IS
 *   dropped here — see [RecipeDetailViewModel]'s own doc for why (confirmed write-only, not a
 *   capability regression the way losing instructions/variants would have been).
 *
 * The mock's own descriptive subtitle under the title ("1 tô lớn · 650g") has no backing field on
 * [RecipeDetail] — inventing recipe-specific serving text isn't this gate's call to make, so that
 * slot instead shows the real prep/cook time data the pre-Gate-5c screen already had, rather than
 * being left empty or fabricated. Also mock-compliant, not a deviation: the pre-Gate-5c screen's
 * own decorative gradient cover image (no real food photography, no backing asset) is dropped
 * entirely, matching the mock (which has none) and this library's own `RecipeRow`
 * (`NutritionLibraryScreen.kt`), which is likewise a flat surface color with no gradient/photo.
 *
 * W3-B: both CTAs now confirm the add with a haptic and the app-wide success message ("Đã thêm …
 * vào bữa trưa · … kcal", the handoff's "thêm món" toast) before navigating back.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun RecipeDetailScreen(
    viewModel: RecipeDetailViewModel,
    recipeId: Long,
    onBack: () -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val detail = uiState.detail
    val coroutineScope = rememberCoroutineScope()
    val messenger = LocalHrMessenger.current
    val haptics = rememberHrHaptics()
    val slotLabels = MealSlot.entries.associateWith { stringResource(it.labelRes()).lowercase() }

    fun add(slot: MealSlot) {
        val name = detail?.nameVi ?: return
        val kcal = uiState.totals.kcal
        coroutineScope.launch {
            when (viewModel.addToMeal(slot.stored)) {
                NutritionActionResult.DONE -> {
                    haptics.perform(HapticEvent.Confirm)
                    messenger.show(R.string.w3b_recipe_added, name, slotLabels.getValue(slot), formatVi(kcal), kind = HrMessageKind.Success)
                    onBack()
                }
                NutritionActionResult.BUSY -> Unit
                NutritionActionResult.FAILED -> messenger.showError(R.string.food_log_failed) { add(slot) }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(HrColors.Bg)) {
        Row(
            modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HrBackChip(onClick = onBack)
            Text(text = stringResource(R.string.nutrition_recipe_breadcrumb), style = HrType.labelL, color = HrColors.TextMid)
        }

        // Hoisted out of the `if (detail != null)` guard below AND out of the LazyColumn (Gate 5c
        // review fix — HIGH): the shared-element target must exist on frame 1 of the enter
        // transition to match the library row's source key, and stay composed while the rest of the
        // screen scrolls, or the pop transition back to the library has no target.
        Column(
            modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            with(sharedTransitionScope) {
                Text(
                    text = detail?.nameVi.orEmpty(),
                    style = HrType.headlineL,
                    color = HrColors.TextHi,
                    modifier = Modifier
                        .semantics { heading() }
                        .sharedElement(
                            rememberSharedContentState(key = "recipe-title-$recipeId"),
                            animatedVisibilityScope = animatedVisibilityScope,
                        ),
                )
            }
            if (detail != null) {
                // The mock's subtitle slot shows the real prep/cook time (no serving-text field exists).
                Text(
                    text = stringResource(R.string.nutrition_recipe_prep_cook, detail.prepTimeMinutes, detail.cookTimeMinutes),
                    style = HrType.bodyS,
                    color = HrColors.TextLow,
                )
            }
        }

        when {
            uiState.loadFailed -> HrErrorState(
                onRetry = viewModel::retry,
                modifier = Modifier.weight(1f).padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 24.dp),
            )
            uiState.isLoading -> LoadingSkeleton(modifier = Modifier.weight(1f).padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 14.dp))
            detail != null -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).padding(horizontal = HrDimens.ScreenPaddingHorizontal),
                    contentPadding = PaddingValues(top = 14.dp, bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item(key = "stats") { StatGrid(totals = uiState.totals) }
                    item(key = "servings") {
                        ServingsCard(
                            servings = uiState.servings,
                            onIncrement = {
                                haptics.perform(HapticEvent.Tick)
                                viewModel.incrementServings()
                            },
                            onDecrement = {
                                haptics.perform(HapticEvent.Tick)
                                viewModel.decrementServings()
                            },
                        )
                    }
                    if (detail.variants.size > 1) {
                        item(key = "variants") {
                            VariantPills(
                                variants = detail.variants.map { it.code },
                                selectedVariantCode = uiState.selectedVariantCode,
                                onSelectVariant = { code ->
                                    if (code != uiState.selectedVariantCode) haptics.perform(HapticEvent.Segment)
                                    viewModel.selectVariant(code)
                                },
                            )
                        }
                    }
                    item(key = "ingredients-header") { SectionHeader(text = stringResource(R.string.nutrition_ingredients_title)) }
                    items(detail.ingredients, key = { "ingredient-${it.foodId}" }) { ingredient ->
                        IngredientRow(ingredient = ingredient, servings = uiState.servings, baseServings = detail.baseServings)
                    }
                    item(key = "instructions-header") { SectionHeader(text = stringResource(R.string.nutrition_instructions_title)) }
                    itemsIndexed(detail.instructions, key = { index, _ -> "instruction-$index" }) { index, step ->
                        InstructionRow(stepNumber = index + 1, text = step)
                    }
                    item(key = "fits-goal") {
                        // W3-B — only claim "fits" when it does; otherwise say how far over, calmly.
                        val remaining = uiState.kcalRemainingToday
                        val over = uiState.totals.kcal - remaining
                        Text(
                            text = if (over <= 0) {
                                stringResource(R.string.nutrition_recipe_fits_goal, formatVi(remaining))
                            } else {
                                stringResource(R.string.w3b_recipe_over_goal, formatVi(over))
                            },
                            style = HrType.caption,
                            color = HrColors.TextLow,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        )
                    }
                }

                AddToMealRow(
                    pending = uiState.isAdding,
                    onAddSnack = { add(MealSlot.SNACK) },
                    onAddLunch = { add(MealSlot.LUNCH) },
                )
            }
        }
    }
}

@Composable
private fun StatGrid(totals: NutritionTotals) {
    val kcal: @Composable (Modifier) -> Unit = { StatTile(value = formatVi(totals.kcal), label = stringResource(R.string.nutrition_recipe_stat_kcal), accent = true, modifier = it) }
    val protein: @Composable (Modifier) -> Unit = { StatTile(value = stringResource(R.string.nutrition_recipe_grams, totals.proteinG), label = stringResource(R.string.nutrition_macro_protein), modifier = it) }
    val carb: @Composable (Modifier) -> Unit = { StatTile(value = stringResource(R.string.nutrition_recipe_grams, totals.carbG), label = stringResource(R.string.nutrition_macro_carb), modifier = it) }
    val fat: @Composable (Modifier) -> Unit = { StatTile(value = stringResource(R.string.nutrition_recipe_grams, totals.fatG), label = stringResource(R.string.nutrition_recipe_stat_fat), modifier = it) }
    // Four across fit up to ~1.3x font; beyond that "Tinh bột" needs a 2 × 2 grid.
    if (LocalDensity.current.fontScale > 1.3f) {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { kcal(Modifier.weight(1f)); protein(Modifier.weight(1f)) }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { carb(Modifier.weight(1f)); fat(Modifier.weight(1f)) }
        }
    } else {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            kcal(Modifier.weight(1f)); protein(Modifier.weight(1f)); carb(Modifier.weight(1f)); fat(Modifier.weight(1f))
        }
    }
}

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier = Modifier, accent: Boolean = false) {
    val cd = stringResource(R.string.w3b_stat_cd, label, value)
    Column(
        modifier = modifier
            .clip(HrShapes.ButtonSmall)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.ButtonSmall)
            .clearAndSetSemantics { contentDescription = cd }
            .padding(vertical = 11.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = value, style = HrType.numericS, color = if (accent) HrColors.Accent else HrColors.TextHi, maxLines = 1)
        Text(text = label, style = HrType.caption, color = HrColors.TextLow, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 1.dp))
    }
}

@Composable
private fun ServingsCard(servings: Int, onIncrement: () -> Unit, onDecrement: () -> Unit) {
    val label = stringResource(R.string.nutrition_servings_label)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .padding(start = 15.dp, end = 8.dp, top = 8.dp, bottom = 15.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text = label, style = HrType.labelM, color = HrColors.TextHi, modifier = Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ServingsStepperButton(icon = FitVietIcons.Minus, contentDescription = stringResource(R.string.w3b_stepper_decrease_cd, label.lowercase()), onClick = onDecrement)
                Text(text = formatVi(servings), style = HrType.numericS, color = HrColors.TextHi, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 4.dp))
                ServingsStepperButton(icon = FitVietIcons.Plus, contentDescription = stringResource(R.string.w3b_stepper_increase_cd, label.lowercase()), onClick = onIncrement)
            }
        }
        // The stepper is integer-only (no half-portion drag), so the hint says what really happens.
        Text(text = stringResource(R.string.nutrition_recipe_servings_hint), style = HrType.bodyXS, color = HrColors.TextLow, modifier = Modifier.padding(end = 7.dp))
    }
}

@Composable
private fun ServingsStepperButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(Dimens.MinTouchTarget)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(modifier = Modifier.size(34.dp).clip(CircleShape).background(HrColors.BtnCircle), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(18.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VariantPills(variants: List<String>, selectedVariantCode: String, onSelectVariant: (String) -> Unit) {
    FlowRow(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        variants.forEach { code ->
            val isSelected = code == selectedVariantCode
            Box(
                modifier = Modifier
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(PillShape)
                    .background(if (isSelected) HrColors.AccentFill else HrColors.Surface)
                    .border(1.dp, if (isSelected) HrColors.AccentFill else HrColors.Border, PillShape)
                    .selectable(selected = isSelected, role = Role.RadioButton) { onSelectVariant(code) }
                    .padding(horizontal = 16.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = variantLabel(code), style = HrType.labelS, color = if (isSelected) HrColors.OnAccent else HrColors.TextMid)
            }
        }
    }
}

@Composable
private fun variantLabel(code: String): String = stringResource(
    when (code) {
        "CUT" -> R.string.nutrition_recipe_variant_cut
        "HIGH_PROTEIN" -> R.string.nutrition_recipe_variant_high_protein
        "BULK" -> R.string.nutrition_recipe_variant_bulk
        else -> R.string.nutrition_recipe_variant_standard
    },
)

@Composable
private fun SectionHeader(text: String) {
    Text(text = text, style = HrType.titleS, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })
}

@Composable
private fun IngredientRow(ingredient: RecipeIngredientDetail, servings: Int, baseServings: Int) {
    val scaledGrams = (ingredient.gramsAtBaseServings * servings / baseServings.coerceAtLeast(1)).roundToInt()
    val displayQuantity = ingredient.displayQuantity
    val quantity = if (servings == baseServings && displayQuantity != null) displayQuantity else stringResource(R.string.nutrition_recipe_grams, scaledGrams)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardSmall)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardSmall)
            .semantics(mergeDescendants = true) { }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(HrColors.SurfaceAccent)
                .border(1.dp, HrColors.Border, CircleShape)
                .clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) {
            Text(text = ingredient.foodNameVi.take(1), style = HrType.labelS, color = HrColors.Accent)
        }
        Text(
            text = ingredient.foodNameVi,
            style = HrType.labelM,
            color = HrColors.TextHi,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(text = quantity, style = HrType.labelS, color = HrColors.TextLow)
    }
}

@Composable
private fun InstructionRow(stepNumber: Int, text: String) {
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) { },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(HrColors.Surface)
                .border(1.dp, HrColors.Border, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = formatVi(stepNumber), style = HrType.labelXS, color = HrColors.Accent)
        }
        Text(text = text, style = HrType.bodyS, color = HrColors.TextMid, modifier = Modifier.padding(top = 3.dp))
    }
}

/** The mock's own literal footer — "Bữa phụ" outline (flex 1) / "+ Thêm vào bữa trưa" filled (flex
 * 1.6, the primary action). Pinned below the scrollable content. W3-B: stacks at large font scales. */
@Composable
private fun AddToMealRow(pending: Boolean, onAddSnack: () -> Unit, onAddLunch: () -> Unit) {
    val stacked = LocalDensity.current.fontScale > 1.5f
    val snack: @Composable (Modifier) -> Unit = { mod ->
        Box(
            modifier = mod
                .heightIn(min = Dimens.MinTouchTarget)
                .clip(HrShapes.CardSmall)
                .border(1.5.dp, HrColors.BorderAccentDim, HrShapes.CardSmall)
                .clickable(enabled = !pending, role = Role.Button, onClick = onAddSnack)
                .padding(horizontal = 10.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = stringResource(R.string.nutrition_recipe_cta_snack), style = HrType.labelM, color = HrColors.Accent, textAlign = TextAlign.Center)
        }
    }
    val lunch: @Composable (Modifier) -> Unit = { mod ->
        Box(
            modifier = mod
                .heightIn(min = Dimens.MinTouchTarget)
                .clip(HrShapes.CardSmall)
                .background(HrColors.AccentFill)
                .clickable(enabled = !pending, role = Role.Button, onClick = onAddLunch)
                .padding(horizontal = 10.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = stringResource(R.string.nutrition_recipe_cta_lunch), style = HrType.labelM, color = HrColors.OnAccent, textAlign = TextAlign.Center)
        }
    }
    val rowModifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 14.dp)
        .alpha(if (pending) 0.6f else 1f)
    if (stacked) {
        Column(modifier = rowModifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            lunch(Modifier.fillMaxWidth())
            snack(Modifier.fillMaxWidth())
        }
    } else {
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            snack(Modifier.weight(1f))
            lunch(Modifier.weight(1.6f))
        }
    }
}
