package com.fitviet.app.ui.exercise

import com.fitviet.app.ui.common.overlineCase
import com.fitviet.app.ui.common.SharedKeys
import com.fitviet.app.ui.common.hrSharedBounds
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.domain.EquipmentCategory
import com.fitviet.app.domain.EquipmentType
import com.fitviet.app.domain.MovementPattern
import com.fitviet.app.domain.ExerciseDifficulty
import com.fitviet.app.domain.ExerciseSort
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.HrLoading
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.PillShape
import com.fitviet.app.util.labelRes
import com.fitviet.app.ui.common.TestTags
import androidx.compose.ui.platform.testTag

/** Display label for an [EquipmentCategory] filter chip. */
fun EquipmentCategory.labelRes(): Int = when (this) {
    EquipmentCategory.BODYWEIGHT -> R.string.w3_equipment_bodyweight
    EquipmentCategory.DUMBBELL -> R.string.w3_equipment_dumbbell
    EquipmentCategory.BARBELL -> R.string.w3_equipment_barbell
    EquipmentCategory.MACHINE -> R.string.w3_equipment_machine
    EquipmentCategory.CABLE -> R.string.w3_equipment_cable
    EquipmentCategory.BAND -> R.string.w3_equipment_band
    EquipmentCategory.OTHER -> R.string.w3_equipment_other
}

fun ExerciseSort.labelRes(): Int = when (this) {
    ExerciseSort.RECOMMENDED -> R.string.w3_sort_recommended
    ExerciseSort.NAME -> R.string.w3_sort_name
    ExerciseSort.DIFFICULTY_ASC -> R.string.w3_sort_difficulty_asc
    ExerciseSort.DIFFICULTY_DESC -> R.string.w3_sort_difficulty_desc
}

/** Callbacks of the library list — one object so screens pass the holder's functions in one go. */
class ExerciseLibraryActions(
    val onTextChange: (String) -> Unit,
    val onSelectOnlyGroup: (MuscleGroup?) -> Unit,
    val onToggleGroup: (MuscleGroup) -> Unit,
    val onToggleEquipment: (EquipmentCategory) -> Unit,
    val onToggleDifficulty: (ExerciseDifficulty) -> Unit,
    val onSort: (ExerciseSort) -> Unit,
    val onClear: () -> Unit,
    /** R2 — "Mẫu chuyển động" and the expanded equipment chips. */
    val onTogglePattern: (MovementPattern) -> Unit = {},
    val onToggleEquipmentType: (EquipmentType) -> Unit = {},
) {
    companion object {
        fun of(holder: ExerciseLibraryStateHolder, keepGroups: Set<MuscleGroup> = emptySet()) = ExerciseLibraryActions(
            onTextChange = holder::setText,
            onSelectOnlyGroup = holder::selectOnlyGroup,
            onToggleGroup = holder::toggleGroup,
            onToggleEquipment = holder::toggleEquipment,
            onToggleDifficulty = holder::toggleDifficulty,
            onSort = holder::setSort,
            onClear = { holder.clear(keepGroups) },
            onTogglePattern = holder::togglePattern,
            onToggleEquipmentType = holder::toggleEquipmentType,
        )
    }
}

/**
 * The exercise library: search box (accent-insensitive), quick muscle-group chips, a filter sheet
 * (muscle group, equipment, difficulty, sort), a result count and a lazy list of exercise rows
 * with thumbnails. [showGroupChips] is false on the per-muscle-group screen, whose group is fixed.
 * Fills the remaining height (its list is lazy, so it must not sit inside another scroll).
 */
