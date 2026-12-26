package com.fitviet.app.ui.workout

import com.fitviet.app.ui.common.overlineCase
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.HrLoading
import com.fitviet.app.ui.exercise.ExerciseMediaBox
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.hrMinTouchTarget
import com.fitviet.app.ui.icons.FitVietIcons
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.fitviet.app.ui.theme.PillShape
import com.fitviet.app.util.formatWeight
import com.fitviet.app.util.sessionLabelText

/** The "Xem trước" (preview) screen for a sample program (Gate 24; redesign Gate 2b made it purely
 * read-only — see [WorkoutPreviewViewModel]'s own doc for why generation, not a direct session
 * start, is now this program's only "commit" action, and lives on the program card itself). */
@Composable
fun WorkoutPreviewScreen(
    viewModel: WorkoutPreviewViewModel,
    onBack: () -> Unit,
    // Gate E4 — tapping an exercise card opens its "cách tập" (how-to) detail, so this overview
    // isn't a dead-end.
    onExerciseClick: (exerciseId: Long) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().background(HrColors.Bg)) {
        if (uiState.isLoading) {
            HrLoading(modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 16.dp))
            return@Column
        }

        // A LazyColumn, not a verticalScroll Column: every exercise card carries an ExerciseMediaBox
        // (two decoded photos + a crossfade loop), so composing all of a day's cards up front meant
        // decoding and animating media for cards that were nowhere near the viewport. Lazy items
        // only exist while (nearly) visible, and the media box's bitmap cache makes scrolling back
        // to one instant. Same content, same order, same scroll-everything layout as before — the
        // one arrangement gap is the exercise list's own 12dp, and the header items add 4dp below
        // themselves to keep the 16dp rhythm the old outer Column gave them.
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(PreviewListSpacing),
        ) {
            item(key = "back", contentType = "back") {
                BackRow(onBack = onBack, modifier = Modifier.padding(bottom = PreviewHeaderExtraSpacing))
            }
            item(key = "title", contentType = "title") {
                Column(modifier = Modifier.padding(bottom = PreviewHeaderExtraSpacing), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = sessionLabelText(uiState.dayTitleVi).ifBlank { stringResource(R.string.workout_preview_title) },
                        style = HrType.headlineL,
                        color = HrColors.TextHi,
                        modifier = Modifier.semantics { heading() },
                    )
                    // Uses ProgramDayWorkoutPlanner.estimateDurationMinutes' own per-rep/rest
                    // assumptions, so this program gives a real sense of session length before the
                    // user commits to generating a plan from it on the card itself (redesign Gate 2b
                    // — this screen no longer has its own "start" action).
                    if (uiState.estimatedDurationMinutes > 0) {
                        Text(
                            text = stringResource(R.string.workout_preview_estimated_duration, uiState.estimatedDurationMinutes),
                            style = HrType.bodyM,
                            color = HrColors.TextLow,
                        )
                    }
                }
            }
            if (uiState.showSupersetHint) {
                item(key = "superset-hint", contentType = "superset-hint") {
                    SupersetHintCard(onDismiss = viewModel::dismissSupersetHint, modifier = Modifier.padding(bottom = PreviewHeaderExtraSpacing))
                }
            }
            if (uiState.groupings.isEmpty()) {
                item(key = "empty", contentType = "empty") {
                    HrEmptyState(
                        title = stringResource(R.string.workout_preview_empty),
                        icon = FitVietIcons.Bolt,
                        actionLabel = stringResource(R.string.w3_common_back),
                        onAction = onBack,
                    )
                }
            } else {
                itemsIndexed(
                    items = uiState.groupings,
                    // Position + exercise id(s): the groupings list is resolved once and never
                    // reordered, and a program day is free to list the same exercise twice, so the
                    // exercise id alone would not be a unique key.
                    key = { index, grouping ->
                        when (grouping) {
                            is ResolvedGrouping.Solo -> "solo-$index-${grouping.item.exercise.id}"
                            is ResolvedGrouping.Paired -> "pair-$index-${grouping.first.exercise.id}-${grouping.second.exercise.id}"
                        }
                    },
                    contentType = { _, grouping ->
                        when (grouping) {
                            is ResolvedGrouping.Solo -> "solo"
                            is ResolvedGrouping.Paired -> "pair"
                        }
                    },
                ) { _, grouping ->
                    when (grouping) {
                        is ResolvedGrouping.Solo -> PreviewExerciseCard(item = grouping.item, onClick = { onExerciseClick(grouping.item.exercise.id) })
                        is ResolvedGrouping.Paired -> PreviewSupersetCard(first = grouping.first, second = grouping.second, onExerciseClick = onExerciseClick)
                    }
                }
            }
        }
    }
}

