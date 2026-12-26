package com.fitviet.app.ui.workout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.domain.DoubleProgression
import com.fitviet.app.domain.PlateCalculator
import com.fitviet.app.domain.RowLabel
import com.fitviet.app.domain.SetRows
import com.fitviet.app.domain.SetType
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.ui.common.HrMessageKind
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.domain.WarmupCalculator
import com.fitviet.app.domain.WorkoutSessionSource
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.exercise.ExerciseMediaBox
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.common.TestTags
import androidx.compose.ui.platform.testTag

private val SetColumnWidth = 40.dp
private val CheckColumnWidth = 48.dp
private val RowMinHeight = 48.dp

/** Callbacks the set-table player raises for things that open sheets owned by [WorkoutScreen]. */
internal class PlayerActions(
    val onOpenExerciseList: () -> Unit,
    val onAddExercise: () -> Unit,
    val onReplaceExercise: (blockIndex: Int) -> Unit,
    val onOpenPlates: (weightKg: Double) -> Unit,
    val onEditSet: (setIndex: Int) -> Unit,
    /** W2-G — the set's sheet (type, RPE, note), opened from its badge. */
    val onOpenSet: (setIndex: Int) -> Unit = {},
)

/**
 * P1-1 — the set-table player for a straight block (plan §4.1): a compact exercise card with the
 * "Lần trước → hôm nay" suggestion, a table of every set (previous session's value, kg, reps, ✓),
 * the active row expanded with steppers, and one thumb-zone CTA. During a rest the table stays and
 * a sticky rest bar replaces the CTA, so sets can still be edited while resting.
 */
