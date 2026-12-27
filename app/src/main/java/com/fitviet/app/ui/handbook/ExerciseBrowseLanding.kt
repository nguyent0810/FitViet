package com.fitviet.app.ui.handbook

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.fitviet.app.R
import com.fitviet.app.domain.ExerciseBrowse
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.domain.MuscleGroupTile
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.ui.common.HrLoading
import com.fitviet.app.ui.common.SharedKeys
import com.fitviet.app.ui.common.hrSharedBounds
import com.fitviet.app.ui.common.musclemap.MuscleMapThumbnail
import com.fitviet.app.ui.common.overlineCase
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.ui.common.tileColumns
import com.fitviet.app.ui.common.tileRows
import com.fitviet.app.ui.exercise.CreateCustomExerciseRow
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.labelRes

/** Minimum tile width: two columns on a phone, more on a tablet or the two-pane list. */
private val TileMinWidth = 150.dp

/**
 * The library landing: "Tất cả bài tập", "Tạo bài tập riêng", then one tile per muscle group with a
 * body map lit where the group works. Fills the space under the search box.
 */
@Composable
fun ExerciseBrowseLanding(
    state: ExerciseBrowseUiState,
    onAllExercises: () -> Unit,
    onCreateCustom: () -> Unit,
    onGroupClick: (MuscleGroup) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tiles = state.tiles
    if (tiles == null) {
        HrLoading(modifier = modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 8.dp))
        return
    }
    val haptics = rememberHrHaptics()
    val pad = HrDimens.ScreenPaddingHorizontal
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = tileColumns(maxWidth - pad * 2, TileMinWidth, TileSpacing)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(TileSpacing),
        ) {
            item(key = "all", contentType = "row") {
                AllExercisesRow(count = state.totalCount, onClick = onAllExercises, modifier = Modifier.padding(horizontal = pad))
            }
            item(key = "create", contentType = "row") {
                CreateCustomExerciseRow(onClick = onCreateCustom, modifier = Modifier.padding(horizontal = pad))
            }
            item(key = "by-muscle", contentType = "header") {
                Text(
                    text = stringResource(R.string.browse_by_muscle).overlineCase(),
                    style = HrType.overline,
                    color = HrColors.TextLow,
                    modifier = Modifier.padding(horizontal = pad).padding(top = 8.dp).semantics { heading() },
                )
            }
            tileRows(items = tiles, columns = columns, key = { it.group.name }, horizontalPadding = pad, spacing = TileSpacing) { tile, tileModifier ->
                MuscleGroupTileCard(
                    tile = tile,
                    modifier = tileModifier,
                    onClick = {
                        haptics.perform(HapticEvent.Tick)
                        onGroupClick(tile.group)
                    },
                )
            }
        }
    }
}

private val TileSpacing = 10.dp

/** Tiles zoom on a band a little over half the body tall (figure units, see MuscleMapThumbnail). */
private const val TILE_WINDOW = 250f

@Composable
private fun AllExercisesRow(count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val countText = pluralStringResource(R.plurals.browse_exercise_count, count, count)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .pressScale(onClick = onClick)
            .semantics(mergeDescendants = true) { }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(CircleShape).background(HrColors.SurfaceAccent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = FitVietIcons.List, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.browse_all_exercises),
                    style = HrType.labelL,
                    color = HrColors.TextHi,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Text(text = countText, style = HrType.labelS, color = HrColors.Accent, maxLines = 1)
            }
            Text(text = stringResource(R.string.browse_all_exercises_sub), style = HrType.bodyXS, color = HrColors.TextLow)
        }
        Icon(imageVector = FitVietIcons.ChevronRight, contentDescription = null, tint = HrColors.TextFaint, modifier = Modifier.size(18.dp))
    }
}

/**
 * One muscle group: its body map on a recessed stage, the name and the count. Whole-body groups
 * (toàn thân, cardio, giãn cơ) carry their pictogram in the corner, since their map shows where
 * the exercises work rather than a muscle of their own. TalkBack reads "Ngực, 16 bài tập".
 */
@Composable
private fun MuscleGroupTileCard(tile: MuscleGroupTile, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val name = stringResource(tile.group.labelRes())
    val countText = pluralStringResource(R.plurals.browse_exercise_count, tile.count, tile.count)
    val cd = stringResource(R.string.browse_tile_cd, name, countText)
    Column(
        modifier = modifier
            .hrSharedBounds(SharedKeys.muscleGroup(tile.group.name))
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .pressScale(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = cd
                role = Role.Button
            }
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(HrShapes.CardSmall)
                .background(HrColors.SurfaceInput)
                .padding(horizontal = 6.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            MuscleMapThumbnail(levels = tile.levels, background = HrColors.SurfaceInput, window = TILE_WINDOW, modifier = Modifier.fillMaxWidth())
        }
        Column(modifier = Modifier.padding(horizontal = 6.dp).padding(bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = name,
                    style = HrType.labelL,
                    color = HrColors.TextHi,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (ExerciseBrowse.isWholeBody(tile.group)) {
                    Icon(imageVector = FitVietIcons.forMuscleGroup(tile.group), contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(18.dp))
                }
            }
            Text(text = countText, style = HrType.bodyXS, color = HrColors.TextLow, maxLines = 1)
        }
    }
}
