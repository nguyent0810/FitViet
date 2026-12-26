package com.fitviet.app.ui.workout

import com.fitviet.app.ui.common.overlineCase
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.domain.PlateCalculator
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.HrSelectableChip
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.util.parseDecimalInput
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.VietnameseText
import com.fitviet.app.util.labelRes

// ---- Exercise list (jump / reorder / remove / superset / add) ----

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExerciseListSheet(
    uiState: WorkoutUiState,
    onJump: (Int) -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
    onRemove: (Int) -> Unit,
    onLink: (Int) -> Unit,
    onUnlink: (Int) -> Unit,
    onAdd: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberHrHaptics()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = HrColors.Surface) {
        Column(modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal).navigationBarsPadding()) {
            Text(stringResource(R.string.wp_exercise_list_title), style = HrType.titleM, color = HrColors.TextHi)
            Text(
                stringResource(R.string.wp_exercise_list_meta, uiState.doneSetRows, uiState.totalSetRows),
                style = HrType.bodyS,
                color = HrColors.TextLow,
                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
            )
            LazyColumn(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(uiState.blocks.size, key = { uiState.blocks[it].key }) { index ->
                    val block = uiState.blocks[index]
                    ExerciseListRow(
                        index = index,
                        block = block,
                        uiState = uiState,
                        onJump = { onJump(index); onDismiss() },
                        onMoveUp = { haptics.perform(HapticEvent.Tick); onMove(index, index - 1) },
                        onMoveDown = { haptics.perform(HapticEvent.Tick); onMove(index, index + 1) },
                        onRemove = { haptics.perform(HapticEvent.Confirm); onRemove(index) },
                        onUnlink = { haptics.perform(HapticEvent.Confirm); onUnlink(index) },
                    )
                    val nextBlock = uiState.blocks.getOrNull(index + 1)
                    val canLink = block is WorkoutBlockPlan.Straight && nextBlock is WorkoutBlockPlan.Straight &&
                        !uiState.hasLoggedSets(block) && !uiState.hasLoggedSets(nextBlock)
                    if (canLink) {
                        LinkSupersetRow(onClick = { haptics.perform(HapticEvent.Confirm); onLink(index) })
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            HrSecondaryActionButton(text = stringResource(R.string.wp_add_exercise), icon = FitVietIcons.Plus, onClick = onAdd)
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ExerciseListRow(
    index: Int,
    block: WorkoutBlockPlan,
    uiState: WorkoutUiState,
    onJump: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    onUnlink: () -> Unit,
) {
    val isCurrent = index == uiState.currentBlockIndex
    val isDone = uiState.isBlockDone(block)
    val done = block.orders.sumOf { uiState.loggedFor(it).size }
    val total = when (block) {
        is WorkoutBlockPlan.Straight -> block.plan.plannedSets.size
        is WorkoutBlockPlan.Superset -> block.plan.totalRounds * 2
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardSmall)
            .background(if (isCurrent) HrColors.SurfaceAccent else HrColors.Bg)
            .border(1.dp, if (isCurrent) HrColors.Accent else HrColors.Border, HrShapes.CardSmall)
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.wp_jump_a11y), onClick = onJump)
            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(if (isDone) HrColors.AccentFill else Color.Transparent)
                .border(1.dp, if (isDone) Color.Transparent else HrColors.BorderSoft, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (isDone) {
                Icon(FitVietIcons.Check, contentDescription = null, tint = HrColors.OnAccent, modifier = Modifier.size(15.dp))
            } else {
                Text("${index + 1}", style = HrType.labelXS, color = HrColors.TextMid)
            }
        }
        Column(modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
            when (block) {
                is WorkoutBlockPlan.Superset -> {
                    Text(stringResource(R.string.superset_badge).overlineCase(), style = HrType.overline, color = HrColors.Accent)
                    // W3-A — one exercise per line: "A + B" on one line was cut to "Row tạ đơn mộ…".
                    Text(block.plan.exerciseA.nameVi, style = HrType.labelM, color = HrColors.TextHi, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        stringResource(R.string.w3a_superset_second_line, block.plan.exerciseB.nameVi),
                        style = HrType.labelM,
                        color = HrColors.TextHi,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                is WorkoutBlockPlan.Straight ->
                    Text(exerciseLabelFor(block), style = HrType.labelM, color = HrColors.TextHi, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Text(
                stringResource(R.string.wp_exercise_list_row_meta, done, total),
                style = HrType.caption,
                color = HrColors.TextLow,
            )
        }
        // Reorder stays one tap away (the touch alternative to dragging); the rarer, destructive
        // actions live behind ⋮ so at most three 48dp targets share the row with the name.
        IconTapTarget(FitVietIcons.ArrowUp, stringResource(R.string.wp_move_up_a11y), onMoveUp, enabled = index > 0, tint = HrColors.TextMid)
        IconTapTarget(FitVietIcons.ArrowDown, stringResource(R.string.wp_move_down_a11y), onMoveDown, enabled = index < uiState.blocks.lastIndex, tint = HrColors.TextMid)
        if (!uiState.hasLoggedSets(block)) {
            ExerciseRowMenu(
                exerciseName = exerciseLabelFor(block),
                onUnlink = if (block is WorkoutBlockPlan.Superset) onUnlink else null,
                onRemove = onRemove,
            )
        }
    }
}

/** ⋮ on an exercise-list row: "Tách superset" (supersets only) and "Bỏ bài này". */
@Composable
private fun ExerciseRowMenu(exerciseName: String, onUnlink: (() -> Unit)?, onRemove: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconTapTarget(
            icon = FitVietIcons.More,
            description = stringResource(R.string.w3a_exercise_row_more_a11y, exerciseName),
            onClick = { open = true },
            tint = HrColors.TextMid,
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = HrColors.SurfaceRaised) {
            if (onUnlink != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.wp_unlink_superset), style = HrType.labelM, color = HrColors.TextHi) },
                    leadingIcon = { Icon(FitVietIcons.Link, contentDescription = null, tint = HrColors.Accent) },
                    onClick = { open = false; onUnlink() },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.wp_remove_exercise), style = HrType.labelM, color = HrColors.Danger) },
                leadingIcon = { Icon(FitVietIcons.Trash, contentDescription = null, tint = HrColors.Danger) },
                onClick = { open = false; onRemove() },
            )
        }
    }
}