@Composable
internal fun SetTablePlayer(
    uiState: WorkoutUiState,
    viewModel: WorkoutViewModel,
    barKg: Double,
    actions: PlayerActions,
    restHint: @Composable () -> Unit,
    rpeEnabled: Boolean = false,
) {
    val block = uiState.currentStraight
    if (block == null) {
        EmptySessionContent(isBackdated = uiState.isBackdated, onAddExercise = actions.onAddExercise)
        return
    }
    val view = LocalView.current
    val logged = uiState.loggedSetsThisExercise
    val previous = uiState.previousSets[block.exercise.id].orEmpty()
    val previousWorking = previous.filter { it.type.countsTowardRecords }
    val messenger = LocalHrMessenger.current
    val haptics = rememberHrHaptics()
    val listState = rememberLazyListState()
    val isResting = uiState.phase == WorkoutPhase.StraightRest
    val nextBlockIndex = nextUnfinishedIndexFor(uiState)

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "exercise-${block.exerciseOrder}") {
                val progression = progressionFor(previous, block, logged.size)
                ExerciseFocusCard(
                    exercise = block.exercise,
                    suggestion = suggestionLine(previousWorking, block),
                    canReplace = logged.isEmpty(),
                    onReplace = { actions.onReplaceExercise(uiState.currentBlockIndex) },
                    onOpenList = actions.onOpenExerciseList,
                    progression = progression,
                    onApplyProgression = progression?.let { hint ->
                        {
                            haptics.perform(HapticEvent.Confirm)
                            viewModel.applyProgression(hint.suggestedKg)
                            messenger.show(R.string.w2g_progression_applied, formatSetWeight(hint.suggestedKg), kind = HrMessageKind.Success)
                        }
                    },
                )
            }
            val firstWorking = block.plannedSets.firstOrNull { !it.isWarmup }
            val showWarmupChip = logged.isEmpty() && !block.hasWarmups && firstWorking != null &&
                uiState.phase == WorkoutPhase.StraightLog &&
                WarmupCalculator.shouldSuggest(block.exercise.movementType, block.exercise.equipment, uiState.editableWeightKg) &&
                isFirstHeavyCompound(uiState)
            if (showWarmupChip) {
                item(key = "warmup") {
                    WarmupSuggestion(
                        workingKg = uiState.editableWeightKg,
                        barKg = barKg,
                        onAdd = { viewModel.addWarmupSets(barKg) },
                    )
                }
            }
            item(key = "table-header") { SetTableHeader() }
            val rowTypes = block.plannedSets.mapIndexed { i, row -> logged.getOrNull(i)?.type ?: row.type }
            val rowLabels = SetRows.labels(rowTypes)
            itemsIndexed(block.plannedSets, key = { index, _ -> "row-${block.exerciseOrder}-$index" }) { index, planned ->
                val label = rowLabels[index]
                val previousForRow = SetRows.matchPrevious(rowTypes, index, previous) { it.type }
                val loggedSet = logged.getOrNull(index)
                val openSet = { actions.onOpenSet(index) }
                when {
                    loggedSet != null -> DoneSetRow(
                        label = label,
                        isWarmup = loggedSet.isWarmup,
                        previous = previousForRow,
                        weightKg = loggedSet.weightKg,
                        reps = loggedSet.reps,
                        rpe = loggedSet.rpe,
                        hasNote = !loggedSet.note.isNullOrBlank(),
                        onClick = { actions.onEditSet(index) },
                        onOpenSet = openSet,
                        index = index,
                        modifier = Modifier.testTag(TestTags.doneSetRow(index)),
                    )
                    index == uiState.currentSetIndex -> ActiveSetRow(
                        label = label,
                        isWarmup = planned.isWarmup,
                        onOpenSet = openSet,
                        index = index,
                        rpeEnabled = rpeEnabled && !planned.isWarmup,
                        rpe = uiState.editableRpe,
                        onRpeChange = viewModel::setEditableRpe,
                        previous = previousForRow,
                        weightKg = uiState.editableWeightKg,
                        reps = uiState.editableReps,
                        showPlates = PlateCalculator.isPlateLoaded(block.exercise.equipment),
                        canRemove = logged.isNotEmpty() || block.plannedSets.size > 1,
                        onAdjustWeight = viewModel::adjustEditableWeight,
                        onAdjustReps = viewModel::adjustEditableReps,
                        onSetWeight = viewModel::setEditableWeight,
                        onSetReps = viewModel::setEditableReps,
                        onComplete = {
                            performSetHaptic(view)
                            viewModel.completeCurrentSet()
                        },
                        onOpenPlates = { actions.onOpenPlates(uiState.editableWeightKg) },
                        onRemove = { viewModel.removeSet(index) },
                    )
                    else -> PendingSetRow(
                        label = label,
                        isWarmup = planned.isWarmup,
                        onOpenSet = openSet,
                        index = index,
                        previous = previousForRow,
                        weightKg = planned.weightKg,
                        reps = planned.reps,
                        canRemove = logged.isNotEmpty() || block.plannedSets.size > 1,
                        onRemove = { viewModel.removeSet(index) },
                    )
                }
            }
            item(key = "table-actions") {
                val lastLogged = logged.lastOrNull()
                TableActions(
                    onAddSet = viewModel::addSet,
                    showPlates = PlateCalculator.isPlateLoaded(block.exercise.equipment),
                    onOpenPlates = { actions.onOpenPlates(uiState.editableWeightKg) },
                    // A drop continues the set just done: offered right after a working or drop set.
                    onAddDrop = if (lastLogged != null && !lastLogged.isWarmup) {
                        {
                            haptics.perform(HapticEvent.Confirm)
                            viewModel.addDropSet()
                        }
                    } else {
                        null
                    },
                )
            }
            if (nextBlockIndex != null) {
                val nextBlock = uiState.blocks[nextBlockIndex]
                item(key = "up-next") {
                    UpNextRow(label = exerciseLabelFor(nextBlock), onClick = { viewModel.jumpToBlock(nextBlockIndex) })
                }
            }
            item(key = "notes") { SessionNotesField(notes = uiState.notes, onNotesChange = viewModel::updateNotes) }
            item(key = "bottom-space") { Spacer(modifier = Modifier.height(8.dp)) }
        }

        // Keep the active row in view as the user moves down the table (rows start after the
        // exercise card, the optional warm-up chip and the header).
        LaunchedEffect(uiState.currentBlockIndex, uiState.currentSetIndex) {
            val total = listState.layoutInfo.totalItemsCount
            if (uiState.currentSetIndex > 1 && total > 0) {
                listState.animateScrollToItem((1 + uiState.currentSetIndex).coerceAtMost(total - 1))
            }
        }

        Column(modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 12.dp)) {
            if (isResting) {
                RestBar(
                    secondsRemaining = uiState.restSecondsRemaining,
                    totalSeconds = uiState.restTotalSeconds.coerceAtLeast(1),
                    nextLabel = restNextLabel(uiState),
                    onSubtract = viewModel::subtractRest,
                    onAdd = viewModel::addRest,
                    onSkip = viewModel::skipRest,
                    onDropSet = logged.lastOrNull()?.takeIf { !it.isWarmup }?.let {
                        {
                            haptics.perform(HapticEvent.Confirm)
                            viewModel.addDropSet()
                        }
                    },
                )
                restHint()
            } else {
                PlayerCta(uiState = uiState, nextBlockIndex = nextBlockIndex, viewModel = viewModel, onAddExercise = actions.onAddExercise)
            }
        }
    }
}

