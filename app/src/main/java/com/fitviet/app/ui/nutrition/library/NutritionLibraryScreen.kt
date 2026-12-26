package com.fitviet.app.ui.nutrition.library

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.FoodEntity
import com.fitviet.app.data.local.entity.MealPlanTemplateEntity
import com.fitviet.app.domain.NutritionActionResult
import com.fitviet.app.domain.NutritionGoal
import com.fitviet.app.domain.RecipeWithNutrition
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.HrMessageKind
import com.fitviet.app.ui.common.HrMessenger
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.PillShape
import com.fitviet.app.util.formatVi
import kotlinx.coroutines.launch

/**
 * Redesign Gate 5b-i — "Món & thực đơn" (design_handoff_hit_and_run_redesign, `FitViet Redesign
 * Hit & Run.dc.html` lines ~665-687): merges what used to be `DiscoverScreen`/`FoodsScreen`/
 * `TemplatesScreen` into two tabs — the third pill ("Kế hoạch tuần") is deliberately absent, not
 * disabled, until Gate 5b-ii per the Phase 5 plan-check's own "present-but-dead is worse than
 * absent for one gate" call.
 *
 * Two deliberate deviations from the literal mock, both from the same plan-check:
 * - The Món ăn tab's recipe rows are a plain list (per the mock's own markup here), NOT the old
 *   `DiscoverScreen`'s 2-column gradient-cover grid — this screen's job is the merge, not
 *   preserving every visual detail of a screen it's retiring.
 * - [FoodEntity] rows (Judgment Call A) have no tab of their own — folded into the Món ăn tab as a
 *   second, search-filtered section below the recipe suggestions/template promo, headed by its own
 *   small [R.string.nutrition_library_foods_header] label. Not in the mock's markup at all, and
 *   only rendered while actively searching (review finding, Gate 5b-i) — with no active query it
 *   duplicated the Handbook's own Foods tab (same catalog, category drill-down) directly beneath
 *   25+ ranked recipes and a promo card, with no way to jump past it.
 *
 * One review-confirmed capability regression, accepted rather than silently dropped: the retired
 * `DiscoverScreen`'s 5 tag filter chips (deliberate AND-across-chips narrowing) and `FoodsScreen`'s
 * category chips have no replacement here. Foods stay reachable by category via the Handbook's own
 * Foods tab (see [com.fitviet.app.ui.handbook.HandbookFoodCategoryScreen]'s own Gate 5e doc for the
 * closed decision not to absorb that content here); recipe tag filtering has none. Revisit if this
 * turns out to matter in practice — search-by-name plus the new goal-ranked suggestion order cover
 * the common case, but a user looking for e.g. "≤15 phút" specifically has no way to ask for that
 * anymore.
 *
 * Gate 5b-ii adds the third pill, [LibraryTab.PLAN] — state-dependent per the Phase 5 plan-check's
 * Judgment Call B: no active plan shows the create-plan wizard (merged in from the retired
 * `CreatePlanScreen`/`CreatePlanViewModel`); an active plan shows a summary + "Xem thực đơn tuần ›"
 * into [onOpenPlan] + a regenerate link, never both. [SearchField] is hidden on this tab — neither
 * mode has anything for it to filter, and a visible-but-inert search field on the Thực đơn mẫu tab
 * was exactly the kind of finding the Gate 5b-i review caught once already.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun NutritionLibraryScreen(
    viewModel: NutritionLibraryViewModel,
    onBack: () -> Unit,
    onOpenRecipe: (Long) -> Unit,
    onOpenPlan: () -> Unit,
    onPlanGenerated: () -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    val messenger = LocalHrMessenger.current
    val haptics = rememberHrHaptics()
    // Review finding (Gate 5b-i) — both tabs share one LazyColumn/scroll state (same idiom
    // HandbookScreen uses), but Recipes can run 25+ items deep against Templates' single digits;
    // without this, switching tabs while scrolled clamps into Templates already scrolled to its
    // own bottom.
    val listState = rememberLazyListState()
    LaunchedEffect(uiState.selectedTab) { listState.scrollToItem(0) }

    // W3-B — every one-shot action confirms itself (haptic + message) or says it failed with a retry.
    fun runAction(@StringRes done: Int, onDone: () -> Unit = {}, action: suspend () -> NutritionActionResult) {
        coroutineScope.launch {
            when (action()) {
                NutritionActionResult.DONE -> {
                    haptics.perform(HapticEvent.Confirm)
                    messenger.show(done, kind = HrMessageKind.Success)
                    onDone()
                }
                NutritionActionResult.BUSY -> Unit
                NutritionActionResult.FAILED -> messenger.showError(R.string.food_log_failed) { runAction(done, onDone, action) }
            }
        }
    }
    val applyTemplate: (Long) -> Unit = { id -> runAction(R.string.w3b_template_applied, onPlanGenerated) { viewModel.useTemplate(id) } }
    fun addRecipe(recipe: RecipeWithNutrition) {
        coroutineScope.launch {
            confirmAdd(viewModel.addToToday(recipe), recipe, messenger, haptics::perform) { addRecipe(recipe) }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(HrColors.Bg)) {
        Column(
            modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HrBackChip(onClick = onBack)
                Text(
                    text = stringResource(R.string.nutrition_library_title),
                    style = HrType.headlineM,
                    color = HrColors.TextHi,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
            }
            if (uiState.selectedTab != LibraryTab.PLAN) {
                SearchField(query = uiState.searchQuery, onQueryChange = viewModel::onSearchQueryChange)
            }
            TabRow(selected = uiState.selectedTab, onSelect = { tab ->
                if (tab != uiState.selectedTab) haptics.perform(HapticEvent.Segment)
                viewModel.selectTab(tab)
            })
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(horizontal = HrDimens.ScreenPaddingHorizontal),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (uiState.selectedTab) {
                LibraryTab.RECIPES -> {
                    val searching = uiState.searchQuery.isNotBlank()
                    item(key = "recipes-header", contentType = "header") {
                        // Review finding (Gate 5b-i) — the goal-suggestion framing only describes
                        // the browse-mode list; once searching, the header says so instead.
                        val header = if (!searching) {
                            stringResource(R.string.nutrition_library_suggested_header, stringResource(goalHeaderLabelRes(uiState.matchedGoal)).uppercase(), formatVi(uiState.kcalRemainingToday))
                        } else {
                            stringResource(R.string.nutrition_library_search_results_header, formatVi(uiState.kcalRemainingToday))
                        }
                        SectionEyebrow(text = header)
                    }
                    if (uiState.recipes.isEmpty() && uiState.foods.isEmpty()) {
                        item(key = "recipes-empty", contentType = "empty") {
                            if (searching) {
                                HrEmptyState(
                                    title = stringResource(R.string.w3b_library_no_results_title, uiState.searchQuery.trim()),
                                    body = stringResource(R.string.w3b_library_no_results_body),
                                    icon = FitVietIcons.Search,
                                    actionLabel = stringResource(R.string.w3b_library_clear_search),
                                    onAction = { viewModel.onSearchQueryChange("") },
                                )
                            } else {
                                HrEmptyState(
                                    title = stringResource(R.string.nutrition_empty_discover),
                                    body = stringResource(R.string.w3b_library_empty_body),
                                    icon = FitVietIcons.Bowl,
                                    compact = true,
                                )
                            }
                        }
                    } else {
                        items(uiState.recipes, key = { "recipe-${it.recipeId}" }, contentType = { "recipe" }) { recipe ->
                            with(sharedTransitionScope) {
                                RecipeRow(
                                    recipe = recipe,
                                    pending = uiState.isAddingRecipe,
                                    onClick = { onOpenRecipe(recipe.recipeId) },
                                    onAdd = { addRecipe(recipe) },
                                    animatedVisibilityScope = animatedVisibilityScope,
                                )
                            }
                        }
                    }
                    uiState.matchedTemplate?.let { template ->
                        item(key = "matched-template-promo", contentType = "template-promo") {
                            MatchedTemplatePromoCard(template = template, pending = uiState.isApplyingTemplate, onApply = { applyTemplate(template.id) })
                        }
                    }
                    if (uiState.foods.isNotEmpty()) {
                        item(key = "foods-header", contentType = "header") {
                            SectionEyebrow(text = stringResource(R.string.nutrition_library_foods_header), modifier = Modifier.padding(top = 4.dp))
                        }
                        items(uiState.foods, key = { "food-${it.id}" }, contentType = { "food" }) { food -> FoodRow(food = food) }
                    }
                }
                LibraryTab.TEMPLATES -> {
                    if (uiState.templates.isEmpty()) {
                        item(key = "templates-empty", contentType = "empty") {
                            HrEmptyState(
                                title = stringResource(R.string.nutrition_empty_templates),
                                body = stringResource(R.string.w3b_templates_empty_body),
                                icon = FitVietIcons.Bowl,
                                actionLabel = stringResource(R.string.w3b_templates_empty_action),
                                onAction = { viewModel.selectTab(LibraryTab.PLAN) },
                            )
                        }
                    } else {
                        items(uiState.templates, key = { "template-${it.id}" }, contentType = { "template" }) { template ->
                            if (template.goalCode == uiState.matchedGoal.name) {
                                MatchedTemplatePromoCard(template = template, pending = uiState.isApplyingTemplate, onApply = { applyTemplate(template.id) })
                            } else {
                                PlainTemplateCard(template = template, pending = uiState.isApplyingTemplate, onApply = { applyTemplate(template.id) })
                            }
                        }
                    }
                }
                LibraryTab.PLAN -> {
                    val summary = uiState.activePlanSummary
                    if (summary != null) {
                        item(key = "plan-summary") {
                            ActivePlanManageCard(
                                summary = summary,
                                isRegenerating = uiState.isRegeneratingPlan,
                                onView = onOpenPlan,
                                // Review finding (Gate 5b-ii) — navigating into nutrition/plan on
                                // success makes the new week visible; plain `onOpenPlan` so back
                                // returns to this tab's refreshed manage card.
                                onRegenerate = { runAction(R.string.w3b_plan_week_regenerated, onOpenPlan) { viewModel.regenerateActivePlan(summary.planId) } },
                            )
                        }
                    } else {
                        planWizardItems(
                            wizard = uiState.wizard,
                            isGenerating = uiState.isGeneratingPlan,
                            viewModel = viewModel,
                            onGenerate = { runAction(R.string.w3b_plan_generated, onPlanGenerated) { viewModel.generatePlan() } },
                        )
                    }
                }
            }
        }
    }
}

/** Confirms a recipe add from the library row (haptic + "Đã thêm … vào bữa phụ"), or reports a failure. */
private fun confirmAdd(
    result: NutritionActionResult,
    recipe: RecipeWithNutrition,
    messenger: HrMessenger,
    haptic: (HapticEvent) -> Unit,
    onRetry: () -> Unit,
) {
    when (result) {
        NutritionActionResult.DONE -> {
            haptic(HapticEvent.Confirm)
            messenger.show(R.string.w3b_library_added, recipe.nameVi, formatVi(recipe.standardTotals.kcal), kind = HrMessageKind.Success)
        }
        NutritionActionResult.BUSY -> Unit
        NutritionActionResult.FAILED -> messenger.showError(R.string.food_log_failed, onRetry)
    }
}