@Composable
fun ExerciseLibraryContent(
    state: ExerciseLibraryUiState,
    actions: ExerciseLibraryActions,
    onExerciseClick: (ExerciseEntity) -> Unit,
    modifier: Modifier = Modifier,
    showGroupChips: Boolean = true,
    /** The query's muscle groups when nothing is filtered — the per-group screen's fixed group. */
    baseGroups: Set<MuscleGroup> = emptySet(),
    /** P1-7 — when set, a "+ Tạo bài tập riêng" row leads the list (and the empty state). */
    onCreateCustom: (() -> Unit)? = null,
    /**
     * r2-browse-groups — the library landing (muscle-group tiles). When set it replaces the chips,
     * count and list while nothing is typed or filtered; typing in the search box (which stays on
     * top, focused) switches to the flat results in place.
     */
    browse: (@Composable () -> Unit)? = null,
    /** Bump to empty the search box from outside (e.g. leaving "Tất cả bài tập" for the landing). */
    resetSignal: Int = 0,
) {
    var showFilters by rememberSaveable { mutableStateOf(false) }
    // Bumped by every "clear": re-keys the search field so its local text empties too.
    var resetKey by rememberSaveable { mutableIntStateOf(0) }
    val clear: () -> Unit = {
        resetKey++
        actions.onClear()
    }
    val listState = rememberLazyListState()
    // Back to the top when the result set changes shape (new filter), not on every recomposition.
    LaunchedEffect(state.query.muscleGroups, state.query.equipment, state.query.difficulties, state.query.sort, state.query.patterns, state.query.equipmentTypes) {
        if (listState.firstVisibleItemIndex > 0) listState.scrollToItem(0)
    }
    val q = state.query
    val activeCount = q.activeFilterCount - (if (baseGroups.isNotEmpty() && q.muscleGroups == baseGroups) 1 else 0) +
        (if (q.sort != ExerciseSort.RECOMMENDED) 1 else 0)
    val isBase = q.text.isBlank() && q.muscleGroups == baseGroups && q.equipment.isEmpty() &&
        q.difficulties.isEmpty() && q.sort == ExerciseSort.RECOMMENDED && q.patterns.isEmpty() && q.equipmentTypes.isEmpty()

    Column(modifier = modifier.fillMaxSize()) {
        key(resetKey, resetSignal) {
            LibrarySearchField(
                initialText = q.text,
                onTextChange = actions.onTextChange,
                modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal),
            )
        }
        if (browse != null && isBase) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) { browse() }
            return@Column
        }
        // Filter button + quick muscle chips scroll edge to edge (no clipped chip at the margin).
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp).selectableGroup(),
            contentPadding = PaddingValues(horizontal = HrDimens.ScreenPaddingHorizontal),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            item(key = "filters") {
                FilterButton(activeCount = activeCount, onClick = { showFilters = true }, modifier = Modifier.padding(end = 2.dp))
            }
            if (showGroupChips) {
                item(key = "all") {
                    LibraryChip(
                        label = stringResource(R.string.w3_library_all),
                        selected = q.muscleGroups.isEmpty(),
                        onClick = { actions.onSelectOnlyGroup(null) },
                    )
                }
                items(state.availableGroups, key = { it.name }) { group ->
                    LibraryChip(
                        label = stringResource(group.labelRes()),
                        selected = group in q.muscleGroups,
                        onClick = { if (q.muscleGroups == setOf(group)) actions.onSelectOnlyGroup(null) else actions.onSelectOnlyGroup(group) },
                    )
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = HrDimens.ScreenPaddingHorizontal),
        ) {
            Text(
                text = if (state.isLoading) "" else pluralStringResource(R.plurals.w3_library_result_count, state.results.size, state.results.size),
                style = HrType.labelS,
                color = HrColors.TextLow,
                modifier = Modifier.weight(1f),
            )
            if (!isBase) {
                Box(
                    modifier = Modifier
                        .heightIn(min = Dimens.MinTouchTarget)
                        .clip(HrShapes.ButtonSmall)
                        .clickable(role = Role.Button, onClick = clear)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = stringResource(R.string.w3_library_clear), style = HrType.labelS, color = HrColors.Accent)
                }
            }
        }

        if (onCreateCustom != null && (state.results.isEmpty() || state.isLoading)) {
            CreateCustomExerciseRow(onClick = onCreateCustom, modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 4.dp))
        }
        when {
            state.isLoading -> HrLoading(modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal))
            state.results.isEmpty() -> HrEmptyState(
                title = stringResource(if (state.totalCount == 0) R.string.handbook_exercises_empty else R.string.w3_library_no_results),
                body = if (state.totalCount == 0) null else stringResource(R.string.w3_library_no_results_body),
                icon = FitVietIcons.Search,
                actionLabel = if (state.totalCount == 0) null else stringResource(R.string.w3_library_clear),
                onAction = if (state.totalCount == 0) null else clear,
            )
            else -> LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = HrDimens.ScreenPaddingHorizontal, end = HrDimens.ScreenPaddingHorizontal, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (onCreateCustom != null) {
                    item(key = "create-custom-exercise", contentType = "create") { CreateCustomExerciseRow(onClick = onCreateCustom) }
                }
                items(state.results, key = { it.id }, contentType = { "exercise" }) { exercise ->
                    ExerciseLibraryRow(exercise = exercise, onClick = { onExerciseClick(exercise) })
                }
            }
        }
    }

    if (showFilters) {
        LibraryFilterSheet(
            state = state,
            actions = actions,
            onClear = clear,
            showGroups = showGroupChips,
            onDismiss = { showFilters = false },
        )
    }
}