/** The bottom CTA for the non-rest state. */
@Composable
private fun PlayerCta(uiState: WorkoutUiState, nextBlockIndex: Int?, viewModel: WorkoutViewModel, onAddExercise: () -> Unit) {
    val view = LocalView.current
    val block = uiState.currentStraight ?: return
    val planned = block.plannedSets.getOrNull(uiState.currentSetIndex)
    if (planned != null) {
        val workingNumber = workingNumberAt(block, uiState.currentSetIndex)
        val isLastRow = uiState.currentSetIndex >= block.plannedSets.lastIndex
        val isSessionFinal = isLastRow && nextBlockIndex == null && uiState.sessionSource == WorkoutSessionSource.PLAN
        HrPrimaryActionButton(
            text = when {
                planned.isWarmup -> stringResource(R.string.wp_complete_warmup)
                planned.type == SetType.DROP -> stringResource(R.string.w2g_complete_drop)
                isSessionFinal -> stringResource(R.string.workout_complete_set_session_final)
                isLastRow && nextBlockIndex != null -> stringResource(R.string.workout_complete_set_last_of_exercise, workingNumber)
                else -> stringResource(R.string.workout_complete_set, workingNumber)
            },
            onClick = {
                performSetHaptic(view)
                viewModel.completeCurrentSet()
            },
            modifier = Modifier.testTag(TestTags.WORKOUT_PRIMARY),
        )
    } else if (nextBlockIndex != null) {
        HrPrimaryActionButton(
            text = stringResource(R.string.workout_next_exercise, exerciseLabelFor(uiState.blocks[nextBlockIndex])),
            onClick = viewModel::goToNextExercise,
            modifier = Modifier.testTag(TestTags.WORKOUT_PRIMARY),
        )
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HrSecondaryActionButton(
                text = stringResource(R.string.wp_add_exercise),
                icon = FitVietIcons.Plus,
                onClick = onAddExercise,
                modifier = Modifier.weight(1f),
            )
            HrPrimaryActionButton(
                text = stringResource(R.string.wp_finish_session),
                onClick = viewModel::finishSessionNow,
                modifier = Modifier.weight(1f).testTag(TestTags.WORKOUT_FINISH),
            )
        }
    }
}

/** The first block whose exercise is a heavy compound gets the warm-up suggestion — later lifts
 * are already warm. */
private fun isFirstHeavyCompound(uiState: WorkoutUiState): Boolean {
    val firstIndex = uiState.blocks.indexOfFirst { block ->
        val plan = (block as? WorkoutBlockPlan.Straight)?.plan ?: return@indexOfFirst false
        val weight = plan.plannedSets.firstOrNull { !it.isWarmup }?.weightKg ?: 0.0
        WarmupCalculator.shouldSuggest(plan.exercise.movementType, plan.exercise.equipment, weight)
    }
    return firstIndex == -1 || firstIndex == uiState.currentBlockIndex
}

internal fun nextUnfinishedIndexFor(state: WorkoutUiState): Int? {
    val size = state.blocks.size
    for (step in 1 until size) {
        val index = (state.currentBlockIndex + step) % size
        if (!state.isBlockDone(state.blocks[index])) return index
    }
    return null
}

/** The working-set number row [index] shows (a drop shows its top set's). */
private fun workingNumberAt(block: StraightBlockPlan, index: Int): Int =
    when (val label = SetRows.labels(block.plannedSets.map { it.type }).getOrNull(index)) {
        is RowLabel.Working -> label.number
        is RowLabel.Drop -> label.parentNumber
        is RowLabel.Warmup, null -> block.plannedSets.take(index + 1).count { it.type.isNumberedWorkingSet }.coerceAtLeast(1)
    }

