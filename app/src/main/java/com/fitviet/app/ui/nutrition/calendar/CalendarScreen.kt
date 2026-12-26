package com.fitviet.app.ui.nutrition.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.HrLoading
import com.fitviet.app.ui.icons.FitVietIcons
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

/** Redesign Gate 5d — token re-skin: legacy `Accent`/`SurfaceCard`/`CardBorder`/`Anton`/
 * `MaterialTheme.typography` tokens replaced with `HrColors`/`HrDisplay`/`HrBody`/`HrShapes`/
 * `HrDimens`, `HrBackChip` swapped in for the inline back-chip `Box`.
 *
 * Not a pure token swap — two call-site changes ride along, same reasoning `PlanScreen`'s own
 * Gate 5d doc comment gives for its own analogous changes:
 * - The week-average card's interior padding moved off the legacy `Dimens.CardPaddingLarge` (20dp)
 *   onto a raw 16dp, matching `RecipeDetailScreen`/`NutritionLibraryScreen`/`ProgramsListScreen`'s
 *   `CardRegular` cards (the 15-16dp modal value — not universal, e.g. `WorkoutStraightScreens`'s
 *   deliberately-emphasized active-set card is 18dp).
 * - The day-row `LazyColumn`'s gap moved off `Dimens.ListGapLarge` (12dp) onto a raw 10dp, matching
 *   `PlanScreen`'s own identical change and `HandbookScreen`/`HandbookMuscleGroupScreen`'s list gap
 *   (again the modal value, not universal — e.g. `RecipeDetailScreen`'s own list is 14dp). */
@Composable
fun CalendarScreen(viewModel: CalendarViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().background(HrColors.Bg)) {
        Row(
            modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HrBackChip(onClick = onBack)
            Text(
                text = stringResource(R.string.nutrition_calendar_title),
                style = HrType.headlineM,
                color = HrColors.TextHi,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
        }

        when {
            !uiState.isLoaded -> HrLoading(modifier = Modifier.fillMaxWidth().padding(HrDimens.ScreenPaddingHorizontal))
            !uiState.hasActivePlan -> HrEmptyState(
                title = stringResource(R.string.w3b_plan_empty_title),
                body = stringResource(R.string.w3b_plan_empty_body),
                icon = FitVietIcons.Calendar,
                actionLabel = stringResource(R.string.w3b_plan_empty_back),
                onAction = onBack,
                modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 24.dp),
            )
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = HrDimens.ScreenPaddingHorizontal, end = HrDimens.ScreenPaddingHorizontal, bottom = 16.dp),
                // Raw 10.dp, matching PlanScreen's own list gap.
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "average") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(HrShapes.CardRegular)
                            .background(HrColors.Surface)
                            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
                            .semantics(mergeDescendants = true) { }
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(text = stringResource(R.string.nutrition_calendar_week_average), style = HrType.labelXS, color = HrColors.TextLow)
                        Text(
                            text = stringResource(R.string.nutrition_meal_kcal, formatVi(uiState.weekAverageKcal)),
                            style = HrType.numericM,
                            color = HrColors.Accent,
                        )
                    }
                }
                item(key = "week-header") {
                    Text(
                        text = stringResource(R.string.nutrition_calendar_week),
                        style = HrType.titleS,
                        color = HrColors.TextHi,
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp).semantics { heading() },
                    )
                }
                items(uiState.days, key = { it.dayId }) { day ->
                    CalendarDayRow(day = day)
                }
            }
        }
    }
}

@Composable
private fun CalendarDayRow(day: CalendarDayUiItem) {
    val longDay = stringResource(DayOfWeek.of(day.dayOfWeek).longLabelRes())
    val kcal = stringResource(R.string.nutrition_meal_kcal, formatVi(day.totalKcal))
    val cd = if (day.isToday) stringResource(R.string.w3b_calendar_day_today_cd, longDay, kcal) else stringResource(R.string.w3b_calendar_day_cd, longDay, kcal)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(if (day.isToday) HrColors.SurfaceAccent else HrColors.Surface)
            .border(
                if (day.isToday) Dimens.SelectedBorderWidth else Dimens.IdleBorderWidth,
                if (day.isToday) HrColors.Accent else HrColors.Border,
                HrShapes.CardRegular,
            )
            .semantics(mergeDescendants = true) { contentDescription = cd }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text = stringResource(DayOfWeek.of(day.dayOfWeek).shortLabelRes()), style = HrType.labelL, color = HrColors.TextHi)
            if (day.isToday) {
                Box(modifier = Modifier.clip(PillShape).background(HrColors.AccentFill).padding(horizontal = 8.dp, vertical = 3.dp)) {
                    Text(text = stringResource(R.string.nutrition_calendar_today), style = HrType.labelXS, color = HrColors.OnAccent)
                }
            }
        }
        Text(text = kcal, style = HrType.labelM, color = HrColors.Accent, maxLines = 1, softWrap = false)
    }
}
