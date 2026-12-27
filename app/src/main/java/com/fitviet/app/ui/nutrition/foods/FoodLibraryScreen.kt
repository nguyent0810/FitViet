package com.fitviet.app.ui.nutrition.foods

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.fitviet.app.data.local.entity.FoodEntity
import com.fitviet.app.domain.FoodGroupKind
import com.fitviet.app.domain.FoodGroupSummary
import com.fitviet.app.domain.FoodTraitKind
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.HrLoading
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.ui.common.SharedKeys
import com.fitviet.app.ui.common.hrSharedBounds
import com.fitviet.app.ui.common.overlineCase
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.ui.common.tileColumns
import com.fitviet.app.ui.common.tileRows
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType

private val TileMinWidth = 150.dp
private val TileSpacing = 10.dp

/**
 * r2-browse-groups — Dinh dưỡng › "Thực phẩm & món Việt". The 463 bundled foods by group, in two
 * sections: Vietnamese dishes (cơm, phở/bún/mì, canh…) and ingredients (thịt, cá, rau…), plus the
 * user's own foods when there are any. Each tile shows the group's pictogram, how many foods it
 * holds and what it is like (from the group's median per 100 g). Typing searches every food by name,
 * accent-insensitive; "+" on a result opens the portion sheet to log it in a meal today.
 */
@Composable
fun FoodLibraryScreen(
    viewModel: FoodLibraryViewModel,
    onBack: () -> Unit,
    onOpenGroup: (category: String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val messenger = LocalHrMessenger.current
    val haptics = rememberHrHaptics()
    var portionFood by remember { mutableStateOf<FoodEntity?>(null) }
    FoodLibraryEventsEffect(viewModel.logger, messenger, onConfirm = { haptics.perform(HapticEvent.Confirm) })

    Column(modifier = Modifier.fillMaxSize().background(HrColors.Bg)) {
        Column(
            modifier = Modifier.padding(start = HrDimens.ScreenPaddingHorizontal, end = HrDimens.ScreenPaddingHorizontal, top = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HrBackChip(onClick = onBack)
                Text(
                    text = stringResource(R.string.foods_library_title),
                    style = HrType.headlineM,
                    color = HrColors.TextHi,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
            }
            FoodSearchField(initialText = state.query, onTextChange = viewModel::setQuery)
        }
        val groups = state.groups
        when {
            groups == null -> HrLoading(modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal))
            state.isSearching -> SearchResults(
                state = state,
                onAdd = { portionFood = it },
                onClear = { viewModel.setQuery("") },
            )
            groups.isEmpty() -> HrEmptyState(title = stringResource(R.string.foods_empty), icon = FitVietIcons.Bowl)
            else -> GroupGrid(
                groups = groups,
                onOpen = { summary ->
                    haptics.perform(HapticEvent.Tick)
                    onOpenGroup(summary.category)
                },
            )
        }
    }

    portionFood?.let { food ->
        FoodPortionSheet(food = food, logger = viewModel.logger, onDismiss = { portionFood = null })
    }
}

@Composable
private fun GroupGrid(groups: List<FoodGroupSummary>, onOpen: (FoodGroupSummary) -> Unit) {
    val pad = HrDimens.ScreenPaddingHorizontal
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = tileColumns(maxWidth - pad * 2, TileMinWidth, TileSpacing)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(TileSpacing),
        ) {
            listOf(
                FoodGroupKind.MINE to R.string.foods_section_mine,
                FoodGroupKind.DISH to R.string.foods_section_dishes,
                FoodGroupKind.INGREDIENT to R.string.foods_section_ingredients,
            ).forEach { (kind, title) ->
                val section = groups.filter { it.kind == kind }
                if (section.isNotEmpty()) groupSection(kind, title, section, columns, pad, onOpen)
            }
        }
    }
}