/** Gap between exercise cards — the LazyColumn's single arrangement spacing. */
private val PreviewListSpacing = 12.dp

/** What the header items (back chip, title block, superset hint) add below themselves so they keep
 * the 16dp gap they had before the list became lazy ([PreviewListSpacing] + this). */
private val PreviewHeaderExtraSpacing = 4.dp

@Composable
private fun BackRow(onBack: () -> Unit, modifier: Modifier = Modifier) {
    HrBackChip(onClick = onBack, modifier = modifier)
}

@Composable
private fun PreviewExerciseCard(item: ProgramDayWorkoutItem, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.w3a_open_howto), onClick = onClick),
    ) {
        PreviewExerciseContent(item = item, badge = null)
    }
}

/** A superset pair (Gate 48) — renders exactly the grouping
 * [ProgramDayWorkoutPlanner.resolveGroupings] resolved: a round-letter badge + connector line in a
 * gutter to the left of the group card (mirrors the mockup's external gutter, not an inline pill),
 * a header naming the round count ([ProgramDayWorkoutPlanner.supersetRounds] — the same figure the
 * live session's block plan uses) and the between-round rest ([DEFAULT_REST_SECONDS], the same
 * constant the live session's rest timer counts down from), then each exercise inside its own
 * normal card labelled A1/A2 (reusing the live session's [R.string.superset_badge_a1]/`_a2`/
 * [R.string.superset_no_rest_note] strings, so the preview and the live session describe the same
 * pairing the same way). Ungrouped exercises never reach this composable — they render as a plain
 * [PreviewExerciseCard], unchanged from before this gate. */
@Composable
private fun PreviewSupersetCard(first: ProgramDayWorkoutItem, second: ProgramDayWorkoutItem, onExerciseClick: (exerciseId: Long) -> Unit) {
    val groupLetter = first.supersetGroup ?: "A"
    val rounds = ProgramDayWorkoutPlanner.supersetRounds(first, second)
    // IntrinsicSize.Min, not a bare Row: this screen's content sits inside a LazyColumn item (a
    // verticalScroll Column before that — same constraint either way), which measures children
    // with unbounded height. A plain Row would pass that same unbounded height down to the gutter Column below, and weight() on its connector line would
    // hit Compose's "infinite height with weight" crash. IntrinsicSize.Min bounds the Row's height
    // to its tallest child's intrinsic height (the group card) before either child is weight-measured.
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(modifier = Modifier.width(26.dp).padding(top = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(HrColors.SurfaceAccent)
                    .border(1.5.dp, HrColors.Accent, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = groupLetter, style = HrType.labelXS, color = HrColors.Accent)
            }
            Box(modifier = Modifier.weight(1f).width(2.dp).background(HrColors.Accent))
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(HrShapes.CardRegular)
                .background(HrColors.SurfaceAccent)
                .border(1.5.dp, HrColors.BorderAccentDim, HrShapes.CardRegular)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.superset_group_header, groupLetter, rounds).overlineCase(),
                    style = HrType.overline,
                    color = HrColors.Accent,
                    modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp),
                )
                Text(
                    text = stringResource(R.string.superset_group_rest, DEFAULT_REST_SECONDS),
                    style = HrType.caption,
                    color = HrColors.TextLow,
                )
            }
            SupersetExerciseCard(item = first, badge = stringResource(R.string.superset_badge_a1), onClick = { onExerciseClick(first.exercise.id) })
            SupersetConnector()
            SupersetExerciseCard(item = second, badge = stringResource(R.string.superset_badge_a2), onClick = { onExerciseClick(second.exercise.id) })
        }
    }
}

