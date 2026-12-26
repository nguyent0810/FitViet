package com.fitviet.app.ui.diary

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.ui.common.overlineCase
import com.fitviet.app.domain.ActivityHeatmap
import com.fitviet.app.domain.HeatDay
import com.fitviet.app.domain.MuscleMapData
import com.fitviet.app.domain.MuscleMapMode
import com.fitviet.app.domain.MuscleRegion
import com.fitviet.app.domain.Recency
import com.fitviet.app.ui.common.charts.HeatCalendar
import com.fitviet.app.ui.common.charts.HeatLegend
import com.fitviet.app.ui.common.charts.HeatRamp
import com.fitviet.app.ui.common.musclemap.MuscleBodyMap
import com.fitviet.app.ui.common.musclemap.MuscleRegionChips
import com.fitviet.app.ui.common.musclemap.labelRes
import com.fitviet.app.ui.common.musclemap.regionList
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.formatVi
import com.fitviet.app.util.longLabelRes
import java.time.LocalDate

/** At most this many muscle names in one insight sentence. */
private const val INSIGHT_NAME_LIMIT = 4

// ---------------------------------------------------------------- Heat calendar (W2-H)

/**
 * "Lịch tập 52 tuần": the heat calendar, a read-out of the tapped day and one summary sentence.
 * Shown even before the first session: an empty grid invites filling it.
 */
@Composable
internal fun HeatCalendarCard(heatmap: ActivityHeatmap, selectedDate: LocalDate?, onSelectDay: (LocalDate) -> Unit) {
    val summary = heatSummary(heatmap)
    CardColumn {
        CardTitle(text = stringResource(R.string.w2h_heat_title))
        HeatCalendar(
            heatmap = heatmap,
            selectedDate = selectedDate,
            onSelectDay = onSelectDay,
            description = stringResource(R.string.w2h_heat_cd, summary),
        )
        val day = selectedDate?.let { heatmap.day(it) }
        if (day != null) HeatDayReadout(day) else {
            Text(text = stringResource(R.string.w2h_heat_hint), style = HrType.bodyXS, color = HrColors.TextLow)
        }
        HeatInsight(text = summary)
    }
}

@Composable
private fun heatSummary(heatmap: ActivityHeatmap): String {
    if (heatmap.isEmpty) return stringResource(R.string.w2h_heat_empty)
    val parts = mutableListOf(pluralStringResource(R.plurals.w2h_heat_active_days, heatmap.activeDays, heatmap.activeDays))
    heatmap.busiestMonth?.let { month ->
        parts += stringResource(
            R.string.w2h_heat_busiest,
            stringResource(R.string.w2h_month_year, month.monthValue, month.year),
            pluralStringResource(R.plurals.w2h_days, heatmap.busiestMonthDays, heatmap.busiestMonthDays),
        )
    }
    if (heatmap.longestWeekRun >= 2) parts += pluralStringResource(R.plurals.w2h_heat_week_run, heatmap.longestWeekRun, heatmap.longestWeekRun)
    return parts.joinToString(" ")
}

@Composable
private fun HeatDayReadout(day: HeatDay) {
    val date = stringResource(R.string.w2h_heat_day_date, stringResource(day.date.dayOfWeek.longLabelRes()), day.date.dayOfMonth, day.date.monthValue, day.date.year)
    val detail = if (day.sessions == 0) {
        stringResource(R.string.w2h_heat_day_rest)
    } else {
        pluralStringResource(R.plurals.w2h_heat_day_sessions, day.sessions, day.sessions) +
            if (day.volumeKg > 0) " · " + stringResource(R.string.progress_kg, formatVi(day.volumeKg)) else ""
    }
    val ramp = HeatRamp.colors(HrColors.palette)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(12.dp).clip(HrShapes.ButtonSmall).background(ramp[day.level]))
        Text(text = date, style = HrType.labelM, color = HrColors.TextHi, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(text = detail, style = HrType.labelS, color = if (day.sessions > 0) HrColors.Accent else HrColors.TextLow, maxLines = 1)
    }
}

