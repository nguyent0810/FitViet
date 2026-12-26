package com.fitviet.app.ui.handbook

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.exercise.ExerciseLibraryActions
import com.fitviet.app.ui.exercise.ExerciseLibraryContent
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.PillShape

/** Redesign Gate 3d — migrated to Hr tokens on both tabs at once (rather than Exercises-only):
 * [HandbookScreen] is a single screen whose page background, back chip, title, tab row, and
 * empty-state text are shared by both tabs, so a token swap on only one tab would show a jarring
 * accent/surface change on tab switch under a header that didn't change. The Foods tab's own
 * drill-down destination, [HandbookFoodCategoryScreen], is deliberately left on legacy tokens.
 *
 * Gate 3d's plan-check (Phase 3) had flagged the handoff doc's "kiến thức món ăn" (food knowledge)
 * content as a candidate for absorption into Nutrition's own consolidated screen "in a later
 * phase." Phase 5 was that later phase, and it decided against absorbing it: per
 * `NutritionLibraryScreen`'s own Gate 5b-i doc, the library folded in a name-search-only food list
 * (Judgment Call A — name/kcal/macros, hidden entirely with no active query), but left the
 * by-category browsing, English names, and descriptions that only [HandbookFoodCategoryScreen]
 * offers. So [HandbookFoodCategoryScreen] staying on legacy tokens is now a closed scope decision,
 * not a pending migration — see [HandbookFoodCategoryScreen]'s own doc for the re-defer note. */
@Composable
fun HandbookScreen(
    viewModel: HandbookViewModel,
    // Redesign Phase 3b — Handbook dropped out of the bottom nav (see BottomNavBar's own doc), so
    // it's a real drill-in (reached from the Kế hoạch tab's "Thư viện bài tập" row) with its own
    // back affordance.
    onBack: () -> Unit,
    // Kept for the per-group route (still reachable by deep link / older back stacks); W3's tab no
    // longer shows group cards — the quick chips filter in place instead.
    @Suppress("UNUSED_PARAMETER") onMuscleGroupClick: (MuscleGroup) -> Unit,
    // Gate E7 — same drill-down shape, for the Foods tab's categories.
    onFoodCategoryClick: (String) -> Unit,
    // W3 — the Exercises tab lists exercises directly (search + filters), so a row opens its detail.
    onExerciseClick: (ExerciseEntity) -> Unit,
    // P1-7 — opens the "Tạo bài tập riêng" form.
    onCreateCustomExercise: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val libraryState by viewModel.library.state.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().background(HrColors.Bg)) {
        Column(
            modifier = Modifier.padding(start = HrDimens.ScreenPaddingHorizontal, end = HrDimens.ScreenPaddingHorizontal, top = 12.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HrBackChip(onClick = onBack)
                Text(
                    text = stringResource(R.string.handbook_title),
                    style = HrType.headlineM,
                    color = HrColors.TextHi,
                    modifier = Modifier.semantics { heading() },
                )
            }
            TabRow(selected = uiState.selectedTab, onSelect = viewModel::selectTab)
        }
        when (uiState.selectedTab) {
            HandbookTab.EXERCISES -> ExerciseLibraryContent(
                state = libraryState,
                actions = ExerciseLibraryActions.of(viewModel.library),
                onExerciseClick = onExerciseClick,
                onCreateCustom = onCreateCustomExercise,
            )
            HandbookTab.FOODS -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = HrDimens.ScreenPaddingHorizontal),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (uiState.foodsByCategory.isEmpty()) {
                    item { EmptyText(text = stringResource(R.string.handbook_foods_empty)) }
                } else {
                    items(uiState.foodsByCategory, key = { (category, _) -> "category-$category" }) { (category, count) ->
                        FoodCategoryCard(category = category, foodCount = count, onClick = { onFoodCategoryClick(category) })
                    }
                }
            }
        }
    }
}

@Composable
private fun TabRow(selected: HandbookTab, onSelect: (HandbookTab) -> Unit) {
    Row(modifier = Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TabChip(
            label = stringResource(R.string.handbook_tab_exercises),
            selected = selected == HandbookTab.EXERCISES,
            onClick = { onSelect(HandbookTab.EXERCISES) },
        )
        TabChip(
            label = stringResource(R.string.handbook_tab_foods),
            selected = selected == HandbookTab.FOODS,
            onClick = { onSelect(HandbookTab.FOODS) },
        )
    }
}

@Composable
private fun TabChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(PillShape)
            .background(if (selected) HrColors.AccentFill else HrColors.Surface)
            .border(1.dp, if (selected) HrColors.AccentFill else HrColors.Border, PillShape)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, style = HrType.labelM, color = if (selected) HrColors.OnAccent else HrColors.TextMid)
    }
}

@Composable
private fun EmptyText(text: String) {
    HrEmptyState(title = text, modifier = Modifier.padding(top = 8.dp))
}

/** Gate E7 — one card per ingredient category on the Foods tab. */
@Composable
private fun FoodCategoryCard(category: String, foodCount: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = category, style = HrType.labelL, color = HrColors.TextHi)
            Text(
                text = pluralStringResource(R.plurals.handbook_food_category_count, foodCount, foodCount),
                style = HrType.bodyXS,
                color = HrColors.TextLow,
            )
        }
        Icon(imageVector = FitVietIcons.ChevronRight, contentDescription = null, tint = HrColors.TextFaint, modifier = Modifier.size(18.dp))
    }
}

