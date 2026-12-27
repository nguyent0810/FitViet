package com.fitviet.app.ui.handbook

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.domain.ExerciseBrowse
import com.fitviet.app.domain.ExerciseDifficulty
import com.fitviet.app.domain.ExerciseSort
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.HrLoading
import com.fitviet.app.ui.common.SharedKeys
import com.fitviet.app.ui.common.hrSharedBounds
import com.fitviet.app.ui.common.musclemap.MuscleMapThumbnail
import com.fitviet.app.ui.common.musclemap.labelRes
import com.fitviet.app.ui.common.musclemap.regionList
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.ui.exercise.ExerciseLibraryActions
import com.fitviet.app.ui.exercise.ExerciseLibraryRow
import com.fitviet.app.ui.exercise.FilterButton
import com.fitviet.app.ui.exercise.LibraryChip
import com.fitviet.app.ui.exercise.LibraryFilterSheet
import com.fitviet.app.ui.exercise.labelRes
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.PillShape
import com.fitviet.app.util.labelRes

/**
 * r2-browse-groups — one muscle group, reached from a landing tile (container transform) or a Home
 * coach hint. A hero with the body map lit where the group works, a muscle sub-filter when the group
 * has several (Xô · Lưng giữa · Lưng dưới · Cầu vai inside Lưng), quick equipment and difficulty
 * chips that stay pinned while the list scrolls, a sort menu, and the exercise rows with thumbnails.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HandbookMuscleGroupScreen(
    viewModel: HandbookMuscleGroupViewModel,
    onBack: () -> Unit,
    onExerciseClick: (ExerciseEntity) -> Unit,
) {
    val state by viewModel.library.state.collectAsStateWithLifecycle()
    val header by viewModel.header.collectAsStateWithLifecycle()
    val group = viewModel.group
    val baseGroups = setOf(group)
    val actions = ExerciseLibraryActions.of(viewModel.library, keepGroups = baseGroups)
    val haptics = rememberHrHaptics()
    var showFilters by rememberSaveable { mutableStateOf(false) }
    val q = state.query
    val activeCount = (if (q.equipment.isNotEmpty()) 1 else 0) + (if (q.difficulties.isNotEmpty()) 1 else 0) +
        (if (q.patterns.isNotEmpty()) 1 else 0) + (if (q.equipmentTypes.isNotEmpty()) 1 else 0) +
        (if (q.sort != ExerciseSort.RECOMMENDED) 1 else 0)
    val filtered = q.equipment.isNotEmpty() || q.difficulties.isNotEmpty() || q.patterns.isNotEmpty() ||
        q.equipmentTypes.isNotEmpty() || header.selectedRegion != null
    val clearAll: () -> Unit = {
        actions.onClear()
        viewModel.selectRegion(null)
    }
    val listState = rememberLazyListState()
    // Keep the hero in view when a filter changes the list (the pinned chips stay where they are).
    LaunchedEffect(q.equipment, q.difficulties, q.sort, q.patterns, q.equipmentTypes, header.selectedRegion) {
        if (listState.firstVisibleItemIndex > HEADER_ITEMS) listState.scrollToItem(HEADER_ITEMS)
    }

    Column(modifier = Modifier.fillMaxSize().background(HrColors.Bg)) {
        Row(
            modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HrBackChip(onClick = onBack)
            Column {
                Text(text = stringResource(R.string.browse_library_title), style = HrType.bodyS, color = HrColors.TextLow)
                Text(
                    text = stringResource(group.labelRes()),
                    style = HrType.headlineM,
                    color = HrColors.TextHi,
                    modifier = Modifier.semantics { heading() },
                )
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "hero", contentType = "hero") {
                GroupHero(group = group, header = header, modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal))
            }
            if (header.regions.isNotEmpty()) {
                item(key = "regions", contentType = "regions") {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().selectableGroup(),
                        contentPadding = PaddingValues(horizontal = HrDimens.ScreenPaddingHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        item(key = "all") {
                            LibraryChip(
                                label = stringResource(R.string.browse_region_all),
                                selected = header.selectedRegion == null,
                                onClick = {
                                    if (header.selectedRegion != null) haptics.perform(HapticEvent.Tick)
                                    viewModel.selectRegion(null)
                                },
                            )
                        }
                        items(header.regions, key = { it.region.name }) { rc ->
                            val selected = header.selectedRegion == rc.region
                            LibraryChip(
                                label = "${stringResource(rc.region.labelRes())} · ${rc.count}",
                                selected = selected,
                                onClick = {
                                    haptics.perform(HapticEvent.Tick)
                                    viewModel.selectRegion(if (selected) null else rc.region)
                                },
                            )
                        }
                    }
                }
            } else {
                item(key = "regions", contentType = "regions") { Box(Modifier) }
            }
            stickyHeader(key = "filters", contentType = "filters") {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().background(HrColors.Bg),
                    contentPadding = PaddingValues(horizontal = HrDimens.ScreenPaddingHorizontal),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item(key = "sheet") {
                        FilterButton(activeCount = activeCount, onClick = { showFilters = true }, modifier = Modifier.padding(end = 2.dp))
                    }
                    // R2 — concrete equipment (main implement); the sheet adds movement patterns.
                    items(header.equipment, key = { "eq-${it.name}" }) { type ->
                        LibraryChip(
                            label = stringResource(type.labelRes()),
                            selected = type in q.equipmentTypes,
                            role = Role.Checkbox,
                            onClick = {
                                haptics.perform(HapticEvent.Tick)
                                actions.onToggleEquipmentType(type)
                            },
                        )
                    }
                    item(key = "divider") {
                        Box(Modifier.padding(horizontal = 4.dp).size(width = 1.dp, height = 20.dp).background(HrColors.Border))
                    }
                    items(ExerciseDifficulty.entries, key = { "lv-${it.name}" }) { level ->
                        LibraryChip(
                            label = stringResource(level.labelRes()),
                            selected = level in q.difficulties,
                            role = Role.Checkbox,
                            onClick = {
                                haptics.perform(HapticEvent.Tick)
                                actions.onToggleDifficulty(level)
                            },
                        )
                    }
                }
            }
            item(key = "count", contentType = "count") {
                CountSortRow(
                    count = state.results.size,
                    loading = state.isLoading,
                    sort = q.sort,
                    filtered = filtered,
                    onSort = { sort ->
                        if (sort != q.sort) haptics.perform(HapticEvent.Tick)
                        actions.onSort(sort)
                    },
                    onClear = clearAll,
                )
            }
            when {
                state.isLoading -> item(key = "loading") { HrLoading(modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal)) }
                state.results.isEmpty() -> item(key = "empty") {
                    HrEmptyState(
                        title = stringResource(R.string.w3_library_no_results),
                        body = stringResource(R.string.w3_library_no_results_body),
                        icon = FitVietIcons.Filter,
                        actionLabel = stringResource(R.string.w3_library_clear),
                        onAction = clearAll,
                    )
                }
                else -> items(state.results, key = { it.id }, contentType = { "exercise" }) { exercise ->
                    ExerciseLibraryRow(
                        exercise = exercise,
                        onClick = { onExerciseClick(exercise) },
                        modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal).animateItem(),
                    )
                }
            }
        }
    }

    if (showFilters) {
        LibraryFilterSheet(
            state = state,
            actions = actions,
            onClear = clearAll,
            showGroups = false,
            onDismiss = { showFilters = false },
        )
    }
}

/** Items before the pinned filter row: hero and the muscle chips (or their placeholder). */
private const val HEADER_ITEMS = 2