/**
 * W2-G — the double-progression hint for [block]: last session hit the top of the rep range on
 * every working set and today's next working row is not already heavier. Null otherwise, and once
 * a working set was logged today (the moment to decide is before starting).
 */
private fun progressionFor(previous: List<PlannedSet>, block: StraightBlockPlan, loggedCount: Int): DoubleProgression.Suggestion? {
    if (loggedCount > 0 && block.plannedSets.take(loggedCount).any { it.type.countsTowardRecords }) return null
    val hint = DoubleProgression.suggest(previous.map { Triple(it.weightKg, it.reps, it.type) }, block.repsMax) ?: return null
    val today = block.plannedSets.drop(loggedCount).firstOrNull { it.type.countsTowardRecords } ?: return null
    return hint.takeIf { today.weightKg < it.suggestedKg }
}

/** "Lần trước 60 × 8 → hôm nay 62,5 × 8" — null without history. */
@Composable
private fun suggestionLine(previousWorking: List<PlannedSet>, block: StraightBlockPlan): String? {
    val last = previousWorking.maxByOrNull { it.weightKg } ?: return null
    val today = block.plannedSets.firstOrNull { !it.isWarmup } ?: return null
    return stringResource(
        R.string.wp_suggestion_line,
        formatSetWeight(last.weightKg),
        last.reps,
        formatSetWeight(today.weightKg),
        today.reps,
    )
}

@Composable
internal fun restNextLabel(uiState: WorkoutUiState): String {
    val pendingBlock = uiState.pendingNextBlockIndex?.let { uiState.blocks.getOrNull(it) }
    if (pendingBlock != null) {
        return when (pendingBlock) {
            is WorkoutBlockPlan.Straight -> {
                val first = pendingBlock.plan.plannedSets.firstOrNull() ?: return pendingBlock.plan.exercise.nameVi
                stringResource(R.string.workout_rest_next_exercise, pendingBlock.plan.exercise.nameVi, formatSetWeight(first.weightKg), first.reps)
            }
            is WorkoutBlockPlan.Superset -> stringResource(R.string.workout_next_exercise, exerciseLabelFor(pendingBlock))
        }
    }
    val block = uiState.currentStraight ?: return ""
    if (uiState.currentSetIndex >= block.plannedSets.size) return stringResource(R.string.wp_rest_all_done)
    val workingNumber = workingNumberAt(block, uiState.currentSetIndex)
    return stringResource(R.string.workout_rest_next, workingNumber, formatSetWeight(uiState.editableWeightKg), uiState.editableReps)
}

// ---- Exercise card ----

@Composable
private fun ExerciseFocusCard(
    exercise: ExerciseEntity,
    suggestion: String?,
    canReplace: Boolean,
    onReplace: () -> Unit,
    onOpenList: () -> Unit,
    progression: DoubleProgression.Suggestion? = null,
    onApplyProgression: (() -> Unit)? = null,
) {
    var expanded by rememberSaveable(exercise.id) { mutableStateOf(false) }
    val expandLabel = stringResource(if (expanded) R.string.wp_media_collapse else R.string.wp_media_expand)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClickLabel = expandLabel) { expanded = !expanded }
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedVisibility(visible = !expanded, enter = fadeIn(), exit = fadeOut()) {
                Box(modifier = Modifier.size(56.dp).clip(HrShapes.CardSmall)) {
                    ExerciseMediaBox(exercise = exercise, height = 56.dp)
                }
            }
            Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(text = exercise.nameVi, style = HrType.titleM, color = HrColors.TextHi, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(text = exercise.nameEn, style = HrType.caption, color = HrColors.TextFaint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (suggestion != null) {
                    Text(
                        text = suggestion,
                        style = HrType.labelXS,
                        color = HrColors.Accent,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            Icon(
                imageVector = if (expanded) FitVietIcons.ChevronUp else FitVietIcons.ChevronDown,
                contentDescription = null,
                tint = HrColors.TextLow,
                modifier = Modifier.size(20.dp),
            )
            ExerciseMenu(canReplace = canReplace, onReplace = onReplace, onOpenList = onOpenList)
        }
        AnimatedVisibility(visible = expanded, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Box(modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp)) {
                ExerciseMediaBox(exercise = exercise, height = 180.dp)
            }
        }
        AnimatedVisibility(
            visible = progression != null && onApplyProgression != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            val hint = progression ?: return@AnimatedVisibility
            ProgressionHint(hint = hint, onApply = { onApplyProgression?.invoke() })
        }
    }
}

