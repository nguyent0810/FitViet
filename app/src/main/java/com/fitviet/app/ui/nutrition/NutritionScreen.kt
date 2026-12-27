package com.fitviet.app.ui.nutrition

import android.graphics.BlurMaskFilter
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.MealEntity
import com.fitviet.app.domain.KcalRingMode
import com.fitviet.app.domain.KcalStatus
import com.fitviet.app.domain.MealSlot
import com.fitviet.app.domain.MealSlotGroup
import com.fitviet.app.domain.NutritionTargets
import com.fitviet.app.domain.NutritionTotals
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.ui.common.HrAutoShrinkText
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.HrErrorState
import com.fitviet.app.ui.common.HrLoading
import com.fitviet.app.ui.common.HrMessageKind
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.Motion
import com.fitviet.app.ui.theme.PillShape
import com.fitviet.app.util.formatVi
import com.fitviet.app.util.longLabelRes
import com.fitviet.app.util.shortLabelRes
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import android.graphics.Paint as FrameworkPaint
import com.fitviet.app.ui.common.TestTags
import androidx.compose.ui.platform.testTag

/**
 * P1-5 — the daily food log. Day switcher → calorie ring + macro bars against the personal targets →
 * "Thêm nhanh" → the four meal slots (Sáng/Trưa/Tối/Phụ) with their entries. Tap or long-press an
 * entry to change its portion, swipe it left to delete (undo in the snackbar). An empty slot offers
 * "Như hôm qua" when the previous day had something in it. The recipe library stays one tap away.
 */