private fun goalHeaderLabelRes(goal: NutritionGoal): Int = when (goal) {
    NutritionGoal.BULK -> R.string.goal_muscle_gain_title
    NutritionGoal.CUT -> R.string.goal_fat_loss_title
    NutritionGoal.MAINTAIN -> R.string.onboarding_goal_maintain_pill
}

@Composable
private fun SectionEyebrow(text: String, modifier: Modifier = Modifier) {
    Text(text = text, style = HrType.overline, color = HrColors.TextLow, modifier = modifier.semantics { heading() })
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    val focusManager = LocalFocusManager.current
    val hint = stringResource(R.string.nutrition_library_search_placeholder)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonSmall)
            .background(HrColors.SurfaceInput)
            .border(1.dp, if (query.isNotEmpty()) HrColors.BorderAccentDim else HrColors.Border, HrShapes.ButtonSmall)
            .padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(FitVietIcons.Search, contentDescription = null, tint = HrColors.TextLow, modifier = Modifier.size(18.dp))
        Box(modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 12.dp), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(text = hint, style = HrType.bodyM, color = HrColors.TextFaint, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = HrType.bodyM.copy(color = HrColors.TextHi),
                cursorBrush = SolidColor(HrColors.Accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = hint },
            )
        }
        if (query.isNotEmpty()) {
            val clearCd = stringResource(R.string.food_log_search_clear_cd)
            Box(
                modifier = Modifier
                    .size(Dimens.MinTouchTarget)
                    .clip(PillShape)
                    .clickable(role = Role.Button) { onQueryChange("") }
                    .semantics { contentDescription = clearCd },
                contentAlignment = Alignment.Center,
            ) {
                Icon(FitVietIcons.Close, contentDescription = null, tint = HrColors.TextMid, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun TabRow(selected: LibraryTab, onSelect: (LibraryTab) -> Unit) {
    // Scrolls sideways when the three pills don't fit (large font scales) instead of wrapping.
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        TabPill(label = stringResource(R.string.nutrition_library_tab_recipes), selected = selected == LibraryTab.RECIPES, onClick = { onSelect(LibraryTab.RECIPES) })
        TabPill(label = stringResource(R.string.nutrition_quick_templates), selected = selected == LibraryTab.TEMPLATES, onClick = { onSelect(LibraryTab.TEMPLATES) })
        TabPill(label = stringResource(R.string.nutrition_library_tab_plan), selected = selected == LibraryTab.PLAN, onClick = { onSelect(LibraryTab.PLAN) })
    }
}

@Composable
private fun TabPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(PillShape)
            .background(if (selected) HrColors.AccentFill else Color.Transparent)
            .border(1.dp, if (selected) HrColors.AccentFill else HrColors.Border, PillShape)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, style = if (selected) HrType.labelS else HrType.bodyS, color = if (selected) HrColors.OnAccent else HrColors.TextMid, maxLines = 1)
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SharedTransitionScope.RecipeRow(
    recipe: RecipeWithNutrition,
    pending: Boolean,
    onClick: () -> Unit,
    onAdd: () -> Unit,
    animatedVisibilityScope: AnimatedVisibilityScope,
) {
    val meta = stringResource(R.string.nutrition_library_recipe_meta, formatVi(recipe.standardTotals.kcal), recipe.standardTotals.proteinG)
    val addCd = stringResource(R.string.w3b_library_add_cd, recipe.nameVi)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardSmall)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardSmall)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 15.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp, top = 5.dp, bottom = 5.dp)) {
            Text(
                text = recipe.nameVi,
                style = HrType.labelL,
                color = HrColors.TextHi,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.sharedElement(
                    rememberSharedContentState(key = "recipe-title-${recipe.recipeId}"),
                    animatedVisibilityScope = animatedVisibilityScope,
                ),
            )
            Text(text = meta, style = HrType.caption, color = HrColors.TextLow, modifier = Modifier.padding(top = 2.dp))
        }
        Box(
            modifier = Modifier
                .heightIn(min = Dimens.MinTouchTarget)
                .alpha(if (pending) 0.6f else 1f)
                .clip(HrShapes.ButtonSmall)
                .border(1.5.dp, HrColors.BorderAccentDim, HrShapes.ButtonSmall)
                .clickable(enabled = !pending, role = Role.Button, onClick = onAdd)
                .semantics { contentDescription = addCd }
                .padding(horizontal = 13.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = stringResource(R.string.nutrition_library_add_button), style = HrType.labelS, color = HrColors.Accent, maxLines = 1)
        }
    }
}