@Composable
private fun GroupHero(group: MuscleGroup, header: MuscleGroupHeaderState, modifier: Modifier = Modifier) {
    val muscles = regionList(header.namedRegions)
    val musclesText = muscles.ifEmpty { stringResource(R.string.browse_group_whole_body) }
    val mapCd = stringResource(R.string.browse_group_map_cd, musclesText)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .hrSharedBounds(SharedKeys.muscleGroup(group.name))
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .clip(HrShapes.CardSmall)
                .background(HrColors.SurfaceInput)
                .padding(horizontal = 10.dp, vertical = 12.dp)
                .clearAndSetSemantics { contentDescription = mapCd },
            contentAlignment = Alignment.Center,
        ) {
            MuscleMapThumbnail(levels = header.levels, background = HrColors.SurfaceInput, modifier = Modifier.height(132.dp))
        }
        Column(modifier = Modifier.weight(1f).semantics(mergeDescendants = true) { }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = header.totalInGroup.toString(), style = HrType.numericM, color = HrColors.Accent)
            Text(text = pluralStringResource(R.plurals.browse_exercise_unit, header.totalInGroup), style = HrType.labelS, color = HrColors.TextMid)
            Text(
                text = musclesText,
                style = HrType.bodyXS,
                color = HrColors.TextLow,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun CountSortRow(
    count: Int,
    loading: Boolean,
    sort: ExerciseSort,
    filtered: Boolean,
    onSort: (ExerciseSort) -> Unit,
    onClear: () -> Unit,
) {
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    val sortName = stringResource(sort.labelRes())
    val sortCd = stringResource(R.string.browse_sort_cd, sortName)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = HrDimens.ScreenPaddingHorizontal),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (loading) "" else pluralStringResource(R.plurals.w3_library_result_count, count, count),
            style = HrType.labelS,
            color = HrColors.TextLow,
            modifier = Modifier.weight(1f),
        )
        if (filtered) {
            Box(
                modifier = Modifier
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonSmall)
                    .clickable(role = Role.Button, onClick = onClear)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = stringResource(R.string.w3_library_clear), style = HrType.labelS, color = HrColors.Accent)
            }
        }
        Box {
            Row(
                modifier = Modifier
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(PillShape)
                    .clickable { menuOpen = true }
                    .clearAndSetSemantics {
                        contentDescription = sortCd
                        role = Role.DropdownList
                    }
                    .padding(start = 10.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(imageVector = FitVietIcons.Sort, contentDescription = null, tint = HrColors.TextMid, modifier = Modifier.size(16.dp))
                Text(text = stringResource(R.string.browse_sort_button, sortName), style = HrType.labelS, color = HrColors.TextMid, maxLines = 1)
                Icon(imageVector = FitVietIcons.ChevronDown, contentDescription = null, tint = HrColors.TextLow, modifier = Modifier.size(16.dp))
            }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                containerColor = HrColors.SurfaceRaised,
            ) {
                ExerciseSort.entries.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(option.labelRes()),
                                style = HrType.bodyM,
                                color = if (option == sort) HrColors.Accent else HrColors.TextHi,
                            )
                        },
                        trailingIcon = if (option == sort) {
                            { Icon(imageVector = FitVietIcons.Check, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(18.dp)) }
                        } else {
                            null
                        },
                        onClick = {
                            menuOpen = false
                            onSort(option)
                        },
                        modifier = Modifier.heightIn(min = Dimens.MinTouchTarget),
                    )
                }
            }
        }
    }
}