@Composable
private fun SupersetExerciseCard(item: ProgramDayWorkoutItem, badge: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            // Must match ExerciseMediaBox's own hardcoded `shapes.large` (inside
            // PreviewExerciseContent) — a mismatched radius here would leave the media box's own
            // corner border visible poking out past this card's border.
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.w3a_open_howto), onClick = onClick),
    ) {
        PreviewExerciseContent(item = item, badge = badge)
    }
}

/** The "không nghỉ" divider between a superset pair's two exercise cards — flanking 1dp
 * [HrColors.BorderAccentDim] lines, not the vertical bars used before this gate's mockup pass. */
@Composable
private fun SupersetConnector() {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(modifier = Modifier.weight(1f).height(1.dp).background(HrColors.BorderAccentDim))
        Text(
            text = stringResource(R.string.superset_no_rest_note),
            style = HrType.labelXS,
            color = HrColors.Accent,
        )
        Box(modifier = Modifier.weight(1f).height(1.dp).background(HrColors.BorderAccentDim))
    }
}

/** Media + name + sets/reps/weight summary shared by both a plain [PreviewExerciseCard] and a
 * [PreviewSupersetCard]'s two halves — [badge] is the HrDisplay-styled "A1"/"A2" label at the row's
 * trailing edge when this exercise is part of a superset pair, `null` for a standalone exercise. */
@Composable
private fun PreviewExerciseContent(item: ProgramDayWorkoutItem, badge: String?) {
    ExerciseMediaBox(exercise = item.exercise, height = 140.dp)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = if (badge != null) Arrangement.SpaceBetween else Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f, fill = badge == null), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = item.exercise.nameVi, style = HrType.labelL, color = HrColors.TextHi, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                text = if (item.recommendedWeightKg > 0.0) {
                    stringResource(
                        R.string.workout_preview_summary,
                        item.targetSets,
                        item.targetRepsMin,
                        item.targetRepsMax,
                        formatWeight(item.recommendedWeightKg),
                    )
                } else {
                    stringResource(
                        R.string.workout_preview_summary_no_weight,
                        item.targetSets,
                        item.targetRepsMin,
                        item.targetRepsMax,
                    )
                },
                style = HrType.bodyXS,
                color = HrColors.TextLow,
            )
        }
        if (badge != null) {
            Text(text = badge, style = HrType.titleS, color = HrColors.Accent, modifier = Modifier.padding(start = 8.dp))
        }
    }
}

/** First-run superset explainer (Gate 48) — an inline card in the scroll content, not a floating
 * tooltip, per the plan. Dismissing persists [SettingsEntity.hasSeenSupersetHint][
 * com.fitviet.app.data.local.entity.SettingsEntity.hasSeenSupersetHint] so it doesn't show again.
 * Bordered in bright [HrColors.Accent], not [HrColors.BorderAccentDim] — the group card below uses
 * the muted border, so this explainer needs to read as visually distinct from the thing it explains. */
@Composable
private fun SupersetHintCard(onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.SurfaceAccent)
            .border(1.5.dp, HrColors.Accent, HrShapes.CardRegular)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.workout_preview_superset_hint_title),
            style = HrType.labelL,
            color = HrColors.TextHi,
        )
        Text(
            text = stringResource(R.string.workout_preview_superset_hint_body),
            style = HrType.bodyS,
            color = HrColors.TextMid,
        )
        Box(
            modifier = Modifier
                .hrMinTouchTarget()
                .clip(PillShape)
                .clickable(role = Role.Button, onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.workout_preview_superset_hint_dismiss),
                style = HrType.labelS,
                color = HrColors.Accent,
                modifier = Modifier
                    .clip(PillShape)
                    .border(1.dp, HrColors.BorderAccentDim, PillShape)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }
    }
}