@Composable
private fun FoodRow(food: FoodEntity) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardSmall)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardSmall)
            .semantics(mergeDescendants = true) { }
            .padding(horizontal = 15.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(text = food.nameVi, style = HrType.labelL, color = HrColors.TextHi, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                text = stringResource(R.string.nutrition_food_macros_per_100g, food.proteinG.toInt(), food.carbG.toInt(), food.fatG.toInt()),
                style = HrType.caption,
                color = HrColors.TextLow,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Text(text = stringResource(R.string.nutrition_food_per_100g, formatVi(food.kcalPer100g)), style = HrType.labelS, color = HrColors.Accent, maxLines = 1)
    }
}

/** The mock's own literal card — gradient shell, "THỰC ĐƠN MẪU · 1 CHẠM" eyebrow, 1-tap apply CTA.
 * Used both as the Món ăn tab's cross-sell teaser and as the matched card within the Thực đơn mẫu
 * tab's own list. [pending] disables the CTA and dims it while `generateFromTemplate` runs. */
@Composable
private fun MatchedTemplatePromoCard(template: MealPlanTemplateEntity, pending: Boolean, onApply: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(Brush.linearGradient(listOf(HrColors.GradientCardStart, HrColors.GradientCardEnd), start = Offset(0f, 0f)))
            .border(1.dp, HrColors.BorderGradient, HrShapes.CardRegular)
            .padding(15.dp),
    ) {
        Text(text = stringResource(R.string.nutrition_library_template_badge), style = HrType.overline, color = HrColors.Accent)
        Text(text = template.nameVi, style = HrType.titleS, color = HrColors.TextHi, modifier = Modifier.padding(top = 3.dp).semantics { heading() })
        Text(text = template.descriptionVi, style = HrType.bodyXS, color = HrColors.TextLow, modifier = Modifier.padding(top = 2.dp))
        Text(
            text = stringResource(R.string.nutrition_template_meta, template.kcalPerDay, template.proteinPerDayG, template.mealsPerDay),
            style = HrType.labelXS,
            color = HrColors.TextMid,
            modifier = Modifier.padding(top = 6.dp),
        )
        TemplateCta(filled = true, pending = pending, onClick = onApply, modifier = Modifier.padding(top = 10.dp))
    }
}