/** "Lần trước đủ 10 rep mọi set. Lên 62,5 kg?" with a one-tap "Lên tạ". */
@Composable
private fun ProgressionHint(hint: DoubleProgression.Suggestion, onApply: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
            .clip(HrShapes.CardSmall)
            .background(HrColors.SurfaceAccent)
            .border(1.dp, HrColors.BorderAccentDim, HrShapes.CardSmall)
            .padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(FitVietIcons.ScaleUp, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(20.dp))
        Text(
            text = pluralStringResource(R.plurals.w2g_progression_line, hint.repsMax, hint.repsMax, formatSetWeight(hint.suggestedKg)),
            style = HrType.bodyS,
            color = HrColors.TextHi,
            modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
        )
        Box(
            modifier = Modifier
                .heightIn(min = Dimens.MinTouchTarget)
                .clip(HrShapes.ButtonSmall)
                .pressScale(onClick = onApply)
                .testTag(TestTags.PROGRESSION_APPLY)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .clip(HrShapes.ButtonSmall)
                    .background(HrColors.AccentFill)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(stringResource(R.string.w2g_progression_apply), style = HrType.labelS, color = HrColors.OnAccent)
            }
        }
    }
}

@Composable
private fun ExerciseMenu(canReplace: Boolean, onReplace: () -> Unit, onOpenList: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconTapTarget(icon = FitVietIcons.More, description = stringResource(R.string.wp_exercise_menu_a11y), onClick = { open = true })
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = HrColors.SurfaceRaised) {
            if (canReplace) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.wp_replace_exercise), style = HrType.labelM, color = HrColors.TextHi) },
                    leadingIcon = { Icon(FitVietIcons.Swap, contentDescription = null, tint = HrColors.Accent) },
                    onClick = { open = false; onReplace() },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.wp_open_exercise_list), style = HrType.labelM, color = HrColors.TextHi) },
                leadingIcon = { Icon(FitVietIcons.List, contentDescription = null, tint = HrColors.Accent) },
                onClick = { open = false; onOpenList() },
            )
        }
    }
}

@Composable
private fun WarmupSuggestion(workingKg: Double, barKg: Double, onAdd: () -> Unit) {
    val ramp = WarmupCalculator.ramp(workingKg, barKg)
    if (ramp.isEmpty()) return
    val summary = ramp.joinToString("  ·  ") { "${formatSetWeight(it.weightKg)}×${it.reps}" }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardSmall)
            .background(HrColors.SurfaceAccent)
            .border(1.dp, HrColors.BorderAccentDim, HrShapes.CardSmall)
            .clickable(role = Role.Button, onClick = onAdd)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(FitVietIcons.WarmUp, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(text = pluralStringResource(R.plurals.wp_warmup_suggestion_title, ramp.size, ramp.size), style = HrType.labelM, color = HrColors.TextHi)
            Text(text = summary, style = HrType.bodyXS, color = HrColors.TextLow)
        }
        Text(text = stringResource(R.string.wp_add_short), style = HrType.labelS, color = HrColors.Accent)
    }
}

// ---- Table ----