@Composable
private fun HeatInsight(text: String) {
    Text(
        text = text,
        style = HrType.bodyS,
        color = HrColors.TextMid,
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.ButtonSmall)
            .background(HrColors.SurfaceInput)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    )
}

// ---------------------------------------------------------------- Muscle map (W2-H)

/**
 * "Cân bằng nhóm cơ" as a body map: colour by sets in the range or by how recently each muscle was
 * trained; tap a muscle (on the figure or in the list) to see the exercises behind it.
 */
@Composable
internal fun MuscleMapCard(
    data: MuscleMapData,
    mode: MuscleMapMode,
    onModeChange: (MuscleMapMode) -> Unit,
    selected: MuscleRegion?,
    onSelect: (MuscleRegion?) -> Unit,
    onOpenExercise: (Long) -> Unit,
) {
    val levels = MuscleRegion.entries.associateWith { data.level(it, mode) }
    val insight = muscleInsight(data, mode)
    CardColumn {
        CardTitle(text = stringResource(R.string.progress_muscle_title))
        if (data.isEmpty) {
            Text(text = stringResource(R.string.progress_muscle_empty), style = HrType.bodyS, color = HrColors.TextLow)
        } else {
            ModeSwitch(mode = mode, onModeChange = onModeChange)
        }
        MuscleBodyMap(
            levels = levels,
            description = stringResource(R.string.w2h_map_cd, insight),
            selected = selected,
            onSelect = if (data.isEmpty) null else onSelect,
            modifier = Modifier.widthIn(max = 420.dp).align(Alignment.CenterHorizontally),
        )
        if (data.isEmpty) return@CardColumn
        HeatLegend(
            ramp = HeatRamp.colors(HrColors.palette),
            lowLabel = stringResource(if (mode == MuscleMapMode.SETS) R.string.w2h_legend_sets_low else R.string.w2h_legend_recency_low),
            highLabel = stringResource(if (mode == MuscleMapMode.SETS) R.string.w2h_legend_sets_high else R.string.w2h_legend_recency_high),
        )
        AnimatedVisibility(
            visible = selected != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            if (selected != null) RegionPanel(data = data, region = selected, level = levels[selected] ?: 0, onClose = { onSelect(null) }, onOpenExercise = onOpenExercise)
        }
        if (selected == null) Text(text = stringResource(R.string.w2h_map_hint), style = HrType.bodyXS, color = HrColors.TextLow)
        HeatInsight(text = insight)
        MuscleRegionChips(data = data, levels = levels, selected = selected, onSelect = onSelect)
    }
}

@Composable
private fun muscleInsight(data: MuscleMapData, mode: MuscleMapMode): String {
    if (data.isEmpty) return stringResource(R.string.progress_muscle_empty)
    return when (mode) {
        MuscleMapMode.SETS -> {
            val top = data.ranked.first()
            val topText = stringResource(
                R.string.w2h_muscle_top,
                stringResource(top.region.labelRes()),
                pluralStringResource(R.plurals.progress_sets_count, top.sets, top.sets),
            )
            val gap = data.untrained
            val gapText = if (gap.isEmpty()) stringResource(R.string.w2h_muscle_all_done) else stringResource(R.string.w2h_muscle_gap, cappedList(gap))
            "$topText $gapText"
        }
        MuscleMapMode.RECENCY -> {
            val stale = MuscleRegion.entries.filter { data.recency(it) == Recency.OVER_A_WEEK || data.recency(it) == Recency.NOT_IN_RANGE }
            if (stale.isEmpty()) stringResource(R.string.w2h_muscle_fresh) else stringResource(R.string.w2h_muscle_stale, cappedList(stale))
        }
    }
}

