package com.fitviet.app.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.WorkoutSessionEntity
import com.fitviet.app.domain.ActivityHeatmap
import com.fitviet.app.domain.CalendarDayCell
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.charts.HeatCalendar
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.formatVi
import com.fitviet.app.util.labelRes
import com.fitviet.app.util.sessionLabelText
import com.fitviet.app.util.shortLabelRes
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

private val MONDAY_FIRST_WEEK = listOf(
    DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY,
    DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutCalendarScreen(viewModel: WorkoutCalendarViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedDate = uiState.selectedDate

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HrColors.Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(Dimens.SectionGapLarge),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HrBackChip(onClick = onBack)
            Text(text = stringResource(R.string.calendar_title), style = HrType.headlineM, color = HrColors.TextHi)
        }
        MonthNavigator(month = uiState.month, onPrevious = viewModel::previousMonth, onNext = viewModel::nextMonth)
        WeekdayHeader()
        MonthGrid(days = uiState.days, onSelect = viewModel::selectDay)
        // A month with no completed session is just a grid of plain dates — say so, instead of
        // leaving the user to wonder whether the highlights failed to load. `days` is empty only
        // for the pre-load placeholder state, which shows nothing.
        if (uiState.days.isNotEmpty() && uiState.days.none { it.isCurrentMonth && it.hasCompletedSession }) {
            Text(
                text = stringResource(R.string.calendar_month_empty),
                style = HrType.bodyS,
                color = HrColors.TextLow,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        uiState.heatmap?.let { heatmap -> CalendarHeatSection(heatmap = heatmap, selectedDate = selectedDate, onSelectDay = viewModel::selectDay) }
    }

    if (selectedDate != null) {
        DaySessionsSheet(date = selectedDate, sessions = uiState.selectedDaySessions, onDismiss = viewModel::dismissDay)
    }
}

@Composable
private fun SquareIconButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(Dimens.MinTouchTarget)
            .clip(HrShapes.CardSmall)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardSmall)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = HrColors.TextMid, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun MonthNavigator(month: YearMonth, onPrevious: () -> Unit, onNext: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SquareIconButton(icon = FitVietIcons.ChevronLeft, label = stringResource(R.string.r2cr_calendar_prev_month), onClick = onPrevious)
        Text(
            text = stringResource(R.string.calendar_month_year, stringResource(month.month.labelRes()), month.year),
            style = HrType.button,
            color = HrColors.TextHi,
        )
        SquareIconButton(icon = FitVietIcons.ChevronRight, label = stringResource(R.string.r2cr_calendar_next_month), onClick = onNext)
    }
}

@Composable
private fun WeekdayHeader() {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        MONDAY_FIRST_WEEK.forEach { day ->
            Text(
                text = stringResource(day.shortLabelRes()),
                style = HrType.labelXS,
                color = HrColors.TextFaint,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MonthGrid(days: List<CalendarDayCell>, onSelect: (LocalDate) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        days.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEach { cell -> DayCell(cell = cell, onSelect = onSelect) }
            }
        }
    }
}

// A RowScope extension (not a plain function called from inside a Row) so `Modifier.weight()`
// below resolves to the real RowScope member — a bare top-level function wouldn't have the
// RowScope receiver in scope, even when called lexically inside a Row's content lambda.
@Composable
private fun RowScope.DayCell(cell: CalendarDayCell, onSelect: (LocalDate) -> Unit) {
    // Not `remember`ed — see DiaryScreen's DayStrip for why "today" must be recomputed each
    // recomposition rather than frozen at whatever date the screen first opened on.
    val isToday = cell.date == LocalDate.now()
    val trained = stringResource(R.string.r2cr_calendar_day_trained)
    Column(
        modifier = Modifier
            .weight(1f)
            .heightIn(min = Dimens.MinTouchTarget)
            .clickable(enabled = cell.isCurrentMonth, role = Role.Button) { onSelect(cell.date) }
            // r2-craft-rest: TalkBack hears "26, có buổi tập, nút" instead of a bare "26".
            .semantics(mergeDescendants = true) {
                if (cell.hasCompletedSession) stateDescription = trained
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (cell.hasCompletedSession) HrColors.SurfaceAccent else Color.Transparent)
                .border(
                    width = if (isToday) Dimens.SelectedBorderWidth else 0.dp,
                    color = if (isToday) HrColors.Accent else Color.Transparent,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = cell.date.dayOfMonth.toString(),
                style = HrType.bodyM,
                color = when {
                    !cell.isCurrentMonth -> HrColors.TextFaint
                    cell.hasCompletedSession -> HrColors.Accent
                    else -> HrColors.TextMid
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DaySessionsSheet(date: LocalDate, sessions: List<WorkoutSessionEntity>, onDismiss: () -> Unit) {
    // Fully expanded from the start: at half height the bottom actions sit under the navigation bar.
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = HrColors.Surface) {
        Column(
            modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "${stringResource(date.dayOfWeek.shortLabelRes())} · ${date.dayOfMonth}/${date.monthValue}/${date.year}",
                style = HrType.button,
                color = HrColors.TextHi,
            )
            if (sessions.isEmpty()) {
                Text(text = stringResource(R.string.calendar_no_sessions), style = HrType.bodyS, color = HrColors.TextLow)
            } else {
                // A day's session count is unbounded (full history) — bound with a max height +
                // its own scroll so a rare heavy day can't push entries past the sheet's bottom.
                Column(
                    modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    sessions.forEach { session ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(HrShapes.CardSmall)
                                .background(HrColors.SurfaceInput)
                                .border(1.dp, HrColors.Border, HrShapes.CardSmall)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(text = sessionLabelText(session.dayLabel), style = HrType.labelL, color = HrColors.TextHi)
                            Text(
                                text = stringResource(
                                    R.string.diary_recent_meta,
                                    (session.durationSeconds / 60).toString(),
                                    formatVi(session.totalVolumeKg),
                                ),
                                style = HrType.bodyS,
                                color = HrColors.TextLow,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** W2-H — the whole year at a glance under the month grid; tapping a square opens that day. */
@Composable
private fun CalendarHeatSection(heatmap: ActivityHeatmap, selectedDate: LocalDate?, onSelectDay: (LocalDate) -> Unit) {
    val active = pluralStringResource(R.plurals.w2h_heat_active_days, heatmap.activeDays, heatmap.activeDays)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text = stringResource(R.string.w2h_heat_title), style = HrType.labelL, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })
        HeatCalendar(
            heatmap = heatmap,
            selectedDate = selectedDate,
            onSelectDay = onSelectDay,
            description = stringResource(R.string.w2h_heat_cd, if (heatmap.isEmpty) stringResource(R.string.w2h_heat_empty) else active),
        )
        Text(
            text = if (heatmap.isEmpty) stringResource(R.string.w2h_heat_empty) else active + " " + stringResource(R.string.w2h_heat_hint),
            style = HrType.bodyXS,
            color = HrColors.TextLow,
        )
    }
}