/** A non-matched entry in the Thực đơn mẫu tab's list — plain surface card. */
@Composable
private fun PlainTemplateCard(template: MealPlanTemplateEntity, pending: Boolean, onApply: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(text = template.nameVi, style = HrType.titleS, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })
        Text(text = template.descriptionVi, style = HrType.bodyXS, color = HrColors.TextLow)
        Text(
            text = stringResource(R.string.nutrition_template_meta, template.kcalPerDay, template.proteinPerDayG, template.mealsPerDay),
            style = HrType.labelXS,
            color = HrColors.TextMid,
        )
        TemplateCta(filled = false, pending = pending, onClick = onApply, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun TemplateCta(filled: Boolean, pending: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .alpha(if (pending) 0.6f else 1f)
            .clip(HrShapes.ButtonSmall)
            .then(if (filled) Modifier.background(HrColors.AccentFill) else Modifier.border(1.5.dp, HrColors.BorderAccentDim, HrShapes.ButtonSmall))
            .clickable(enabled = !pending, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.nutrition_library_template_apply),
            style = HrType.labelM,
            color = if (filled) HrColors.OnAccent else HrColors.Accent,
            textAlign = TextAlign.Center,
        )
    }
}

/** Kế hoạch tuần tab, "manage" mode (Gate 5b-ii) — an active plan already exists, so this is a
 * summary + two actions rather than the wizard. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActivePlanManageCard(summary: ActivePlanSummary, isRegenerating: Boolean, onView: () -> Unit, onRegenerate: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(Brush.linearGradient(listOf(HrColors.GradientCardStart, HrColors.GradientCardEnd), start = Offset(0f, 0f)))
            .border(1.dp, HrColors.BorderGradient, HrShapes.CardRegular)
            .padding(15.dp),
    ) {
        Text(text = stringResource(R.string.nutrition_library_plan_summary_title).uppercase(), style = HrType.overline, color = HrColors.Accent)
        Text(
            text = stringResource(
                R.string.nutrition_library_plan_summary,
                stringResource(wizardGoalLabelRes(summary.goal)),
                formatVi(summary.kcalTarget),
                summary.proteinTargetG,
                summary.mealsPerDay,
            ),
            style = HrType.titleS,
            color = HrColors.TextHi,
            modifier = Modifier.padding(top = 3.dp),
        )
        // FlowRow: the two buttons stack at large font scales instead of squeezing their labels.
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            maxItemsInEachRow = 2,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = Dimens.MinTouchTarget)
                    .alpha(if (isRegenerating) 0.6f else 1f)
                    .clip(HrShapes.ButtonSmall)
                    .border(1.5.dp, HrColors.BorderAccentDim, HrShapes.ButtonSmall)
                    .clickable(enabled = !isRegenerating, role = Role.Button, onClick = onRegenerate)
                    .padding(horizontal = 10.dp, vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = stringResource(R.string.nutrition_plan_regenerate_week), style = HrType.labelM, color = HrColors.Accent, textAlign = TextAlign.Center)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonSmall)
                    .background(HrColors.AccentFill)
                    .clickable(role = Role.Button, onClick = onView)
                    .padding(horizontal = 10.dp, vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = stringResource(R.string.nutrition_library_plan_view), style = HrType.labelM, color = HrColors.OnAccent, textAlign = TextAlign.Center)
            }
        }
    }
}

/** Kế hoạch tuần tab, "create" mode (Gate 5b-ii) — no active plan, so the tab shows the wizard
 * merged in from the retired `CreatePlanScreen`, one `item{}` per section inside the shared list. */