@Composable
private fun cappedList(regions: List<MuscleRegion>): String {
    val shown = regions.take(INSIGHT_NAME_LIMIT)
    val rest = regions.size - shown.size
    return if (rest > 0) pluralStringResource(R.plurals.w2h_and_more, rest, regionList(shown), rest) else regionList(shown)
}

/** Two-segment switch: "Số set" | "Lần tập gần nhất". */
@Composable
private fun ModeSwitch(mode: MuscleMapMode, onModeChange: (MuscleMapMode) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.ButtonSmall)
            .background(HrColors.SurfaceInput)
            .padding(3.dp)
            .selectableGroup(),
    ) {
        listOf(MuscleMapMode.SETS to R.string.w2h_mode_sets, MuscleMapMode.RECENCY to R.string.w2h_mode_recency).forEach { (value, label) ->
            val isSelected = value == mode
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .clip(HrShapes.ButtonSmall)
                    .background(if (isSelected) HrColors.Surface else HrColors.SurfaceInput)
                    .then(if (isSelected) Modifier.border(1.dp, HrColors.BorderSoft, HrShapes.ButtonSmall) else Modifier)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onModeChange(value) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(label),
                    style = HrType.labelS,
                    color = if (isSelected) HrColors.TextHi else HrColors.TextLow,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun RegionPanel(data: MuscleMapData, region: MuscleRegion, level: Int, onClose: () -> Unit, onOpenExercise: (Long) -> Unit) {
    val load = data.load(region)
    val ramp = HeatRamp.colors(HrColors.palette)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.ButtonSmall)
            .background(HrColors.SurfaceInput)
            .border(1.dp, HrColors.BorderAccentDim, HrShapes.ButtonSmall)
            .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(ramp[level.coerceIn(0, 4)]))
            Text(
                text = stringResource(region.labelRes()),
                style = HrType.labelL,
                color = HrColors.TextHi,
                modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (load.sets > 0) {
                Text(text = pluralStringResource(R.plurals.progress_sets_count, load.sets, load.sets), style = HrType.labelM, color = HrColors.Accent)
            }
            Box(
                modifier = Modifier
                    .size(Dimens.MinTouchTarget)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClickLabel = stringResource(R.string.w2h_region_close), onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = FitVietIcons.Close, contentDescription = stringResource(R.string.w2h_region_close), tint = HrColors.TextLow, modifier = Modifier.size(18.dp))
            }
        }
        if (load.sets == 0) {
            Text(text = stringResource(R.string.w2h_region_untrained), style = HrType.bodyS, color = HrColors.TextLow, modifier = Modifier.padding(end = 10.dp, bottom = 4.dp))
            return@Column
        }
        Text(
            text = stringResource(R.string.w2h_region_last, stringResource(data.recency(region).labelRes())),
            style = HrType.bodyXS,
            color = HrColors.TextLow,
        )
        Text(
            text = stringResource(R.string.w2h_region_exercises).overlineCase(),
            style = HrType.overline,
            color = HrColors.TextFaint,
            modifier = Modifier.padding(top = 8.dp),
        )
        load.exercises.take(5).forEach { exercise ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonSmall)
                    .clickable(role = Role.Button, onClickLabel = stringResource(R.string.w2h_region_open_exercise)) { onOpenExercise(exercise.exerciseId) }
                    .semantics(mergeDescendants = true) {}
                    .padding(end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = exercise.name.ifBlank { stringResource(R.string.w2h_exercise_deleted) },
                    style = HrType.bodyM,
                    color = HrColors.TextHi,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(text = pluralStringResource(R.plurals.progress_sets_count, exercise.sets, exercise.sets), style = HrType.labelS, color = HrColors.TextLow)
                Icon(imageVector = FitVietIcons.ChevronRight, contentDescription = null, tint = HrColors.TextFaint, modifier = Modifier.size(16.dp))
            }
        }
    }
}