@Composable
private fun LinkSupersetRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonSmall)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(FitVietIcons.Link, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(16.dp))
        Text(stringResource(R.string.wp_link_superset), style = HrType.labelXS, color = HrColors.Accent, modifier = Modifier.padding(start = 6.dp))
    }
}

// ---- Exercise picker ----

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExercisePickerSheet(
    title: String,
    catalog: List<ExerciseEntity>,
    excludeIds: Set<Long>,
    onPick: (ExerciseEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var group by remember { mutableStateOf<MuscleGroup?>(null) }
    val indexed = remember(catalog) { catalog.map { it to VietnameseText.normalize("${it.nameVi} ${it.nameEn} ${it.primaryMuscle} ${it.equipment}") } }
    val results = remember(indexed, query, group, excludeIds) {
        indexed.asSequence()
            .filter { (exercise, _) -> exercise.id !in excludeIds }
            .filter { (exercise, _) -> group == null || exercise.muscleGroupCode == group?.name }
            .filter { (_, normalized) -> query.isBlank() || VietnameseText.matches(normalized, query) }
            .map { it.first }
            .toList()
    }
    val focusRequester = remember { FocusRequester() }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = HrColors.Surface) {
        Column(modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal).navigationBarsPadding()) {
            Text(title, style = HrType.titleM, color = HrColors.TextHi)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).focusRequester(focusRequester),
                singleLine = true,
                textStyle = HrType.bodyM.copy(color = HrColors.TextHi),
                placeholder = { Text(stringResource(R.string.wp_picker_search_hint), style = HrType.bodyM, color = HrColors.TextFaint) },
                leadingIcon = { Icon(FitVietIcons.Search, contentDescription = null, tint = HrColors.TextLow) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                shape = HrShapes.CardSmall,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = HrColors.Accent,
                    unfocusedBorderColor = HrColors.BorderSoft,
                    cursorColor = HrColors.Accent,
                ),
            )
            androidx.compose.foundation.lazy.LazyRow(
                modifier = Modifier.padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    HrSelectableChip(label = stringResource(R.string.wp_picker_all), selected = group == null, onClick = { group = null })
                }
                items(PICKER_GROUPS) { candidate ->
                    HrSelectableChip(
                        label = stringResource(candidate.labelRes()),
                        selected = group == candidate,
                        onClick = { group = if (group == candidate) null else candidate },
                    )
                }
            }
            if (catalog.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                    androidx.compose.material3.CircularProgressIndicator(color = HrColors.Accent, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
                }
            } else if (results.isEmpty()) {
                HrEmptyState(title = stringResource(R.string.wp_picker_empty), compact = true, modifier = Modifier.padding(vertical = 24.dp))
            } else {
                LazyColumn(modifier = Modifier.weight(1f, fill = false).heightIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(results, key = { it.id }) { exercise ->
                        PickerRow(exercise = exercise, onClick = { onPick(exercise) })
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private val PICKER_GROUPS = listOf(
    MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.LEGS, MuscleGroup.GLUTEUS, MuscleGroup.DELTOIDS,
    MuscleGroup.BICEPS, MuscleGroup.TRICEPS, MuscleGroup.ABS, MuscleGroup.FOREARM, MuscleGroup.FUNCTIONAL, MuscleGroup.CARDIO,
)

@Composable
private fun PickerRow(exercise: ExerciseEntity, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(HrShapes.CardSmall)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(exercise.nameVi, style = HrType.labelL, color = HrColors.TextHi, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val group = MuscleGroup.entries.firstOrNull { it.name == exercise.muscleGroupCode }
            val groupLabel = group?.let { stringResource(it.labelRes()) } ?: exercise.primaryMuscle
            Text(stringResource(R.string.w3a_picker_row_meta, groupLabel, exercise.equipment), style = HrType.bodyXS, color = HrColors.TextLow, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(FitVietIcons.Plus, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(20.dp))
    }
}

// ---- Plate calculator ----

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun PlateCalculatorSheet(
    initialWeightKg: Double,
    barKg: Double,
    onBarChange: (Double) -> Unit,
    onUseWeight: (Double) -> Unit,
    onDismiss: () -> Unit,
    customBars: List<Double> = emptyList(),
    plates: List<Double> = PlateCalculator.STANDARD_PLATES_KG,
    onCustomBarsChange: (List<Double>) -> Unit = {},
    onPlatesChange: (List<Double>) -> Unit = {},
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var target by remember { mutableDoubleStateOf(initialWeightKg.coerceAtLeast(barKg)) }
    var addingBar by remember { mutableStateOf(false) }
    val messenger = LocalHrMessenger.current
    val load = PlateCalculator.load(target, barKg, plates)
    val haptics = rememberHrHaptics()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = HrColors.Surface) {
        Column(
            modifier = Modifier
                .padding(horizontal = HrDimens.ScreenPaddingHorizontal)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.wp_plates_title), style = HrType.titleM, color = HrColors.TextHi, modifier = Modifier.fillMaxWidth())
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                IconTapTarget(FitVietIcons.Minus, stringResource(R.string.workout_a11y_decrease_weight), {
                    haptics.perform(if (target <= barKg) HapticEvent.Reject else HapticEvent.Tick)
                    target = (target - 2.5).coerceAtLeast(barKg)
                })
                Text(
                    text = stringResource(R.string.workout_weight_kg, formatSetWeight(target)),
                    style = HrType.numericL,
                    color = HrColors.TextHi,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                IconTapTarget(FitVietIcons.Plus, stringResource(R.string.workout_a11y_increase_weight), {
                    haptics.perform(if (target >= 500.0) HapticEvent.Reject else HapticEvent.Tick)
                    target = (target + 2.5).coerceAtMost(500.0)
                })
            }
            PlateBarDrawing(perSide = load.perSide, modifier = Modifier.fillMaxWidth().height(120.dp).padding(vertical = 12.dp))
            val perSideText = if (load.perSide.isEmpty()) {
                stringResource(R.string.wp_plates_empty_bar)
            } else {
                load.perSide.groupBy { it }.entries.joinToString("  +  ") { (plate, list) ->
                    if (list.size > 1) "${list.size}×${formatPlate(plate)}" else formatPlate(plate)
                }
            }
            Text(stringResource(R.string.wp_plates_per_side).overlineCase(), style = HrType.overline, color = HrColors.TextLow)
            Text(perSideText, style = HrType.titleL, color = HrColors.Accent, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 2.dp))
            if (!load.isExact) {
                Text(
                    stringResource(R.string.wp_plates_not_exact, formatSetWeight(load.achievableKg)),
                    style = HrType.bodyS,
                    color = HrColors.TextLow,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            // W2-G — any bar: the three common ones, the user's own (Smith, hex…) and "Đòn khác".
            Text(
                stringResource(R.string.wp_plates_bar).overlineCase(),
                style = HrType.overline,
                color = HrColors.TextLow,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            )
            FlowRow(modifier = Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (PlateCalculator.BAR_OPTIONS_KG + customBars.filter { it !in PlateCalculator.BAR_OPTIONS_KG }).forEach { option ->
                    HrSelectableChip(
                        label = stringResource(R.string.workout_weight_kg, formatPlate(option)),
                        selected = option == barKg,
                        onClick = {
                            onBarChange(option)
                            target = target.coerceAtLeast(option)
                        },
                    )
                }
                HrSelectableChip(
                    label = stringResource(R.string.w2g_bar_other),
                    selected = false,
                    role = Role.Button,
                    onClick = { addingBar = true },
                )
            }
            if (barKg in customBars && barKg !in PlateCalculator.BAR_OPTIONS_KG) {
                val removeLabel = stringResource(R.string.w2g_bar_remove_a11y, formatPlate(barKg))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(removeLabel, style = HrType.bodyS, color = HrColors.TextLow, modifier = Modifier.weight(1f))
                    IconTapTarget(
                        icon = FitVietIcons.Trash,
                        description = removeLabel,
                        tint = HrColors.TextLow,
                        onClick = {
                            onCustomBarsChange(customBars - barKg)
                            onBarChange(PlateCalculator.DEFAULT_BAR_KG)
                            target = target.coerceAtLeast(PlateCalculator.DEFAULT_BAR_KG)
                        },
                    )
                }
            }
            // W2-G — the plates this gym actually has; the loader only uses these.
            Text(
                stringResource(R.string.w2g_plates_available).overlineCase(),
                style = HrType.overline,
                color = HrColors.TextLow,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            )
            FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PlateCalculator.SELECTABLE_PLATES_KG.forEach { plate ->
                    val on = plate in plates
                    HrSelectableChip(
                        label = stringResource(R.string.workout_weight_kg, formatPlate(plate)),
                        selected = on,
                        role = Role.Checkbox,
                        onClick = {
                            val next = if (on) plates - plate else plates + plate
                            if (next.isEmpty()) messenger.showError(R.string.w2g_plates_need_one) else onPlatesChange(next.sortedDescending())
                        },
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            HrPrimaryActionButton(
                text = stringResource(R.string.wp_plates_use, formatSetWeight(load.achievableKg)),
                onClick = { onUseWeight(load.achievableKg); onDismiss() },
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
    if (addingBar) {
        AddBarDialog(
            onAdd = { kg ->
                onCustomBarsChange((customBars + kg).distinct().sorted())
                onBarChange(kg)
                target = target.coerceAtLeast(kg)
                addingBar = false
            },
            onDismiss = { addingBar = false },
        )
    }
}

/** "Thêm đòn tạ": the weight of the user's own bar, 0–50 kg in 0.5 kg steps. */
@Composable
private fun AddBarDialog(onAdd: (Double) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    val parsed = parseDecimalInput(text)?.let { Math.round(it * 2.0) / 2.0 }
    val valid = parsed != null && parsed in PlateCalculator.MIN_BAR_KG..PlateCalculator.MAX_BAR_KG
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(120)
        runCatching { focusRequester.requestFocus() }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HrColors.Surface,
        title = { Text(stringResource(R.string.w2g_bar_add_title), style = HrType.titleM, color = HrColors.TextHi) },
        text = {
            Column {
                Text(stringResource(R.string.w2g_bar_add_body), style = HrType.bodyS, color = HrColors.TextLow)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(5) },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp).focusRequester(focusRequester),
                    singleLine = true,
                    label = { Text(stringResource(R.string.w2g_bar_add_label)) },
                    isError = text.isNotEmpty() && !valid,
                    supportingText = if (text.isNotEmpty() && !valid) {
                        { Text(stringResource(R.string.w2g_bar_add_invalid)) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HrColors.Accent, cursorColor = HrColors.Accent, focusedLabelColor = HrColors.Accent),
                )
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = { parsed?.let(onAdd) }) {
                Text(stringResource(R.string.wp_save), color = if (valid) HrColors.Accent else HrColors.TextFaint)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.workout_entry_cancel), color = HrColors.TextMid) }
        },
    )
}

/** The bar seen side-on: sleeve, collar and one side's plates (taller = heavier), mirrored. */
@Composable
private fun PlateBarDrawing(perSide: List<Double>, modifier: Modifier = Modifier) {
    val barColor = HrColors.TextLow
    val plateColor = HrColors.AccentFill
    val plateEdge = HrColors.OnAccent.copy(alpha = 0.25f)
    val a11y = pluralStringResource(R.plurals.wp_plates_drawing_a11y, perSide.size, perSide.size)
    Canvas(modifier = modifier.semantics { contentDescription = a11y }) {
        val centerY = size.height / 2f
        val barHeight = 6.dp.toPx()
        drawRoundRect(barColor, topLeft = Offset(0f, centerY - barHeight / 2f), size = Size(size.width, barHeight), cornerRadius = CornerRadius(barHeight / 2f))
        val plateWidth = 11.dp.toPx()
        val gap = 2.dp.toPx()
        val collar = 8.dp.toPx()
        val maxHeight = size.height
        fun heightFor(kg: Double): Float = (0.32f + 0.68f * (kg / 25.0).toFloat().coerceIn(0f, 1f)) * maxHeight
        listOf(true, false).forEach { left ->
            var x = if (left) size.width * 0.32f else size.width * 0.68f
            drawRect(barColor, topLeft = Offset(if (left) x - collar else x, centerY - barHeight * 1.6f), size = Size(collar, barHeight * 3.2f))
            x = if (left) x - collar - gap else x + collar + gap
            perSide.forEach { plate ->
                val h = heightFor(plate)
                val left0 = if (left) x - plateWidth else x
                drawRoundRect(plateColor, topLeft = Offset(left0, centerY - h / 2f), size = Size(plateWidth, h), cornerRadius = CornerRadius(3.dp.toPx()))
                drawRoundRect(plateEdge, topLeft = Offset(left0 + plateWidth / 2f - 0.5f, centerY - h / 2f + 4f), size = Size(1f, h - 8f))
                x = if (left) x - plateWidth - gap else x + plateWidth + gap
            }
        }
    }
}

/** Plate sizes keep their real precision ("1,25"), unlike set weights' one decimal. */
private fun formatPlate(kg: Double): String =
    java.math.BigDecimal.valueOf(kg).stripTrailingZeros().toPlainString().replace('.', ',')

// ---- Dialogs ----

/** Edit a logged set (P1-1): steppers with direct entry, save, and "Hoàn tác" for the last one. */
@Composable
internal fun EditSetDialog(
    title: String,
    weightKg: Double,
    reps: Int,
    canUndo: Boolean,
    onSave: (Double, Int) -> Unit,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
) {
    var weight by remember { mutableDoubleStateOf(weightKg) }
    var count by remember { mutableIntStateOf(reps) }
    val haptics = rememberHrHaptics()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HrColors.Surface,
        title = { Text(title, style = HrType.titleM, color = HrColors.TextHi) },
        text = {
            Column {
                SetValueSteppers(
                    weightKg = weight,
                    reps = count,
                    onAdjustWeight = { weight = (weight + it).coerceIn(SetValueLimits.MIN_WEIGHT_KG, SetValueLimits.MAX_WEIGHT_KG) },
                    onAdjustReps = { count = (count + it).coerceIn(SetValueLimits.MIN_REPS, SetValueLimits.MAX_REPS) },
                    onSetWeight = { weight = Math.round(it.coerceIn(SetValueLimits.MIN_WEIGHT_KG, SetValueLimits.MAX_WEIGHT_KG) * 2.0) / 2.0 },
                    onSetReps = { count = it.coerceIn(SetValueLimits.MIN_REPS, SetValueLimits.MAX_REPS) },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (canUndo) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                            .heightIn(min = Dimens.MinTouchTarget)
                            .clip(HrShapes.ButtonSmall)
                            .clickable(role = Role.Button) { onUndo(); onDismiss() },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(FitVietIcons.Undo, contentDescription = null, tint = HrColors.Danger, modifier = Modifier.size(20.dp))
                        Text(stringResource(R.string.wp_undo_set), style = HrType.labelM, color = HrColors.Danger, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { haptics.perform(HapticEvent.Confirm); onSave(weight, count); onDismiss() }) { Text(stringResource(R.string.wp_save), color = HrColors.Accent) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.workout_entry_cancel), color = HrColors.TextMid) }
        },
    )
}