@Composable
fun NutritionScreen(
    viewModel: NutritionViewModel,
    onOpenLibrary: () -> Unit,
    /** r2-browse-groups — "Thực phẩm & món Việt", the food library by group. */
    onOpenFoods: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val quickAdd by viewModel.quickAdd.collectAsStateWithLifecycle()
    val editing by viewModel.editing.collectAsStateWithLifecycle()
    val messenger = LocalHrMessenger.current
    var quickAddSlot by remember { mutableStateOf<MealSlot?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showCopyPicker by remember { mutableStateOf(false) }
    val haptics = rememberHrHaptics()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshToday() }

    // W2-J — Home's "Ghi bữa ăn" lands here with the quick-add sheet already open.
    LaunchedEffect(viewModel) {
        if (viewModel.consumeQuickAddRequest()) {
            viewModel.resetQuickAdd()
            quickAddSlot = viewModel.defaultSlot()
        }
    }

    LaunchedEffect(viewModel, messenger) {
        viewModel.events.collect { event ->
            when (event) {
                is NutritionEvent.Logged -> {
                    quickAddSlot = null
                    messenger.show(
                        R.string.food_log_logged,
                        event.name,
                        formatVi(event.kcal),
                        kind = HrMessageKind.Success,
                        actionLabel = R.string.food_log_undo,
                        onAction = { viewModel.undoLog(event.mealId) },
                    )
                }
                is NutritionEvent.Deleted -> messenger.showUndo(R.string.food_log_deleted, event.meal.nameVi) {
                    viewModel.restoreMeal(event.meal)
                }
                is NutritionEvent.Repeated -> {
                    quickAddSlot = null
                    messenger.showPlural(
                        R.plurals.w3b_repeated,
                        event.count,
                        event.count,
                        kind = HrMessageKind.Success,
                        actionLabel = R.string.food_log_undo,
                        onAction = { viewModel.undoRepeat(event.mealIds) },
                    )
                }
                is NutritionEvent.DayCopied -> messenger.showPlural(
                    R.plurals.w3b_copy_day_done,
                    event.count,
                    event.count,
                    LocalDate.ofEpochDay(event.targetDay).format(DAY_MONTH),
                    kind = HrMessageKind.Success,
                    actionLabel = R.string.food_log_undo,
                    onAction = { viewModel.undoCopy(event.mealIds, event.sourceDay) },
                )
                NutritionEvent.NothingToRepeat -> messenger.show(R.string.food_log_nothing_to_repeat)
                NutritionEvent.NothingToCopy -> messenger.show(R.string.w2j_copy_day_empty)
                NutritionEvent.Updated -> messenger.show(R.string.food_log_updated, kind = HrMessageKind.Success)
                is NutritionEvent.FoodSaved -> Unit // the sheet moves straight on to the portion picker
                NutritionEvent.FoodDeleted -> Unit
                NutritionEvent.Failed -> messenger.showError(R.string.food_log_failed)
            }
        }
    }

    val openQuickAdd: (MealSlot) -> Unit = { slot ->
        viewModel.resetQuickAdd()
        quickAddSlot = slot
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(HrColors.Bg),
        contentPadding = PaddingValues(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "title") {
            Text(
                text = stringResource(R.string.nutrition_title),
                style = HrType.displayS,
                color = HrColors.TextHi,
                modifier = Modifier.semantics { heading() },
            )
        }
        item(key = "day") {
            DaySwitcher(
                epochDay = uiState.epochDay,
                todayEpochDay = uiState.todayEpochDay,
                onPrevious = {
                    haptics.perform(HapticEvent.Tick)
                    viewModel.shiftDay(-1)
                },
                onNext = {
                    haptics.perform(HapticEvent.Tick)
                    viewModel.shiftDay(1)
                },
                onPick = { showDatePicker = true },
                onToday = {
                    haptics.perform(HapticEvent.Tick)
                    viewModel.selectDay(uiState.todayEpochDay)
                },
            )
        }
        when {
            uiState.loadFailed -> item(key = "error") { HrErrorState(onRetry = viewModel::retry) }
            !uiState.isLoaded -> item(key = "loading") { HrLoading(modifier = Modifier.fillMaxWidth().height(220.dp)) }
            else -> {
                item(key = "summary") { SummaryCard(totals = uiState.totals, targets = uiState.targets, mode = uiState.ringMode) }
                if (!uiState.showProfilePrompt) {
                    item(key = "targets") { TargetsSourceRow(hasBodyProfile = uiState.hasBodyProfile, onClick = viewModel::openBodyProfileSheet) }
                }
                item(key = "quickadd") { QuickAddButton(onClick = { openQuickAdd(viewModel.defaultSlot()) }) }
                // Under "Thêm nhanh", never above it: the prompt must not push logging off screen.
                if (uiState.showProfilePrompt) {
                    item(key = "prompt") {
                        ProfilePromptCard(
                            defaultKcal = uiState.targets.kcal,
                            onStart = viewModel::openBodyProfileSheet,
                            onLater = viewModel::dismissProfilePrompt,
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
                if (uiState.isEmpty) {
                    item(key = "empty") {
                        HrEmptyState(
                            title = stringResource(if (uiState.isToday) R.string.food_log_day_empty_title else R.string.food_log_day_empty_title_past),
                            body = stringResource(R.string.food_log_day_empty_body),
                            icon = FitVietIcons.Bowl,
                            compact = true,
                        )
                    }
                }
                items(uiState.groups, key = { "slot-${it.slot.name}" }) { group ->
                    SlotCard(
                        group = group,
                        previous = uiState.previousDay[group.slot],
                        foodUnits = uiState.foodUnits,
                        sizedFoods = uiState.sizedFoods,
                        onAdd = { openQuickAdd(group.slot) },
                        onRepeat = { viewModel.repeatPreviousDay(group.slot) },
                        onOpenEntry = viewModel::openEntry,
                        onDeleteEntry = viewModel::removeMeal,
                    )
                }
                if (!uiState.isEmpty) {
                    item(key = "copy-day") {
                        FoodLogOutlineAction(
                            icon = FitVietIcons.Repeat,
                            text = stringResource(R.string.w2j_copy_day),
                            onClick = { showCopyPicker = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                // r2-browse-groups — browsing sits right under the day's log, where "what can I eat?"
                // comes up, instead of a single row at the very bottom.
                item(key = "library") { NutritionBrowseLinks(onOpenFoods = onOpenFoods, onOpenRecipes = onOpenLibrary) }
                uiState.week?.let { week ->
                    item(key = "week") {
                        NutritionWeekCard(
                            week = week,
                            selectedDay = uiState.epochDay,
                            todayEpochDay = uiState.todayEpochDay,
                            targets = uiState.targets,
                            onSelectDay = viewModel::selectDay,
                        )
                    }
                }
            }
        }
        item(key = "footer") {
            Text(
                text = stringResource(R.string.nutrition_footer),
                style = HrType.caption,
                color = HrColors.TextFaint,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            )
        }
    }

    quickAddSlot?.let { slot ->
        QuickAddSheet(
            state = quickAdd,
            initialSlot = slot,
            previousDay = uiState.previousDay,
            onQueryChange = viewModel::setQuery,
            onTabChange = viewModel::selectTab,
            onLogFood = viewModel::logFood,
            onLogManual = viewModel::logManual,
            onRepeat = viewModel::repeatPreviousDay,
            onToggleFavorite = viewModel::toggleFavorite,
            onSaveFood = viewModel::saveUserFood,
            onDeleteFood = viewModel::deleteUserFood,
            onDismiss = { quickAddSlot = null },
        )
    }

    editing?.let { state ->
        EntryEditSheet(
            state = state,
            onSave = viewModel::saveEntry,
            onDelete = viewModel::removeMeal,
            onDismiss = viewModel::closeEntry,
        )
    }

    if (showDatePicker) {
        FoodLogDatePicker(
            epochDay = uiState.epochDay,
            todayEpochDay = uiState.todayEpochDay,
            onPick = { day ->
                showDatePicker = false
                viewModel.selectDay(day)
            },
            onDismiss = { showDatePicker = false },
        )
    }

    if (showCopyPicker) {
        // Default to the next day (or yesterday when copying today), never the source day itself.
        val suggested = if (uiState.epochDay < uiState.todayEpochDay) uiState.epochDay + 1 else uiState.epochDay - 1
        FoodLogDatePicker(
            epochDay = suggested,
            todayEpochDay = uiState.todayEpochDay,
            excludedDay = uiState.epochDay,
            title = stringResource(R.string.w2j_copy_day_pick_title),
            confirmLabel = stringResource(R.string.w2j_copy_day_confirm),
            onPick = { day ->
                showCopyPicker = false
                haptics.perform(HapticEvent.Confirm)
                viewModel.copyDayTo(day)
            },
            onDismiss = { showCopyPicker = false },
        )
    }

    uiState.bodyProfileForm?.let { form ->
        BodyProfileSheet(
            initial = form,
            onSave = viewModel::saveBodyProfile,
            onDismiss = viewModel::dismissBodyProfileSheet,
            showSkip = false,
        )
    }
}

// ---------------------------------------------------------------- Day switcher

@Composable
internal fun DaySwitcher(
    epochDay: Long,
    todayEpochDay: Long,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onPick: () -> Unit,
    onToday: () -> Unit,
) {
    val date = LocalDate.ofEpochDay(epochDay)
    val dateText = stringResource(R.string.food_log_day_date, stringResource(date.dayOfWeek.longLabelRes()), date.format(DAY_MONTH))
    // Older days use the short weekday ("T5, 24/12") so the title fits next to "Hôm nay" even at
    // large font scales; the long form stays in the subtitle/TalkBack label.
    val shortDate = stringResource(R.string.food_log_day_date, stringResource(date.dayOfWeek.shortLabelRes()), date.format(DAY_MONTH))
    val title = when (epochDay) {
        todayEpochDay -> stringResource(R.string.food_log_day_today)
        todayEpochDay - 1 -> stringResource(R.string.food_log_day_yesterday)
        else -> shortDate
    }
    val showSubtitle = epochDay >= todayEpochDay - 1
    val pickCd = stringResource(R.string.food_log_pick_date_cd, dateText)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardSmall)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardSmall)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FoodLogIconButton(FitVietIcons.ChevronLeft, stringResource(R.string.food_log_prev_day_cd), onPrevious, tint = HrColors.TextHi)
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 52.dp)
                .clip(HrShapes.ButtonSmall)
                .clickable(role = Role.Button, onClick = onPick)
                .semantics(mergeDescendants = true) { contentDescription = pickCd },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(FitVietIcons.Calendar, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(18.dp))
            Column(modifier = Modifier.padding(start = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = title, style = HrType.labelL, color = HrColors.TextHi, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (showSubtitle) {
                    Text(text = dateText, style = HrType.caption, color = HrColors.TextLow, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (epochDay < todayEpochDay - 1) {
            Text(
                text = stringResource(R.string.food_log_day_today),
                style = HrType.labelS,
                color = HrColors.Accent,
                modifier = Modifier
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonSmall)
                    .clickable(role = Role.Button, onClick = onToday)
                    .padding(horizontal = 8.dp, vertical = 14.dp),
            )
        }
        FoodLogIconButton(
            FitVietIcons.ChevronRight,
            stringResource(R.string.food_log_next_day_cd),
            onNext,
            tint = HrColors.TextHi,
            enabled = epochDay < todayEpochDay,
        )
    }
}

private val DAY_MONTH: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FoodLogDatePicker(
    epochDay: Long,
    todayEpochDay: Long,
    onPick: (Long) -> Unit,
    onDismiss: () -> Unit,
    excludedDay: Long? = null,
    title: String? = null,
    confirmLabel: String? = null,
) {
    val todayMillis = todayEpochDay * MILLIS_PER_DAY
    val excludedMillis = excludedDay?.let { it * MILLIS_PER_DAY }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = epochDay * MILLIS_PER_DAY,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                utcTimeMillis <= todayMillis && (excludedMillis == null || utcTimeMillis / MILLIS_PER_DAY != excludedMillis / MILLIS_PER_DAY)
            override fun isSelectableYear(year: Int): Boolean = year <= LocalDate.ofEpochDay(todayEpochDay).year
        },
    )
    val colors = DatePickerDefaults.colors(
        containerColor = HrColors.Surface,
        titleContentColor = HrColors.TextLow,
        headlineContentColor = HrColors.TextHi,
        weekdayContentColor = HrColors.TextLow,
        subheadContentColor = HrColors.TextMid,
        navigationContentColor = HrColors.TextHi,
        yearContentColor = HrColors.TextMid,
        currentYearContentColor = HrColors.Accent,
        selectedYearContentColor = HrColors.OnAccent,
        selectedYearContainerColor = HrColors.AccentFill,
        dayContentColor = HrColors.TextHi,
        disabledDayContentColor = HrColors.TextFaint.copy(alpha = 0.5f),
        selectedDayContentColor = HrColors.OnAccent,
        selectedDayContainerColor = HrColors.AccentFill,
        todayContentColor = HrColors.Accent,
        todayDateBorderColor = HrColors.Accent,
        dividerColor = HrColors.Border,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = colors,
        confirmButton = {
            TextButton(onClick = { state.selectedDateMillis?.let { onPick(it / MILLIS_PER_DAY) } ?: onDismiss() }) {
                Text(confirmLabel ?: stringResource(R.string.food_log_date_ok), style = HrType.labelM, color = HrColors.Accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.food_log_cancel), style = HrType.labelM, color = HrColors.TextMid)
            }
        },
    ) {
        if (title != null) {
            DatePicker(
                state = state,
                colors = colors,
                showModeToggle = false,
                title = {
                    Text(
                        text = title,
                        style = HrType.labelM,
                        color = HrColors.TextLow,
                        modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp),
                    )
                },
            )
        } else {
            DatePicker(state = state, colors = colors, showModeToggle = false)
        }
    }
}

private const val MILLIS_PER_DAY = 86_400_000L

// ---------------------------------------------------------------- Summary

/** P0-4 — says where the targets come from, and opens the body-profile sheet. */
@Composable
internal fun TargetsSourceRow(hasBodyProfile: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonSmall)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(if (hasBodyProfile) R.string.nutrition_targets_personal else R.string.nutrition_targets_default),
            style = HrType.bodyXS,
            color = HrColors.TextLow,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(if (hasBodyProfile) R.string.nutrition_targets_edit else R.string.nutrition_targets_personalise),
            style = HrType.labelXS,
            color = HrColors.Accent,
        )
    }
}