/** P1-7 — entry to the custom-exercise form, styled as a dashed-accent library row. */
@Composable
internal fun CreateCustomExerciseRow(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(HrShapes.CardRegular)
            .background(HrColors.SurfaceAccent)
            .border(1.dp, HrColors.BorderAccentDim, HrShapes.CardRegular)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(CircleShape).background(HrColors.AccentFill),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = FitVietIcons.Plus, contentDescription = null, tint = HrColors.OnAccent, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = stringResource(R.string.custom_exercise_title), style = HrType.labelL, color = HrColors.Accent)
            Text(text = stringResource(R.string.custom_exercise_entry_subtitle), style = HrType.bodyXS, color = HrColors.TextLow)
        }
        Icon(imageVector = FitVietIcons.ChevronRight, contentDescription = null, tint = HrColors.TextFaint, modifier = Modifier.size(18.dp))
    }
}

@Composable
internal fun LibrarySearchField(initialText: String, onTextChange: (String) -> Unit, modifier: Modifier = Modifier) {
    // Local text state: the holder filters on a background dispatcher, and binding the field to its
    // round-tripped value would make the cursor jump while typing fast.
    var text by rememberSaveable { mutableStateOf(initialText) }
    val focusManager = LocalFocusManager.current
    val searchLabel = stringResource(R.string.w3_library_search_cd)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonSmall)
            .background(HrColors.SurfaceInput)
            .border(1.dp, if (text.isNotEmpty()) HrColors.BorderAccentDim else HrColors.BorderSoft, HrShapes.ButtonSmall)
            .padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = FitVietIcons.Search, contentDescription = null, tint = HrColors.TextLow, modifier = Modifier.size(20.dp))
        Box(modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 12.dp), contentAlignment = Alignment.CenterStart) {
            if (text.isEmpty()) {
                Text(text = stringResource(R.string.w3_library_search_hint), style = HrType.bodyM, color = HrColors.TextFaint, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            BasicTextField(
                value = text,
                onValueChange = {
                    text = it.replace('\n', ' ').take(ExerciseLibraryStateHolder.MAX_QUERY_LENGTH)
                    onTextChange(text)
                },
                singleLine = true,
                textStyle = HrType.bodyM.copy(color = HrColors.TextHi),
                cursorBrush = SolidColor(HrColors.Accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth().testTag(TestTags.LIBRARY_SEARCH).semantics { contentDescription = searchLabel },
            )
        }
        if (text.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(Dimens.MinTouchTarget)
                    .clickable(role = Role.Button) {
                        text = ""
                        onTextChange("")
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = FitVietIcons.Close, contentDescription = stringResource(R.string.w3_library_search_clear_cd), tint = HrColors.TextLow, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
internal fun FilterButton(activeCount: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = if (activeCount > 0) stringResource(R.string.w3_library_filters_active, activeCount) else stringResource(R.string.w3_library_filters)
    Row(
        modifier = modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(PillShape)
            .background(if (activeCount > 0) HrColors.SurfaceAccent else HrColors.Surface)
            .border(1.dp, if (activeCount > 0) HrColors.BorderAccentDim else HrColors.Border, PillShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(imageVector = FitVietIcons.Filter, contentDescription = null, tint = if (activeCount > 0) HrColors.Accent else HrColors.TextMid, modifier = Modifier.size(18.dp))
        Text(text = label, style = HrType.labelS, color = if (activeCount > 0) HrColors.Accent else HrColors.TextMid, maxLines = 1)
    }
}

/** Selectable pill with a full 48dp touch target around a compact visual pill. */
@Composable
internal fun LibraryChip(label: String, selected: Boolean, onClick: () -> Unit, role: Role = Role.RadioButton) {
    Box(
        modifier = Modifier
            .sizeIn(minHeight = Dimens.MinTouchTarget)
            .clip(PillShape)
            .then(
                if (role == Role.Checkbox) {
                    Modifier.toggleable(value = selected, role = role, onValueChange = { onClick() })
                } else {
                    Modifier.selectable(selected = selected, role = role, onClick = onClick)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(PillShape)
                .background(if (selected) HrColors.AccentFill else HrColors.Surface)
                .border(1.dp, if (selected) HrColors.AccentFill else HrColors.Border, PillShape)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Text(text = label, style = HrType.labelS, color = if (selected) HrColors.OnAccent else HrColors.TextMid, maxLines = 1)
        }
    }
}

@Composable
fun ExerciseLibraryRow(exercise: ExerciseEntity, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val group = MuscleGroup.entries.find { it.name == exercise.muscleGroupCode }
    val level = ExerciseDifficulty.entries.find { it.name == exercise.difficultyCode }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { }
            .padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // W2-E — the engine still grows into the detail screen's animated hero (container transform).
        ExerciseThumbnail(exercise = exercise, size = 64.dp, modifier = Modifier.hrSharedBounds(SharedKeys.exerciseMedia(exercise.id)))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = exercise.nameVi, style = HrType.labelL, color = HrColors.TextHi, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val meta = listOfNotNull(group?.let { stringResource(it.labelRes()) }, exercise.equipment.takeIf { it.isNotBlank() }).joinToString(" · ")
            Text(text = meta, style = HrType.bodyXS, color = HrColors.TextLow, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (level != null) DifficultyMeter(level = level)
        }
        Icon(imageVector = FitVietIcons.ChevronRight, contentDescription = null, tint = HrColors.TextFaint, modifier = Modifier.size(18.dp))
    }
}

/** Three short bars (filled up to the level) plus the level name — readable at a glance and
 * not colour-only: the label carries the meaning for TalkBack and colour-blind users. */
@Composable
fun DifficultyMeter(level: ExerciseDifficulty, modifier: Modifier = Modifier) {
    Row(modifier = modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(3) { index ->
            Box(
                modifier = Modifier
                    .size(width = 10.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(if (index <= level.ordinal) HrColors.Accent else HrColors.BarDim),
            )
        }
        Spacer(Modifier.width(4.dp))
        Text(text = stringResource(level.labelRes()), style = HrType.caption, color = HrColors.TextLow)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun LibraryFilterSheet(
    state: ExerciseLibraryUiState,
    actions: ExerciseLibraryActions,
    onClear: () -> Unit,
    showGroups: Boolean,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = HrColors.Surface) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HrDimens.ScreenPaddingHorizontal)
                .padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.w3_library_filters),
                style = HrType.titleL,
                color = HrColors.TextHi,
                modifier = Modifier.semantics { heading() },
            )
            if (showGroups) {
                FilterSection(title = stringResource(R.string.w3_filter_muscle_group)) {
                    state.availableGroups.forEach { group ->
                        LibraryChip(label = stringResource(group.labelRes()), selected = group in state.query.muscleGroups, onClick = { actions.onToggleGroup(group) }, role = Role.Checkbox)
                    }
                }
            }
            if (state.availablePatterns.isNotEmpty()) {
                FilterSection(title = stringResource(R.string.r2lib_filter_pattern)) {
                    state.availablePatterns.forEach { pattern ->
                        LibraryChip(label = stringResource(pattern.labelRes()), selected = pattern in state.query.patterns, onClick = { actions.onTogglePattern(pattern) }, role = Role.Checkbox)
                    }
                }
            }
            FilterSection(title = stringResource(R.string.w3_filter_equipment)) {
                // R2 — concrete equipment (main implement), most common first. A query restored from
                // an older coarse bucket still shows its chip so it can be cleared.
                state.query.equipment.forEach { category ->
                    LibraryChip(label = stringResource(category.labelRes()), selected = true, onClick = { actions.onToggleEquipment(category) }, role = Role.Checkbox)
                }
                state.availableEquipment.forEach { type ->
                    LibraryChip(label = stringResource(type.labelRes()), selected = type in state.query.equipmentTypes, onClick = { actions.onToggleEquipmentType(type) }, role = Role.Checkbox)
                }
            }
            FilterSection(title = stringResource(R.string.w3_filter_difficulty)) {
                ExerciseDifficulty.entries.forEach { difficulty ->
                    LibraryChip(label = stringResource(difficulty.labelRes()), selected = difficulty in state.query.difficulties, onClick = { actions.onToggleDifficulty(difficulty) }, role = Role.Checkbox)
                }
            }
            FilterSection(title = stringResource(R.string.w3_filter_sort), modifier = Modifier.selectableGroup()) {
                ExerciseSort.entries.forEach { sort ->
                    LibraryChip(label = stringResource(sort.labelRes()), selected = state.query.sort == sort, onClick = { actions.onSort(sort) })
                }
            }
        }
        // Pinned under the scrolling sections so "show results" is always one tap away.
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .padding(horizontal = HrDimens.ScreenPaddingHorizontal)
                .navigationBarsPadding()
                .padding(top = 8.dp, bottom = 16.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = HrDimens.CtaHeight)
                    .clip(HrShapes.ButtonCta)
                    .border(1.dp, HrColors.Border, HrShapes.ButtonCta)
                    .clickable(role = Role.Button, onClick = onClear),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = stringResource(R.string.w3_library_clear), style = HrType.button, color = HrColors.TextMid)
            }
            Box(
                modifier = Modifier
                    .weight(1.6f)
                    .heightIn(min = HrDimens.CtaHeight)
                    .clip(HrShapes.ButtonCta)
                    .background(HrColors.AccentFill)
                    .clickable(role = Role.Button, onClick = onDismiss)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = pluralStringResource(R.plurals.w3_library_show_results, state.results.size, state.results.size),
                    style = HrType.button,
                    color = HrColors.OnAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterSection(title: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = title.overlineCase(), style = HrType.overline, color = HrColors.TextLow, modifier = Modifier.semantics { heading() })
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { content() }
    }
}