private fun LazyListScope.planWizardItems(
    wizard: PlanWizardState,
    isGenerating: Boolean,
    viewModel: NutritionLibraryViewModel,
    onGenerate: () -> Unit,
) {
    item(key = "wizard-intro") {
        Text(text = stringResource(R.string.w3b_wizard_intro), style = HrType.bodyS, color = HrColors.TextMid)
    }
    item(key = "wizard-goal") {
        WizardSection(label = stringResource(R.string.nutrition_create_plan_goal)) {
            WizardChips {
                WIZARD_GOAL_OPTIONS.forEach { (goal, labelRes) ->
                    WizardPillChip(label = stringResource(labelRes), selected = wizard.goal == goal, onClick = { viewModel.selectWizardGoal(goal) })
                }
            }
        }
    }
    item(key = "wizard-kcal") {
        val label = stringResource(R.string.nutrition_create_plan_kcal)
        WizardSection(label = label) {
            WizardStepper(
                label = label,
                valueText = stringResource(R.string.nutrition_meal_kcal, formatVi(wizard.kcalTarget)),
                onDecrement = viewModel::decrementWizardKcal,
                onIncrement = viewModel::incrementWizardKcal,
            )
        }
    }
    item(key = "wizard-protein") {
        val label = stringResource(R.string.nutrition_create_plan_protein)
        WizardSection(label = label) {
            WizardStepper(
                label = label,
                valueText = stringResource(R.string.nutrition_recipe_grams, wizard.proteinTargetG),
                onDecrement = viewModel::decrementWizardProtein,
                onIncrement = viewModel::incrementWizardProtein,
            )
        }
    }
    item(key = "wizard-meals") {
        WizardSection(label = stringResource(R.string.nutrition_create_plan_meals_per_day)) {
            WizardChips {
                (NutritionLibraryViewModel.MIN_MEALS_PER_DAY..NutritionLibraryViewModel.MAX_MEALS_PER_DAY).forEach { count ->
                    WizardPillChip(label = formatVi(count), selected = wizard.mealsPerDay == count, onClick = { viewModel.selectWizardMealsPerDay(count) })
                }
            }
        }
    }
    item(key = "wizard-cook-time") {
        WizardSection(label = stringResource(R.string.nutrition_create_plan_cook_time)) {
            WizardChips {
                NutritionLibraryViewModel.COOK_TIME_OPTIONS.forEach { minutes ->
                    WizardPillChip(
                        label = if (minutes == null) {
                            stringResource(R.string.nutrition_create_plan_cook_time_unlimited)
                        } else {
                            stringResource(R.string.nutrition_create_plan_cook_time_option, minutes)
                        },
                        selected = wizard.cookTimeCeilingMinutes == minutes,
                        onClick = { viewModel.selectWizardCookTimeCeiling(minutes) },
                    )
                }
            }
        }
    }
    item(key = "wizard-generate") {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
                .heightIn(min = HrDimens.CtaHeight)
                .alpha(if (isGenerating) 0.6f else 1f)
                .clip(HrShapes.ButtonCta)
                .background(HrColors.AccentFill)
                .clickable(enabled = !isGenerating, role = Role.Button, onClick = onGenerate)
                .padding(horizontal = 16.dp, vertical = HrDimens.CtaPaddingVertical),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = stringResource(R.string.nutrition_create_plan_generate), style = HrType.button, color = HrColors.OnAccent, textAlign = TextAlign.Center)
        }
    }
}