private fun LazyListScope.groupSection(
    kind: FoodGroupKind,
    title: Int,
    section: List<FoodGroupSummary>,
    columns: Int,
    pad: androidx.compose.ui.unit.Dp,
    onOpen: (FoodGroupSummary) -> Unit,
) {
    item(key = "header-${kind.name}", contentType = "header") {
        SectionHeader(title = stringResource(title), count = section.sumOf { it.count }, kind = kind, modifier = Modifier.padding(horizontal = pad))
    }
    tileRows(items = section, columns = columns, key = { it.category }, horizontalPadding = pad, spacing = TileSpacing) { summary, modifier ->
        FoodGroupTile(summary = summary, onClick = { onOpen(summary) }, modifier = modifier)
    }
}

@Composable
private fun SectionHeader(title: String, count: Int, kind: FoodGroupKind, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 10.dp).semantics(mergeDescendants = true) { heading() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = title.overlineCase(), style = HrType.overline, color = HrColors.TextLow)
        Spacer(Modifier.size(width = 3.dp, height = 3.dp).clip(CircleShape).background(HrColors.TextFaint))
        Text(text = foodGroupCount(kind, count), style = HrType.caption, color = HrColors.TextFaint)
    }
}

/**
 * A food group: pictogram, name, count, then what the group is like ("Giàu đạm", "~23 g/100 g").
 * TalkBack: "Thịt, 31 thực phẩm, Giàu đạm, khoảng 23 gam mỗi 100 gam".
 */
@Composable
private fun FoodGroupTile(summary: FoodGroupSummary, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val name = foodGroupName(summary.category)
    val count = summary.countText()
    val cd = stringResource(R.string.foods_tile_cd, name, count, summary.trait.spoken())
    Column(
        modifier = modifier
            .hrSharedBounds(SharedKeys.foodGroup(summary.category))
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .pressScale(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = cd
                role = Role.Button
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        FoodGroupBadge(group = summary.group, size = 40.dp, iconSize = 22.dp)
        Spacer(Modifier.height(6.dp))
        Text(text = name, style = HrType.labelL, color = HrColors.TextHi, maxLines = 3, overflow = TextOverflow.Ellipsis)
        Text(text = count, style = HrType.bodyXS, color = HrColors.TextLow, maxLines = 1)
        Spacer(Modifier.weight(1f).height(6.dp))
        // A plain "Năng lượng" says less than "Giàu đạm", so it doesn't get the accent.
        val traitColor = if (summary.trait.kind == FoodTraitKind.TYPICAL) HrColors.TextLow else HrColors.Accent
        Text(text = summary.trait.label(), style = HrType.labelXS, color = traitColor, maxLines = 2, modifier = Modifier.padding(top = 6.dp))
        Text(text = summary.trait.valueText(), style = HrType.caption, color = HrColors.TextMid, maxLines = 2)
    }
}

@Composable
private fun SearchResults(state: FoodLibraryUiState, onAdd: (FoodEntity) -> Unit, onClear: () -> Unit) {
    if (state.results.isEmpty()) {
        HrEmptyState(
            title = stringResource(R.string.foods_no_results_title, state.query.trim()),
            body = stringResource(R.string.foods_no_results_body),
            icon = FitVietIcons.Search,
            actionLabel = stringResource(R.string.w3b_library_clear_search),
            onAction = onClear,
        )
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = HrDimens.ScreenPaddingHorizontal, end = HrDimens.ScreenPaddingHorizontal, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "count", contentType = "count") {
            Text(
                text = pluralStringResource(R.plurals.foods_result_count, state.results.size, state.results.size),
                style = HrType.labelS,
                color = HrColors.TextLow,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        }
        items(state.results, key = { it.id }, contentType = { "food" }) { food ->
            FoodBrowseRow(food = food, onAdd = { onAdd(food) }, groupLabel = foodGroupName(food.category), modifier = Modifier.fillMaxWidth())
        }
    }
}