private val SummaryCardShape = RoundedCornerShape(20.dp)

/** Above this font scale the summary card stacks the ring over the macro bars. */
private const val STACK_FONT_SCALE = 1.5f

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SummaryCard(totals: NutritionTotals, targets: NutritionTargets, mode: KcalRingMode) {
    val status = KcalStatus.of(totals, targets, mode)
    // W2-J — no red here: going over is information, and in surplus mode it is the goal.
    val neutral = status is KcalStatus.Over
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SummaryCardShape)
            .background(Brush.linearGradient(listOf(HrColors.GradientCardStart, HrColors.GradientCardEnd), start = Offset(0f, 0f)))
            .border(1.dp, HrColors.BorderGradient, SummaryCardShape)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // W3-B — at large font scales the macro labels need the full card width: the ring goes on
        // top and the bars below it instead of squeezing beside it.
        val stacked = LocalDensity.current.fontScale > STACK_FONT_SCALE
        val macros: @Composable (Modifier) -> Unit = { mod ->
            Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                MacroBar(
                    label = stringResource(R.string.nutrition_macro_protein),
                    value = stringResource(R.string.nutrition_macro_value, totals.proteinG, targets.proteinG),
                    percent = totals.proteinPercent(targets),
                    color = HrColors.Accent,
                )
                MacroBar(
                    label = stringResource(R.string.nutrition_macro_carb),
                    value = stringResource(R.string.nutrition_macro_value, totals.carbG, targets.carbG),
                    percent = totals.carbPercent(targets),
                    color = HrColors.MacroCarb,
                )
                MacroBar(
                    label = stringResource(R.string.nutrition_macro_fat),
                    value = stringResource(R.string.nutrition_macro_value, totals.fatG, targets.fatG),
                    percent = totals.fatPercent(targets),
                    color = HrColors.MacroFat,
                )
            }
        }
        if (stacked) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                KcalRing(kcal = totals.kcal, percent = totals.kcalPercent(targets))
                macros(Modifier.fillMaxWidth())
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                KcalRing(kcal = totals.kcal, percent = totals.kcalPercent(targets))
                macros(Modifier.weight(1f))
            }
        }
        // FlowRow: at large font scales the two halves stack instead of colliding.
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .clip(HrShapes.ButtonSmall)
                .background(if (neutral) HrColors.SurfaceInput else HrColors.SurfaceAccent)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = when (status) {
                    is KcalStatus.Remaining -> stringResource(R.string.food_log_remaining, formatVi(status.kcal))
                    is KcalStatus.Over -> stringResource(R.string.food_log_over, formatVi(status.kcal))
                    is KcalStatus.Short -> stringResource(R.string.w2j_ring_short, formatVi(status.kcal))
                    is KcalStatus.Reached -> if (status.extraKcal > 0) {
                        stringResource(R.string.w2j_ring_reached_extra, formatVi(status.extraKcal))
                    } else {
                        stringResource(R.string.w2j_ring_reached)
                    }
                },
                style = HrType.labelM,
                color = if (neutral) HrColors.TextHi else HrColors.Accent,
            )
            Text(
                text = stringResource(R.string.food_log_eaten_of, formatVi(totals.kcal), formatVi(targets.kcal)),
                style = HrType.bodyXS,
                color = HrColors.TextLow,
            )
        }
    }
}