@Composable
private fun SetTableHeader() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp).clearAndSetSemantics { },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.wp_col_set), style = HrType.overline, color = HrColors.TextFaint, modifier = Modifier.width(SetColumnWidth))
        Text(stringResource(R.string.wp_col_previous), style = HrType.overline, color = HrColors.TextFaint, modifier = Modifier.weight(1.3f))
        Text(stringResource(R.string.workout_stepper_kg_label), style = HrType.overline, color = HrColors.TextFaint, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
        Text(stringResource(R.string.workout_stepper_reps_label), style = HrType.overline, color = HrColors.TextFaint, textAlign = TextAlign.Center, modifier = Modifier.weight(0.9f))
        Box(modifier = Modifier.width(CheckColumnWidth), contentAlignment = Alignment.Center) {
            Icon(FitVietIcons.Check, contentDescription = null, tint = HrColors.TextFaint, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun previousText(previous: PlannedSet?): String =
    previous?.let { stringResource(R.string.wp_previous_value, formatSetWeight(it.weightKg), it.reps) } ?: "—"

@Composable
private fun DoneSetRow(
    label: RowLabel,
    isWarmup: Boolean,
    previous: PlannedSet?,
    weightKg: Double,
    reps: Int,
    rpe: Double?,
    hasNote: Boolean,
    onClick: () -> Unit,
    onOpenSet: () -> Unit,
    index: Int,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotion()
    var appeared by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) { appeared = true }
    val checkScale by animateFloatAsState(if (appeared) 1f else 0.6f, spring(dampingRatio = 0.45f, stiffness = 500f), label = "check")
    val spoken = spokenLabel(label)
    val rpeSpoken = rpe?.let { stringResource(R.string.w2g_rpe_chip_a11y, formatSetWeight(it)) }
    val noteSpoken = if (hasNote) stringResource(R.string.w2g_has_note_a11y) else null
    val a11y = listOfNotNull(stringResource(R.string.wp_done_row_a11y, spoken, formatSetWeight(weightKg), reps), rpeSpoken, noteSpoken).joinToString(", ")
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = RowMinHeight)
            .clip(HrShapes.CardSmall)
            .background(HrColors.SurfaceAccent.copy(alpha = if (isWarmup) 0.5f else 1f))
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.wp_edit_set_a11y), onClick = onClick)
            .semantics { contentDescription = a11y }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SetBadge(label = label, emphasized = false, onClick = onOpenSet, index = index, modifier = Modifier.width(SetColumnWidth))
        Text(previousText(previous), style = HrType.bodyS, color = HrColors.TextFaint, modifier = Modifier.weight(1.3f).clearAndSetSemantics { })
        Text(formatSetWeight(weightKg), style = HrType.titleS.tabularNums(), color = HrColors.TextHi, textAlign = TextAlign.Center, modifier = Modifier.weight(1f).clearAndSetSemantics { })
        Column(modifier = Modifier.weight(0.9f).clearAndSetSemantics { }, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(reps.toString(), style = HrType.titleS.tabularNums(), color = HrColors.TextHi, textAlign = TextAlign.Center)
            SetExtrasLine(rpe = rpe, hasNote = hasNote)
        }
        Box(modifier = Modifier.width(CheckColumnWidth), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier.size(30.dp).scale(checkScale).clip(CircleShape).background(HrColors.AccentFill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(FitVietIcons.Check, contentDescription = null, tint = HrColors.OnAccent, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun PendingSetRow(
    label: RowLabel,
    isWarmup: Boolean,
    onOpenSet: () -> Unit,
    index: Int,
    previous: PlannedSet?,
    weightKg: Double,
    reps: Int,
    canRemove: Boolean,
    onRemove: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = RowMinHeight)
                .clip(HrShapes.CardSmall)
                .border(1.dp, HrColors.BorderSoft, HrShapes.CardSmall)
                .clickable(enabled = canRemove, role = Role.Button, onClickLabel = stringResource(R.string.wp_set_options_a11y)) { menuOpen = true }
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SetBadge(label = label, emphasized = false, onClick = onOpenSet, index = index, modifier = Modifier.width(SetColumnWidth))
            Text(previousText(previous), style = HrType.bodyS, color = HrColors.TextFaint, modifier = Modifier.weight(1.3f))
            Text(formatSetWeight(weightKg), style = HrType.bodyM.tabularNums(), color = HrColors.TextLow, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            Text(reps.toString(), style = HrType.bodyM.tabularNums(), color = HrColors.TextLow, textAlign = TextAlign.Center, modifier = Modifier.weight(0.9f))
            Box(modifier = Modifier.width(CheckColumnWidth), contentAlignment = Alignment.Center) {
                Box(modifier = Modifier.size(26.dp).border(1.5.dp, HrColors.BorderSoft, CircleShape))
            }
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, containerColor = HrColors.SurfaceRaised) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.wp_remove_set), style = HrType.labelM, color = HrColors.Danger) },
                leadingIcon = { Icon(FitVietIcons.Trash, contentDescription = null, tint = HrColors.Danger) },
                onClick = { menuOpen = false; onRemove() },
            )
        }
    }
}

