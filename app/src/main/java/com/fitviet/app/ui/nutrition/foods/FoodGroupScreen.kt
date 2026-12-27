package com.fitviet.app.ui.nutrition.foods

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.FoodEntity
import com.fitviet.app.domain.FoodGroupSummary
import com.fitviet.app.domain.FoodSort
import com.fitviet.app.domain.FoodTraitKind
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.HrLoading
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.ui.common.SharedKeys
import com.fitviet.app.ui.common.hrSharedBounds
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.ui.exercise.LibraryChip
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType

private fun FoodSort.labelRes(): Int = when (this) {
    FoodSort.NAME -> R.string.foods_sort_name
    FoodSort.KCAL_ASC -> R.string.foods_sort_kcal
    FoodSort.PROTEIN_DESC -> R.string.foods_sort_protein
}

/**
 * r2-browse-groups — one food group (container transform from its tile): a hero with the pictogram,
 * count and characteristic, sort chips (tên / ít calo / nhiều đạm, pinned while scrolling) and the
 * foods with their nutrients per 100 g. "+" opens the portion sheet to log the food in a meal today.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FoodGroupScreen(viewModel: FoodGroupViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val messenger = LocalHrMessenger.current
    val haptics = rememberHrHaptics()
    var portionFood by remember { mutableStateOf<FoodEntity?>(null) }
    FoodLibraryEventsEffect(viewModel.logger, messenger, onConfirm = { haptics.perform(HapticEvent.Confirm) })
    val listState = rememberLazyListState()
    LaunchedEffect(state.sort) { if (listState.firstVisibleItemIndex > 1) listState.scrollToItem(1) }
    val name = foodGroupName(viewModel.category)

    Column(modifier = Modifier.fillMaxSize().background(HrColors.Bg)) {
        Row(
            modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HrBackChip(onClick = onBack)
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.foods_library_title), style = HrType.bodyS, color = HrColors.TextLow, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = name,
                    style = HrType.headlineM,
                    color = HrColors.TextHi,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
            }
        }
        when {
            state.isLoading -> HrLoading(modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal))
            state.foods.isEmpty() -> HrEmptyState(title = stringResource(R.string.foods_group_empty), icon = FitVietIcons.Bowl)
            else -> LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.summary?.let { summary ->
                    item(key = "hero", contentType = "hero") {
                        GroupHero(summary = summary, modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal))
                    }
                }
                stickyHeader(key = "sort", contentType = "sort") {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().background(HrColors.Bg).selectableGroup(),
                        contentPadding = PaddingValues(horizontal = HrDimens.ScreenPaddingHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(FoodSort.entries, key = { it.name }) { sort ->
                            LibraryChip(
                                label = stringResource(sort.labelRes()),
                                selected = state.sort == sort,
                                onClick = {
                                    if (state.sort != sort) haptics.perform(HapticEvent.Tick)
                                    viewModel.setSort(sort)
                                },
                            )
                        }
                    }
                }
                items(state.foods, key = { it.id }, contentType = { "food" }) { food ->
                    FoodBrowseRow(
                        food = food,
                        sort = state.sort,
                        onAdd = { portionFood = food },
                        modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal).animateItem(),
                    )
                }
            }
        }
    }

    portionFood?.let { food ->
        FoodPortionSheet(food = food, logger = viewModel.logger, onDismiss = { portionFood = null })
    }
}

@Composable
private fun GroupHero(summary: FoodGroupSummary, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .hrSharedBounds(SharedKeys.foodGroup(summary.category))
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .semantics(mergeDescendants = true) { }
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FoodGroupBadge(group = summary.group, size = 64.dp, iconSize = 34.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = summary.countText(), style = HrType.titleM, color = HrColors.TextHi)
            Text(
                text = summary.trait.label(),
                style = HrType.labelS,
                color = if (summary.trait.kind == FoodTraitKind.TYPICAL) HrColors.TextMid else HrColors.Accent,
            )
            Text(text = summary.trait.valueText(), style = HrType.bodyXS, color = HrColors.TextLow)
            Text(
                text = stringResource(R.string.foods_hero_median_note),
                style = HrType.caption,
                color = HrColors.TextFaint,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}