@Composable
private fun KcalRing(kcal: Int, percent: Int) {
    val reducedMotion = rememberReducedMotion()
    val animatedPercent = remember { Animatable(0f) }
    LaunchedEffect(percent, reducedMotion) {
        animatedPercent.animateTo(
            percent.toFloat(),
            Motion.tweenOrSnap(Motion.Duration.ExtraLong2, Motion.Easing.EmphasizedDecelerate, reduced = reducedMotion),
        )
    }
    val track = HrColors.Border
    val arc = HrColors.Accent
    Box(modifier = Modifier.size(104.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 11.dp.toPx()
            val inset = strokeWidth / 2f
            val arcTopLeft = Offset(inset, inset)
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            drawArc(color = track, startAngle = -90f, sweepAngle = 360f, useCenter = false, topLeft = arcTopLeft, size = arcSize, style = Stroke(strokeWidth))
            val sweepAngle = 360f * (animatedPercent.value / 100f)
            if (sweepAngle > 0f) {
                drawIntoCanvas { canvas ->
                    val glowPaint = FrameworkPaint().apply {
                        isAntiAlias = true
                        style = FrameworkPaint.Style.STROKE
                        this.strokeWidth = strokeWidth * 2.2f
                        color = arc.copy(alpha = 0.35f).toArgb()
                        maskFilter = BlurMaskFilter(strokeWidth, BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.nativeCanvas.drawArc(inset, inset, size.width - inset, size.height - inset, -90f, sweepAngle, false, glowPaint)
                }
                drawArc(color = arc, startAngle = -90f, sweepAngle = sweepAngle, useCenter = false, topLeft = arcTopLeft, size = arcSize, style = Stroke(strokeWidth))
            }
        }
        // The goal itself is spelled out in the row under the ring ("Đã ăn x / y"), so the centre
        // only carries the eaten figure — it has to fit an 82dp hole even at large font scales.
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 16.dp),
        ) {
            HrAutoShrinkText(
                text = formatVi(kcal),
                maxFontSize = HrType.titleL.fontSize,
                minFontSize = HrType.labelM.fontSize,
                color = HrColors.TextHi,
                fontFamily = HrType.titleL.fontFamily,
                fontWeight = HrType.titleL.fontWeight,
            )
            Text(text = stringResource(R.string.food_log_kcal_unit), style = HrType.caption, color = HrColors.TextLow, maxLines = 1)
        }
    }
}