/** Plan §4.1 "Thoát giữa chừng": continue · finish and save · leave for later · discard. */
@Composable
internal fun ExitSessionDialog(
    hasLoggedSets: Boolean,
    canResumeLater: Boolean,
    onContinue: () -> Unit,
    onFinish: () -> Unit,
    onLeave: () -> Unit,
    onDiscard: () -> Unit,
) {
    var confirmDiscard by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onContinue,
        containerColor = HrColors.Surface,
        title = {
            Text(
                stringResource(if (confirmDiscard) R.string.wp_discard_confirm_title else R.string.wp_exit_title),
                style = HrType.titleM,
                color = HrColors.TextHi,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (confirmDiscard) {
                    Text(stringResource(R.string.wp_discard_confirm_body), style = HrType.bodyM, color = HrColors.TextMid)
                    DialogOption(text = stringResource(R.string.wp_discard_confirm_yes), danger = true, onClick = onDiscard)
                    DialogOption(text = stringResource(R.string.workout_entry_cancel), onClick = { confirmDiscard = false })
                } else {
                    DialogOption(text = stringResource(R.string.workout_exit_confirm_cancel), primary = true, onClick = onContinue)
                    if (hasLoggedSets) DialogOption(text = stringResource(R.string.wp_exit_finish), onClick = onFinish)
                    if (hasLoggedSets && canResumeLater) DialogOption(text = stringResource(R.string.wp_exit_leave), onClick = onLeave)
                    DialogOption(
                        text = stringResource(R.string.wp_exit_discard),
                        danger = true,
                        onClick = { if (hasLoggedSets) confirmDiscard = true else onDiscard() },
                    )
                }
            }
        },
        confirmButton = {},
    )
}