private val WIZARD_GOAL_OPTIONS = listOf(
    NutritionGoal.CUT to R.string.nutrition_create_plan_goal_cut,
    NutritionGoal.MAINTAIN to R.string.nutrition_create_plan_goal_maintain,
    NutritionGoal.BULK to R.string.nutrition_create_plan_goal_bulk,
)

/** Review finding (Gate 5b-ii) — [ActivePlanManageCard] must NOT reuse [goalHeaderLabelRes]: a plan's
 * summary reflects the wizard's own "Tăng cân"/"Giảm mỡ"/"Duy trì" choice, not the onboarding
 * vocabulary ("Tăng cơ" is not a synonym of "Tăng cân"). */
private fun wizardGoalLabelRes(goal: NutritionGoal): Int =
    WIZARD_GOAL_OPTIONS.first { (option, _) -> option == goal }.second

@Composable
private fun WizardSection(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(text = label.uppercase(), style = HrType.overline, color = HrColors.TextLow, modifier = Modifier.semantics { heading() })
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WizardChips(content: @Composable () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
private fun WizardStepper(label: String, valueText: String, onDecrement: () -> Unit, onIncrement: () -> Unit) {
    val haptics = rememberHrHaptics()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PillShape)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, PillShape),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        WizardStepperButton(
            icon = FitVietIcons.Minus,
            contentDescription = stringResource(R.string.w3b_stepper_decrease_cd, label.lowercase()),
            onClick = {
                haptics.perform(HapticEvent.Tick)
                onDecrement()
            },
        )
        Text(text = valueText, style = HrType.numericS, color = HrColors.TextHi, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
        WizardStepperButton(
            icon = FitVietIcons.Plus,
            contentDescription = stringResource(R.string.w3b_stepper_increase_cd, label.lowercase()),
            onClick = {
                haptics.perform(HapticEvent.Tick)
                onIncrement()
            },
        )
    }
}

@Composable
private fun WizardStepperButton(icon: androidx.compose.ui.graphics.vector.ImageVector, contentDescription: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(Dimens.MinTouchTarget)
            .clip(PillShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun WizardPillChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val haptics = rememberHrHaptics()
    Box(
        modifier = Modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(PillShape)
            .background(if (selected) HrColors.AccentFill else HrColors.Surface)
            .border(1.dp, if (selected) HrColors.AccentFill else HrColors.Border, PillShape)
            .selectable(selected = selected, role = Role.RadioButton) {
                if (!selected) haptics.perform(HapticEvent.Segment)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, style = HrType.labelS, color = if (selected) HrColors.OnAccent else HrColors.TextMid, textAlign = TextAlign.Center)
    }
}
