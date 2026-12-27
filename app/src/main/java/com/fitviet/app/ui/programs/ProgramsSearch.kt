package com.fitviet.app.ui.programs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.ui.exercise.ExerciseThumbnail
import com.fitviet.app.domain.MuscleRegion
import com.fitviet.app.ui.common.HrSelectableChip
import com.fitviet.app.ui.common.musclemap.MuscleMapThumbnail
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType

/* W2-I — search, filter and library rows of the Giáo án tab, split out of ProgramsListScreen.kt. */

@Composable
internal fun ProgramSearchField(query: String, onQueryChange: (String) -> Unit) {
    // The whole bordered box is the text field's own decorationBox, so a tap anywhere inside it
    // focuses the field.
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = HrType.bodyM.copy(color = HrColors.TextHi),
        cursorBrush = SolidColor(HrColors.Accent),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.CardSmall)
                    .background(HrColors.SurfaceInput)
                    .border(1.dp, HrColors.Border, HrShapes.CardSmall)
                    .padding(start = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(imageVector = FitVietIcons.Search, contentDescription = null, tint = HrColors.TextFaint, modifier = Modifier.size(18.dp))
                Box(modifier = Modifier.weight(1f).padding(start = 10.dp), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.programs_search_placeholder),
                            style = HrType.bodyM,
                            color = HrColors.TextFaint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    innerTextField()
                }
                if (query.isNotEmpty()) {
                    val clearLabel = stringResource(R.string.common_clear_search)
                    Box(
                        modifier = Modifier
                            .size(Dimens.MinTouchTarget)
                            .clip(HrShapes.CardSmall)
                            .semantics { contentDescription = clearLabel }
                            .clickable(role = Role.Button, onClick = { onQueryChange("") }),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(imageVector = FitVietIcons.Close, contentDescription = null, tint = HrColors.TextLow, modifier = Modifier.size(16.dp))
                    }
                } else {
                    Box(modifier = Modifier.width(14.dp))
                }
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProgramFilterChips(selectedIndex: Int, onSelect: (Int) -> Unit) {
    FlowRow(modifier = Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        PROGRAM_FILTERS.forEachIndexed { index, filter ->
            HrSelectableChip(
                label = stringResource(filter.labelRes),
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
            )
        }
    }
}

/** Decorative map for the library entry: the big muscles lit, the rest faint. */
private val LibraryEntryLevels: Map<MuscleRegion, Int> = MuscleRegion.entries.associateWith { 1 } + mapOf(
    MuscleRegion.CHEST to 4,
    MuscleRegion.LATS to 4,
    MuscleRegion.QUADS to 4,
    MuscleRegion.FRONT_DELTS to 3,
    MuscleRegion.REAR_DELTS to 3,
    MuscleRegion.ABS to 3,
    MuscleRegion.GLUTES to 3,
    MuscleRegion.BICEPS to 2,
    MuscleRegion.HAMSTRINGS to 2,
)

/**
 * r2-browse-groups — the exercise library's entry on the Giáo án tab, near the top: a small body
 * map, "Thư viện bài tập" and what's inside (browse by muscle group, drawings).
 */
@Composable
internal fun LibraryEntryRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { }
            .padding(start = 8.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .clip(HrShapes.CardSmall)
                .background(HrColors.SurfaceInput)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            MuscleMapThumbnail(levels = LibraryEntryLevels, background = HrColors.SurfaceInput, modifier = Modifier.height(58.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = stringResource(R.string.programs_library_title), style = HrType.labelL, color = HrColors.TextHi)
            Text(
                text = stringResource(R.string.browse_entry_subtitle),
                style = HrType.bodyXS,
                color = HrColors.TextLow,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Chevron()
    }
}

@Composable
internal fun ExerciseResultRow(exercise: ExerciseEntity, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ExerciseThumbnail(exercise = exercise, size = 48.dp, modifier = Modifier.padding(end = 12.dp))
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(text = exercise.nameVi, style = HrType.labelM, color = HrColors.TextHi)
            Text(text = exercise.primaryMuscle, style = HrType.bodyXS, color = HrColors.TextLow)
        }
        Chevron()
    }
}