@Composable
private fun ActiveSetRow(
    label: RowLabel,
    isWarmup: Boolean,
    onOpenSet: () -> Unit,
    index: Int,
    rpeEnabled: Boolean,
    rpe: Double?,
    onRpeChange: (Double?) -> Unit,
    previous: PlannedSet?,
    weightKg: Double,
    reps: Int,
    showPlates: Boolean,
    canRemove: Boolean,
    onAdjustWeight: (Double) -> Unit,
    onAdjustReps: (Int) -> Unit,
    onSetWeight: (Double) -> Unit,
    onSetReps: (Int) -> Unit,
    onComplete: () -> Unit,
    onOpenPlates: () -> Unit,
    onRemove: () -> Unit,
) {
    val border by animateColorAsState(HrColors.Accent, label = "activeBorder")
    val completeLabel = stringResource(R.string.wp_complete_set_a11y, spokenLabel(label))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.SurfaceAccent)
            .border(1.5.dp, border, HrShapes.CardRegular)
            .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SetBadge(label = label, emphasized = true, onClick = onOpenSet, index = index, modifier = Modifier.width(SetColumnWidth))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        isWarmup -> stringResource(R.string.wp_warmup_set)
                        label is RowLabel.Drop -> stringResource(R.string.w2g_type_drop)
                        label is RowLabel.Working && label.toFailure -> stringResource(R.string.w2g_type_failure)
                        else -> stringResource(R.string.wp_current_set)
                    },
                    style = HrType.labelS,
                    color = HrColors.TextHi,
                )
                Text(
                    text = stringResource(R.string.wp_previous_inline, previousText(previous)),
                    style = HrType.caption,
                    color = HrColors.TextLow,
                )
            }
            if (showPlates) {
                IconTapTarget(icon = FitVietIcons.Plate, description = stringResource(R.string.wp_plates_open_a11y), onClick = onOpenPlates)
            }
            if (canRemove) {
                IconTapTarget(icon = FitVietIcons.Trash, description = stringResource(R.string.wp_remove_set), onClick = onRemove, tint = HrColors.TextLow)
            }
            // One tap completes the set with the values shown — same as the bottom CTA.
            Box(
                modifier = Modifier
                    .size(Dimens.MinTouchTarget)
                    .pressScale(onClick = onComplete)
                    .semantics { role = Role.Button; contentDescription = completeLabel },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).border(2.dp, HrColors.Accent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(FitVietIcons.Check, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(20.dp))
                }
            }
        }
        SetValueSteppers(
            weightKg = weightKg,
            reps = reps,
            onAdjustWeight = onAdjustWeight,
            onAdjustReps = onAdjustReps,
            onSetWeight = onSetWeight,
            onSetReps = onSetReps,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, end = 4.dp),
        )
        AnimatedVisibility(visible = rpeEnabled, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.w2g_rpe_short), style = HrType.overline, color = HrColors.TextLow, modifier = Modifier.width(SetColumnWidth))
                RpeStrip(selected = rpe, onSelect = onRpeChange, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** "+ Thêm set", "Drop set" (after a working set) and "Bánh tạ", sized to their labels and
 * wrapping to a second line rather than truncating (large font, narrow screens). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TableActions(onAddSet: () -> Unit, showPlates: Boolean, onOpenPlates: () -> Unit, onAddDrop: (() -> Unit)? = null) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SmallActionChip(text = stringResource(R.string.wp_add_set), icon = FitVietIcons.Plus, onClick = onAddSet)
        if (onAddDrop != null) {
            SmallActionChip(
                text = stringResource(R.string.w2g_add_drop),
                icon = FitVietIcons.ArrowDown,
                onClick = onAddDrop,
                modifier = Modifier.testTag(TestTags.WORKOUT_ADD_DROP),
            )
        }
        if (showPlates) {
            SmallActionChip(text = stringResource(R.string.wp_plates_title), icon = FitVietIcons.Plate, onClick = onOpenPlates)
        }
    }
}

