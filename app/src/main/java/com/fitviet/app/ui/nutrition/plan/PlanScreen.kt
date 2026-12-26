package com.fitviet.app.ui.nutrition.plan

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.domain.MealSlot
import com.fitviet.app.domain.NutritionActionResult
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.HrLoading
import com.fitviet.app.ui.common.HrMessageKind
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
import com.fitviet.app.util.longLabelRes
import com.fitviet.app.util.shortLabelRes
import java.time.DayOfWeek
import kotlinx.coroutines.launch

/** Redesign Gate 5d — token re-skin, same convention as Gate 4c's `SupersetScreens.kt`/
 * `TechniquePickerSheet.kt` swap: legacy `Accent`/`SurfaceCard`/`CardBorder`/`MaterialTheme.typography`
 * tokens replaced with `HrColors`/`HrDisplay`/`HrBody`/`HrShapes`/`HrDimens`, `HrBackChip` swapped
 * in for the inline back-chip `Box`.
 *
 * Not a pure token swap — three call-site changes ride along, each because the direct token
 * translation had a real Hr-token sibling precedent that was strictly better, not because this
 * gate went looking for extra scope:
 * - Both regenerate links picked up `MonthlyPlanDetailScreen.WeekSection`'s treatment for the same
 *   kind of link (disabled-state dimming via `TextFaint`, a real 44dp `Dimens.MinTouchTarget` tap
 *   target via `heightIn`, and the padding that creates it) — the pre-Gate-5d links had none of these.
 * - `PlanMealRow`'s recipe name gained `Modifier.padding(top = 2.dp)`, matching `NutritionScreen`'s
 *   `MealRow` eyebrow-title pair (same 10sp/1sp-letterSpacing eyebrow over 15sp title shape), an
 *   idiom this file already reproduces byte-for-byte everywhere else.
 * - The meal-row `LazyColumn`'s gap moved off the legacy `Dimens.ListGapLarge` (12dp) onto a raw
 *   10dp, matching `HandbookScreen`/`HandbookMuscleGroupScreen`'s own Hr-token list gap — `CalendarScreen.kt`
 *   (this screen's own sibling, re-skinned in the same gate) makes the identical change for the
 *   identical reason. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanScreen(viewModel: PlanViewModel, onBack: () -> Unit, onOpenCalendar: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    val messenger = LocalHrMessenger.current
    val haptics = rememberHrHaptics()

    // W3-B — regenerating used to be silent: now it confirms (haptic + message) or offers a retry.
    fun regenerate(done: Int, action: suspend () -> NutritionActionResult) {
        coroutineScope.launch {
            when (action()) {
                NutritionActionResult.DONE -> {
                    haptics.perform(HapticEvent.Confirm)
                    messenger.show(done, kind = HrMessageKind.Success)
                }
                NutritionActionResult.BUSY -> Unit
                NutritionActionResult.FAILED -> messenger.showError(R.string.food_log_failed) { regenerate(done, action) }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(HrColors.Bg)) {
        Row(
            modifier = Modifier.padding(start = HrDimens.ScreenPaddingHorizontal, end = HrDimens.ScreenPaddingHorizontal - 4.dp, top = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HrBackChip(onClick = onBack)
            Text(
                text = stringResource(R.string.nutrition_plan_title),
                style = HrType.headlineM,
                color = HrColors.TextHi,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 4.dp).semantics { heading() },
            )
            if (uiState.hasActivePlan) {
                val calendarCd = stringResource(R.string.w3b_plan_open_calendar_cd)
                Box(
                    modifier = Modifier
                        .size(Dimens.MinTouchTarget)
                        .clip(HrShapes.CardSmall)
                        .clickable(role = Role.Button, onClick = onOpenCalendar)
                        .semantics { contentDescription = calendarCd },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(HrShapes.CardSmall)
                            .background(HrColors.Surface)
                            .border(1.dp, HrColors.Border, HrShapes.CardSmall),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(FitVietIcons.Calendar, contentDescription = null, tint = HrColors.TextMid, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        when {
            !uiState.isLoaded -> HrLoading(modifier = Modifier.fillMaxWidth().padding(HrDimens.ScreenPaddingHorizontal))
            !uiState.hasActivePlan -> HrEmptyState(
                title = stringResource(R.string.w3b_plan_empty_title),
                body = stringResource(R.string.w3b_plan_empty_body),
                icon = FitVietIcons.Calendar,
                actionLabel = stringResource(R.string.w3b_plan_empty_action),
                onAction = onBack,
                modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 24.dp),
            )
            else -> PlanContent(
                uiState = uiState,
                onSelectDay = { index ->
                    if (index != uiState.selectedDayIndex) haptics.perform(HapticEvent.Segment)
                    viewModel.selectDay(index)
                },
                onRegenerateDay = { dayId -> regenerate(R.string.w3b_plan_day_regenerated) { viewModel.regenerateDay(dayId) } },
                onRegenerateWeek = { planId -> regenerate(R.string.w3b_plan_week_regenerated) { viewModel.regenerateWeek(planId) } },
                onOpenMeal = { meal -> viewModel.openSwapSheet(meal.mealId, meal.kcal) },
            )
        }
    }

    if (uiState.swap.mealId != null) {
        SwapSheet(
            state = uiState.swap,
            onReroll = {
                haptics.perform(HapticEvent.Tick)
                viewModel.rerollSwap()
            },
            onApply = {
                coroutineScope.launch {
                    if (viewModel.applyCurrentSwap()) {
                        haptics.perform(HapticEvent.Confirm)
                        messenger.show(R.string.w3b_swap_done, kind = HrMessageKind.Success)
                    } else {
                        messenger.showError(R.string.food_log_failed)
                    }
                }
            },
            onDismiss = viewModel::dismissSwapSheet,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanContent(
    uiState: PlanUiState,
    onSelectDay: (Int) -> Unit,
    onRegenerateDay: (Long) -> Unit,
    onRegenerateWeek: (Long) -> Unit,
    onOpenMeal: (PlanMealUiItem) -> Unit,
) {
    val selectedDay = uiState.days.getOrNull(uiState.selectedDayIndex)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = HrDimens.ScreenPaddingHorizontal)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        uiState.days.forEachIndexed { index, day ->
            DayTab(
                label = stringResource(DayOfWeek.of(day.dayOfWeek).shortLabelRes()),
                longLabel = stringResource(DayOfWeek.of(day.dayOfWeek).longLabelRes()),
                isSelected = index == uiState.selectedDayIndex,
                onClick = { onSelectDay(index) },
            )
        }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = HrDimens.ScreenPaddingHorizontal, end = HrDimens.ScreenPaddingHorizontal, top = 14.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (selectedDay != null) {
            item(key = "day-totals") {
                Text(
                    text = stringResource(
                        R.string.nutrition_plan_day_totals,
                        formatVi(selectedDay.totalKcal),
                        selectedDay.totalProteinG,
                        selectedDay.totalCarbG,
                        selectedDay.totalFatG,
                    ),
                    style = HrType.bodyS,
                    color = HrColors.TextMid,
                )
            }
            items(selectedDay.meals, key = { it.mealId }) { meal ->
                PlanMealRow(meal = meal, onClick = { onOpenMeal(meal) }, modifier = Modifier.animateItem())
            }
            item(key = "hint") {
                Text(text = stringResource(R.string.w3b_plan_swap_hint), style = HrType.caption, color = HrColors.TextFaint)
            }
            item(key = "actions") {
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PlanTextAction(
                        text = stringResource(R.string.nutrition_plan_regenerate_day),
                        enabled = !uiState.isRegenerating,
                        onClick = { onRegenerateDay(selectedDay.dayId) },
                    )
                    uiState.activePlanId?.let { planId ->
                        PlanTextAction(
                            text = stringResource(R.string.nutrition_plan_regenerate_week),
                            enabled = !uiState.isRegenerating,
                            onClick = { onRegenerateWeek(planId) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanTextAction(text: String, enabled: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonSmall)
            .border(1.dp, HrColors.Border, HrShapes.ButtonSmall)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val tint = if (enabled) HrColors.Accent else HrColors.TextFaint
        Icon(FitVietIcons.Repeat, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text(text = text, style = HrType.labelS, color = tint)
    }
}

@Composable
private fun DayTab(label: String, longLabel: String, isSelected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(PillShape)
            .background(if (isSelected) HrColors.AccentFill else HrColors.Surface)
            .border(1.dp, if (isSelected) HrColors.AccentFill else HrColors.Border, PillShape)
            .selectable(selected = isSelected, role = Role.Tab, onClick = onClick)
            .semantics { contentDescription = longLabel }
            .padding(horizontal = 18.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, style = HrType.labelS, color = if (isSelected) HrColors.OnAccent else HrColors.TextLow)
    }
}

@Composable
private fun PlanMealRow(meal: PlanMealUiItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    // Plan slots are stored as the Vietnamese slot names; show them in the UI language.
    val slot = MealSlot.entries.firstOrNull { it.stored == meal.slot }?.let { stringResource(it.labelRes()) } ?: meal.slot
    val swapCd = stringResource(R.string.w3b_plan_meal_cd, slot, meal.recipeName, formatVi(meal.kcal))
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = swapCd }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = slot.uppercase(), style = HrType.overline, color = HrColors.TextFaint)
            Text(
                text = meal.recipeName,
                style = HrType.labelL,
                color = HrColors.TextHi,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Text(
            text = stringResource(R.string.nutrition_meal_kcal, formatVi(meal.kcal)),
            style = HrType.labelM,
            color = HrColors.Accent,
            maxLines = 1,
            softWrap = false,
        )
        Icon(FitVietIcons.Repeat, contentDescription = null, tint = HrColors.TextFaint, modifier = Modifier.size(16.dp))
    }
}