@Composable
private fun MacroBar(label: String, value: String, percent: Int, color: Color) {
    val reducedMotion = rememberReducedMotion()
    val animatedPercent = remember { Animatable(0f) }
    LaunchedEffect(percent, reducedMotion) {
        animatedPercent.animateTo(
            percent.toFloat(),
            Motion.tweenOrSnap(Motion.Duration.ExtraLong1, Motion.Easing.EmphasizedDecelerate, reduced = reducedMotion),
        )
    }
    Column(modifier = Modifier.semantics(mergeDescendants = true) { }) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = label, style = HrType.bodyXS, color = HrColors.TextMid, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(text = value, style = HrType.caption, color = HrColors.TextLow, maxLines = 1, softWrap = false)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 3.dp)
                .height(5.dp)
                .clip(PillShape)
                .background(HrColors.Border),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((animatedPercent.value / 100f).coerceIn(0f, 1f))
                    .height(5.dp)
                    .clip(PillShape)
                    .background(color),
            )
        }
    }
}

@Composable
internal fun QuickAddButton(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = HrDimens.CtaHeight)
            .pressScale(onClick = onClick)
            .testTag(TestTags.NUTRITION_QUICK_ADD)
            .clip(HrShapes.ButtonCta)
            .background(HrColors.AccentFill)
            .semantics(mergeDescendants = true) { }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(HrColors.OnAccent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(FitVietIcons.Plus, contentDescription = null, tint = HrColors.OnAccent, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = stringResource(R.string.food_log_quick_add), style = HrType.button, color = HrColors.OnAccent)
            Text(
                text = stringResource(R.string.food_log_quick_add_sub),
                style = HrType.bodyXS,
                color = HrColors.OnAccent.copy(alpha = 0.75f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(FitVietIcons.Search, contentDescription = null, tint = HrColors.OnAccent, modifier = Modifier.size(20.dp))
    }
}

// ---------------------------------------------------------------- Slots

@Composable
internal fun SlotCard(
    group: MealSlotGroup,
    previous: PreviousSlotSummary?,
    foodUnits: Map<Long, String>,
    sizedFoods: Set<Long>,
    onAdd: () -> Unit,
    onRepeat: () -> Unit,
    onOpenEntry: (MealEntity) -> Unit,
    onDeleteEntry: (MealEntity) -> Unit,
) {
    val slotLabel = stringResource(group.slot.labelRes())
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .animateContentSize()
            .padding(vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).semantics(mergeDescendants = true) { heading() }) {
                Text(text = slotLabel, style = HrType.titleS, color = HrColors.TextHi)
                if (group.entries.isNotEmpty()) {
                    Text(
                        text = pluralStringResource(R.plurals.w3b_slot_summary, group.entries.size, formatVi(group.totals.kcal), group.entries.size),
                        style = HrType.caption,
                        color = HrColors.TextLow,
                    )
                }
            }
            FoodLogIconButton(
                icon = FitVietIcons.Plus,
                contentDescription = stringResource(R.string.food_log_add_to_slot_cd, slotLabel.lowercase()),
                onClick = onAdd,
                tint = HrColors.Accent,
            )
        }
        if (group.entries.isEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (previous != null && previous.count > 0) {
                    // The chip already says the slot is empty; it is the one useful action here.
                    RepeatChip(summary = previous, onClick = onRepeat)
                } else {
                    Text(
                        text = stringResource(R.string.food_log_slot_empty),
                        style = HrType.bodyS,
                        color = HrColors.TextFaint,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
            group.entries.forEach { meal ->
                key(meal.id) {
                    EntryRow(
                        meal = meal,
                        unit = meal.foodId?.let { foodUnits[it] },
                        sized = meal.foodId != null && meal.foodId in sizedFoods,
                        onOpen = { onOpenEntry(meal) },
                        onDelete = { onDeleteEntry(meal) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RepeatChip(summary: PreviousSlotSummary, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(PillShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .clip(PillShape)
                .background(HrColors.SurfaceAccent)
                .border(1.dp, HrColors.BorderAccentDim, PillShape)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(FitVietIcons.Repeat, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(15.dp))
            Text(
                text = pluralStringResource(R.plurals.w3b_repeat_chip, summary.count, summary.count, formatVi(summary.kcal)),
                style = HrType.labelXS,
                color = HrColors.Accent,
                maxLines = 2,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EntryRow(meal: MealEntity, unit: String?, sized: Boolean, onOpen: () -> Unit, onDelete: () -> Unit) {
    val haptics = rememberHrHaptics()
    val currentOnDelete by rememberUpdatedState(onDelete)
    // The row leaves the list once the entry is deleted (and comes back as a new row on undo), so the
    // dismissed state never needs resetting here.
    val dismissState = rememberSwipeToDismissBoxState(positionalThreshold = { distance -> distance * 0.4f })
    val portion = entryPortionLabel(meal, unit, sized)
    val deleteLabel = stringResource(R.string.food_log_swipe_delete)
    val rowCd = stringResource(R.string.food_log_entry_cd, meal.nameVi, portion, formatVi(meal.kcal))
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        onDismiss = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                haptics.perform(HapticEvent.Confirm)
                currentOnDelete()
            }
        },
        backgroundContent = {
            // The red wash and the bin grow with the swipe, so the gesture reads before it commits.
            val progress = if (dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart) dismissState.progress else 0f
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(HrColors.DangerSurface.copy(alpha = 0.35f + 0.65f * progress.coerceIn(0f, 1f)))
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = deleteLabel, style = HrType.labelS, color = HrColors.Danger)
                Icon(
                    FitVietIcons.Trash,
                    contentDescription = null,
                    tint = HrColors.Danger,
                    modifier = Modifier.padding(start = 8.dp).size((18 + 4 * progress.coerceIn(0f, 1f)).dp),
                )
            }
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(HrColors.Surface)
                .combinedClickable(
                    role = Role.Button,
                    onClick = onOpen,
                    onLongClick = {
                        haptics.perform(HapticEvent.LongPress)
                        onOpen()
                    },
                )
                .semantics(mergeDescendants = true) {
                    contentDescription = rowCd
                    customActions = listOf(CustomAccessibilityAction(deleteLabel) { onDelete(); true })
                }
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = meal.nameVi, style = HrType.labelL, color = HrColors.TextHi, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    text = stringResource(R.string.w3b_entry_meta, portion, macrosShort(meal.proteinG, meal.carbG, meal.fatG)),
                    style = HrType.caption,
                    color = HrColors.TextLow,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(text = stringResource(R.string.nutrition_meal_kcal, formatVi(meal.kcal)), style = HrType.labelS, color = HrColors.TextMid, maxLines = 1, softWrap = false)
        }
    }
}

/**
 * r2-browse-groups — the two ways to browse food from the day view: the food library by group
 * ("Thực phẩm & món Việt") and recipes with menus ("Món & thực đơn mẫu"). Side by side, stacked
 * when the text is scaled up.
 */
@Composable
internal fun NutritionBrowseLinks(onOpenFoods: () -> Unit, onOpenRecipes: () -> Unit) {
    val stacked = LocalDensity.current.fontScale > 1.3f
    val foods: @Composable (Modifier) -> Unit = { m ->
        BrowseLinkCard(FitVietIcons.FoodRice, R.string.foods_entry_title, R.string.foods_entry_subtitle, onOpenFoods, m)
    }
    val recipes: @Composable (Modifier) -> Unit = { m ->
        BrowseLinkCard(FitVietIcons.Template, R.string.recipes_entry_title, R.string.recipes_entry_subtitle, onOpenRecipes, m)
    }
    if (stacked) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            foods(Modifier.fillMaxWidth())
            recipes(Modifier.fillMaxWidth())
        }
    } else {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            foods(Modifier.weight(1f).fillMaxHeight())
            recipes(Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun BrowseLinkCard(icon: ImageVector, title: Int, subtitle: Int, onClick: () -> Unit, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { }
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(40.dp).clip(HrShapes.ButtonSmall).background(HrColors.SurfaceAccent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.weight(1f))
            Icon(FitVietIcons.ChevronRight, contentDescription = null, tint = HrColors.TextFaint, modifier = Modifier.size(18.dp))
        }
        Text(text = stringResource(title), style = HrType.labelL, color = HrColors.TextHi, modifier = Modifier.padding(top = 6.dp))
        Text(text = stringResource(subtitle), style = HrType.bodyXS, color = HrColors.TextLow)
    }
}