@Composable
private fun DialogOption(text: String, onClick: () -> Unit, primary: Boolean = false, danger: Boolean = false) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonSmall)
            .background(if (primary) HrColors.AccentFill else Color.Transparent)
            .border(1.dp, if (primary) Color.Transparent else if (danger) HrColors.DangerBorder else HrColors.Border, HrShapes.ButtonSmall)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = HrType.labelL,
            color = when {
                primary -> HrColors.OnAccent
                danger -> HrColors.Danger
                else -> HrColors.TextHi
            },
            textAlign = TextAlign.Center,
        )
    }
}

/** "Lưu thành mẫu" name prompt. */
@Composable
internal fun SaveTemplateDialog(defaultName: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(defaultName) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(120)
        runCatching { focusRequester.requestFocus() }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HrColors.Surface,
        title = { Text(stringResource(R.string.wp_save_template_title), style = HrType.titleM, color = HrColors.TextHi) },
        text = {
            Column {
                Text(stringResource(R.string.wp_save_template_body), style = HrType.bodyS, color = HrColors.TextLow)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp).focusRequester(focusRequester),
                    singleLine = true,
                    label = { Text(stringResource(R.string.wp_save_template_name)) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HrColors.Accent, cursorColor = HrColors.Accent, focusedLabelColor = HrColors.Accent),
                )
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onSave(name.trim()); onDismiss() }) {
                Text(stringResource(R.string.wp_save), color = if (name.isNotBlank()) HrColors.Accent else HrColors.TextFaint)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.workout_entry_cancel), color = HrColors.TextMid) }
        },
    )
}

/** Small horizontal spacer used between inline controls. */
@Composable
internal fun HSpace(width: Int) = Spacer(modifier = Modifier.width(width.dp))
