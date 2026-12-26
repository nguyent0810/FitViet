package com.fitviet.app.ui.common.musclemap

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.domain.MuscleMapCalculator
import com.fitviet.app.domain.MuscleMapData
import com.fitviet.app.domain.MuscleRegion
import com.fitviet.app.domain.Recency
import com.fitviet.app.ui.common.charts.HeatRamp
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType

@StringRes
fun MuscleRegion.labelRes(): Int = when (this) {
    MuscleRegion.CHEST -> R.string.w2h_region_chest
    MuscleRegion.FRONT_DELTS -> R.string.w2h_region_front_delts
    MuscleRegion.SIDE_DELTS -> R.string.w2h_region_side_delts
    MuscleRegion.REAR_DELTS -> R.string.w2h_region_rear_delts
    MuscleRegion.TRAPS -> R.string.w2h_region_traps
    MuscleRegion.LATS -> R.string.w2h_region_lats
    MuscleRegion.MID_BACK -> R.string.w2h_region_mid_back
    MuscleRegion.LOWER_BACK -> R.string.w2h_region_lower_back
    MuscleRegion.BICEPS -> R.string.w2h_region_biceps
    MuscleRegion.TRICEPS -> R.string.w2h_region_triceps
    MuscleRegion.FOREARMS -> R.string.w2h_region_forearms
    MuscleRegion.ABS -> R.string.w2h_region_abs
    MuscleRegion.OBLIQUES -> R.string.w2h_region_obliques
    MuscleRegion.GLUTES -> R.string.w2h_region_glutes
    MuscleRegion.QUADS -> R.string.w2h_region_quads
    MuscleRegion.HAMSTRINGS -> R.string.w2h_region_hamstrings
    MuscleRegion.ADDUCTORS -> R.string.w2h_region_adductors
    MuscleRegion.CALVES -> R.string.w2h_region_calves
}

@StringRes
fun Recency.labelRes(): Int = when (this) {
    Recency.TODAY_OR_YESTERDAY -> R.string.w2h_recency_today
    Recency.TWO_TO_THREE_DAYS -> R.string.w2h_recency_2_3
    Recency.FOUR_TO_SEVEN_DAYS -> R.string.w2h_recency_4_7
    Recency.OVER_A_WEEK -> R.string.w2h_recency_week
    Recency.NOT_IN_RANGE -> R.string.w2h_recency_none
}

/** "Ngực, Xô, Đùi sau" in the current language. */
@Composable
fun regionList(regions: List<MuscleRegion>): String {
    val separator = stringResource(R.string.w2h_list_separator)
    return regions.map { stringResource(it.labelRes()) }.joinToString(separator)
}

/**
 * The accessible companion of [MuscleBodyMap]: one selectable chip per trained muscle (most sets
 * first) with a colour swatch and the set count. Each chip reads as "Ngực: 12 set, lần cuối 2–3 ngày
 * trước" in TalkBack. Tapping a chip selects the same muscle as tapping it on the figure.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MuscleRegionChips(
    data: MuscleMapData,
    levels: Map<MuscleRegion, Int>,
    selected: MuscleRegion?,
    onSelect: (MuscleRegion?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ramp = HeatRamp.colors(HrColors.palette)
    var expanded by rememberSaveable { mutableStateOf(false) }
    val ranked = data.ranked
    // The selected muscle always stays visible, even when it is outside the collapsed top list.
    val visible = if (expanded || ranked.size <= COLLAPSED_CHIPS) ranked else ranked.take(COLLAPSED_CHIPS).let { top ->
        if (selected != null && top.none { it.region == selected }) top + ranked.filter { it.region == selected } else top
    }
    FlowRow(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        visible.forEach { load ->
            val name = stringResource(load.region.labelRes())
            val sets = pluralStringResource(R.plurals.progress_sets_count, load.sets, load.sets)
            val recency = stringResource(data.recency(load.region).labelRes())
            val cd = stringResource(R.string.w2h_region_state_cd, name, sets, recency)
            val isSelected = load.region == selected
            Row(
                modifier = Modifier
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonSmall)
                    .background(if (isSelected) HrColors.SurfaceAccent else HrColors.SurfaceInput)
                    .border(if (isSelected) Dimens.SelectedBorderWidth else 1.dp, if (isSelected) HrColors.Accent else HrColors.Border, HrShapes.ButtonSmall)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(if (isSelected) null else load.region) })
                    .clearAndSetSemantics { contentDescription = cd }
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(ramp[(levels[load.region] ?: 0).coerceIn(0, 4)]))
                Text(text = name, style = HrType.labelS, color = HrColors.TextHi, maxLines = 1)
                Text(text = load.sets.toString(), style = HrType.labelS, color = HrColors.TextLow, maxLines = 1)
            }
        }
        if (ranked.size > COLLAPSED_CHIPS) {
            Box(
                modifier = Modifier
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonSmall)
                    .clickable(role = Role.Button) { expanded = !expanded }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (expanded) stringResource(R.string.w2h_show_fewer_muscles) else stringResource(R.string.w2h_show_all_muscles, ranked.size),
                    style = HrType.labelS,
                    color = HrColors.Accent,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Chips shown before "Xem tất cả nhóm cơ". */
private const val COLLAPSED_CHIPS = 6

/**
 * Exercise detail's map (W2-H): primary muscles in the full accent, secondary ones a step lighter,
 * with a two-swatch legend. One call from the exercise screen; it decides everything from the
 * exercise's own labels and falls back to its group code.
 */
@Composable
fun ExerciseMuscleMap(primaryLabel: String, secondaryLabels: List<String>, groupCode: String, modifier: Modifier = Modifier) {
    val (primary, secondary) = MuscleMapCalculator.exerciseRegions(primaryLabel, secondaryLabels, groupCode)
    if (primary.isEmpty() && secondary.isEmpty()) return
    val levels = primary.associateWith { 4 } + secondary.associateWith { 2 }
    val none = stringResource(R.string.w2h_none)
    val cd = stringResource(
        R.string.w2h_exercise_map_cd,
        regionList(primary.toList()).ifEmpty { none },
        regionList(secondary.toList()).ifEmpty { none },
    )
    val ramp = HeatRamp.colors(HrColors.palette)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.w2h_exercise_map_title),
                style = HrType.titleS,
                color = HrColors.TextHi,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            Row(modifier = Modifier.clearAndSetSemantics { }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LegendSwatch(ramp[4])
                Text(text = stringResource(R.string.w2h_exercise_primary), style = HrType.caption, color = HrColors.TextLow)
                LegendSwatch(ramp[2])
                Text(text = stringResource(R.string.w2h_exercise_secondary), style = HrType.caption, color = HrColors.TextLow)
            }
        }
        MuscleBodyMap(levels = levels, description = cd, modifier = Modifier.widthIn(max = 420.dp).align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun LegendSwatch(color: androidx.compose.ui.graphics.Color) {
    Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color))
}