@Composable
private fun UpNextRow(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = RowMinHeight)
            .clip(HrShapes.CardSmall)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.wp_up_next), style = HrType.overline, color = HrColors.TextFaint)
        Text(
            text = label,
            style = HrType.labelM,
            color = HrColors.TextMid,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 8.dp),
        )
        Icon(FitVietIcons.Skip, contentDescription = null, tint = HrColors.TextLow, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SessionNotesField(notes: String, onNotesChange: (String) -> Unit) {
    OutlinedTextField(
        value = notes,
        onValueChange = onNotesChange,
        modifier = Modifier.fillMaxWidth(),
        textStyle = HrType.bodyM.copy(color = HrColors.TextHi),
        placeholder = { Text(stringResource(R.string.wp_notes_placeholder), style = HrType.bodyM, color = HrColors.TextFaint) },
        leadingIcon = { Icon(FitVietIcons.Note, contentDescription = null, tint = HrColors.TextLow) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        maxLines = 4,
        shape = HrShapes.CardSmall,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = HrColors.Accent,
            unfocusedBorderColor = HrColors.BorderSoft,
            cursorColor = HrColors.Accent,
            focusedContainerColor = HrColors.Surface,
            unfocusedContainerColor = Color.Transparent,
        ),
    )
}

@Composable
private fun EmptySessionContent(isBackdated: Boolean, onAddExercise: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(horizontal = HrDimens.ScreenPaddingHorizontal), contentAlignment = Alignment.Center) {
        HrEmptyState(
            title = stringResource(if (isBackdated) R.string.wp_empty_backdated_title else R.string.wp_empty_free_title),
            body = stringResource(R.string.wp_empty_body),
            icon = FitVietIcons.Bolt,
            actionLabel = stringResource(R.string.wp_add_exercise),
            onAction = onAddExercise,
        )
    }
}

// ---- Shared small controls ----

@Composable
internal fun IconTapTarget(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    tint: Color = HrColors.Accent,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(Dimens.MinTouchTarget)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (enabled) tint else HrColors.TextFaint, modifier = Modifier.size(22.dp))
    }
}

@Composable
internal fun SmallActionChip(text: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonSmall)
            .border(1.dp, HrColors.Border, HrShapes.ButtonSmall)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(18.dp))
        Text(text = text, style = HrType.labelM, color = HrColors.TextHi, modifier = Modifier.padding(start = 6.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Hr-token CTA, 56dp in the thumb zone. Shared by the finished and superset screens. */
@Composable
internal fun HrPrimaryActionButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = HrDimens.CtaHeight)
            .pressScale(enabled = enabled, onClick = onClick)
            .semantics { role = Role.Button }
            .clip(HrShapes.ButtonCta)
            .background(if (enabled) HrColors.AccentFill else HrColors.BarDim)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = HrType.titleM,
            color = if (enabled) HrColors.OnAccent else HrColors.TextLow,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Outlined secondary action matching [HrPrimaryActionButton]'s height. */
@Composable
internal fun HrSecondaryActionButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = HrDimens.CtaHeight)
            .pressScale(onClick = onClick)
            .semantics { role = Role.Button }
            .clip(HrShapes.ButtonCta)
            .border(Dimens.SelectedBorderWidth, HrColors.BorderAccentDim, HrShapes.ButtonCta)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(20.dp).padding(end = 2.dp))
        Text(text = text, style = HrType.button, color = HrColors.Accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

internal fun exerciseLabelFor(block: WorkoutBlockPlan): String = when (block) {
    is WorkoutBlockPlan.Straight -> block.plan.exercise.nameVi
    is WorkoutBlockPlan.Superset -> "${block.plan.exerciseA.nameVi} + ${block.plan.exerciseB.nameVi}"
}

private fun androidx.compose.ui.text.TextStyle.tabularNums() = copy(fontFeatureSettings = "tnum")

/** A short confirm tick on set completion (API 30+), a keyboard tap before that. */
internal fun performSetHaptic(view: android.view.View) {
    val constant = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
        android.view.HapticFeedbackConstants.CONFIRM
    } else {
        android.view.HapticFeedbackConstants.KEYBOARD_TAP
    }
    view.performHapticFeedback(constant)
}
