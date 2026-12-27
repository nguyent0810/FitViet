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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Icon
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.ui.icons.FitVietIcons
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.ui.exercise.ExerciseMediaBox
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.common.TestTags
import androidx.compose.ui.platform.testTag
import com.fitviet.app.util.formatVi

/**
 * Redesign Gate 4c — token swap only, no restructure. The live-session phases rendered by this
 * file are unreachable in production: `MonthlyPlanGenerator` never sets `supersetGroup`
 * (`MonthlyPlanExerciseDraft` documents it as always null), so `ProgramDayWorkoutPlanner.buildBlocks`
 * never emits a [WorkoutBlockPlan.Superset] for any real generated *plan*. (Superset data and UI
 * both exist elsewhere in the app — `SeedData.kt` hand-authors `supersetGroup` on two seeded
 * program days, and `WorkoutPreviewScreen`'s `PreviewSupersetCard` renders them on a live nav
 * route — it's specifically the generator → live-session path that's dead.) Per the Phase 4
 * plan-check with the reviewer, that ruled out the mock's own section-7 layout restructure (a real
 * UX redesign effort with no live path to verify it against) in favor of the mechanical swap every
 * other Gate 4 file already got: legacy `Accent`/`MaterialTheme.typography`/etc. → `HrColors`/
 * `HrBody`/`HrDisplay`/etc., same shapes and spacing as before.
 *
 * Since P1-4 a superset is reachable again (the exercise list links two exercises), and W2-G moved
 * its between-round rest onto the shared rest bar and dropped the "Kỹ thuật set" picker, whose
 * drop set / pyramid / rest-pause options did nothing (set kinds are now per set, see SetType).
 */
@Composable
fun SupersetWorkContent(uiState: WorkoutUiState, viewModel: WorkoutViewModel, restHint: @Composable () -> Unit = {}) {
    val block = (uiState.currentBlock as? WorkoutBlockPlan.Superset)?.plan ?: return
    // W2-G — the rest between rounds is the same sticky rest bar (−15 / +15 / Bỏ qua) the straight
    // player uses, under the pair, instead of a full-screen countdown that hid what comes next.
    val isResting = uiState.phase == WorkoutPhase.SupersetRest
    val shownRound = if (isResting) (uiState.supersetRound + 1).coerceAtMost(block.totalRounds) else uiState.supersetRound.coerceAtMost(block.totalRounds)
    val roundFraction = stringResource(R.string.superset_round_fraction, shownRound, block.totalRounds)
    val haptics = rememberHrHaptics()

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(HrShapes.CardSmall)
                        .background(HrColors.AccentFill)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(text = stringResource(R.string.superset_badge).overlineCase(), style = HrType.overline, color = HrColors.OnAccent)
                }
                Text(
                    text = if (isResting) {
                        stringResource(R.string.w2g_superset_rest_heading, roundFraction)
                    } else {
                        stringResource(R.string.superset_round_label, roundFraction)
                    },
                    style = HrType.labelM,
                    color = HrColors.TextMid,
                    modifier = Modifier.padding(start = 10.dp),
                )
            }

            SupersetExerciseRow(
                badge = stringResource(R.string.superset_badge_a1),
                exercise = block.exerciseA,
                plannedWeightKg = block.plannedA.weightKg,
                plannedReps = block.plannedA.reps,
                isActive = !isResting && uiState.supersetSub == 0,
                isDone = !isResting && uiState.supersetSub != 0,
                editableWeightKg = uiState.editableWeightKg,
                editableReps = uiState.editableReps,
                onAdjustWeight = viewModel::adjustEditableWeight,
                onAdjustReps = viewModel::adjustEditableReps,
                onSetWeight = viewModel::setEditableWeight,
                onSetReps = viewModel::setEditableReps,
            )
            Text(
                text = stringResource(R.string.superset_no_rest_note),
                style = HrType.labelXS,
                color = HrColors.TextFaint,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            SupersetExerciseRow(
                badge = stringResource(R.string.superset_badge_a2),
                exercise = block.exerciseB,
                plannedWeightKg = block.plannedB.weightKg,
                plannedReps = block.plannedB.reps,
                isActive = !isResting && uiState.supersetSub == 1,
                isDone = false,
                editableWeightKg = uiState.editableWeightKg,
                editableReps = uiState.editableReps,
                onAdjustWeight = viewModel::adjustEditableWeight,
                onAdjustReps = viewModel::adjustEditableReps,
                onSetWeight = viewModel::setEditableWeight,
                onSetReps = viewModel::setEditableReps,
            )
            if (!isResting) {
                Text(
                    text = stringResource(R.string.superset_rest_after, uiState.sessionRestSeconds),
                    style = HrType.bodyS,
                    color = HrColors.TextLow,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Column(modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 12.dp)) {
            if (isResting) {
                RestBar(
                    secondsRemaining = uiState.supersetRestSecondsRemaining,
                    totalSeconds = uiState.restTotalSeconds.coerceAtLeast(1),
                    nextLabel = stringResource(R.string.superset_rest_next_round, roundFraction, block.exerciseA.nameVi),
                    onSubtract = viewModel::subtractRest,
                    onAdd = viewModel::addSupersetRest,
                    onSkip = viewModel::skipSupersetRest,
                )
                restHint()
            } else {
                HrPrimaryActionButton(
                    text = supersetButtonLabel(uiState, block),
                    onClick = {
                        // Each tap logs one half of the round: same Confirm as a straight set.
                        haptics.perform(WorkoutFeedback.setDone)
                        viewModel.supersetNext()
                    },
                    modifier = Modifier.testTag(TestTags.WORKOUT_PRIMARY),
                )
            }
        }
    }
}

@Composable
private fun SupersetExerciseRow(
    badge: String,
    exercise: ExerciseEntity,
    plannedWeightKg: Double,
    plannedReps: Int,
    isActive: Boolean,
    isDone: Boolean,
    editableWeightKg: Double,
    editableReps: Int,
    onAdjustWeight: (Double) -> Unit,
    onAdjustReps: (Int) -> Unit,
    onSetWeight: (Double) -> Unit,
    onSetReps: (Int) -> Unit,
) {
    val bg = if (isActive) HrColors.SurfaceAccent else HrColors.Surface
    val border = if (isActive) HrColors.Accent else HrColors.Border
    val badgeBg = if (isActive || isDone) HrColors.AccentFill else HrColors.BtnCircle
    val badgeColor = if (isActive) HrColors.OnAccent else if (isDone) HrColors.OnAccent else HrColors.TextFaint
    val tagRes = if (isActive) R.string.workout_tag_current else if (isDone) R.string.workout_tag_done else R.string.workout_tag_pending
    val tagColor = if (isActive) HrColors.Accent else HrColors.TextFaint

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(bg)
            .border(if (isActive) Dimens.SelectedBorderWidth else Dimens.IdleBorderWidth, border, HrShapes.CardRegular)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Only the exercise being done moves (isActive is false while resting); the other half shows its still.
        ExerciseMediaBox(exercise = exercise, height = 100.dp, animate = isActive)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(26.dp).clip(HrShapes.ButtonSmall).background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = badge, style = HrType.labelXS, color = badgeColor)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = exercise.nameVi, style = HrType.labelL, color = HrColors.TextHi, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (!isActive) {
                    Text(
                        text = stringResource(
                            R.string.w3a_superset_planned_line,
                            stringResource(R.string.workout_set_kg_reps, formatSetWeight(plannedWeightKg), plannedReps),
                            exercise.primaryMuscle,
                        ),
                        style = HrType.labelXS,
                        color = HrColors.TextLow,
                    )
                }
            }
            Text(text = stringResource(tagRes), style = HrType.labelXS, color = tagColor)
        }
        if (isActive) {
            // A full-width row of its own — squeezing two steppers next to the badge/name/tag left
            // too little room for their value text. The shared [SetValueSteppers] (same component
            // the straight log card uses) replaces this file's old inline "8 kg"/"8 reps" stepper,
            // so this row gets the same fixed 44dp buttons, tap-to-type entry and screen-reader
            // labels instead of a second, slightly different copy of each.
            SetValueSteppers(
                weightKg = editableWeightKg,
                reps = editableReps,
                onAdjustWeight = onAdjustWeight,
                onAdjustReps = onAdjustReps,
                onSetWeight = onSetWeight,
                onSetReps = onSetReps,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun supersetButtonLabel(uiState: WorkoutUiState, block: SupersetBlockPlan): String = when {
    uiState.supersetSub == 0 -> stringResource(R.string.superset_next_a1_to_a2)
    uiState.supersetRound < block.totalRounds -> stringResource(R.string.superset_next_rest)
    else -> stringResource(R.string.superset_next_done)
}

@Composable
fun SupersetBlockDoneContent(uiState: WorkoutUiState, viewModel: WorkoutViewModel) {
    val block = (uiState.currentBlock as? WorkoutBlockPlan.Superset)?.plan ?: return
    val nextBlock = uiState.blocks.getOrNull(uiState.currentBlockIndex + 1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = HrDimens.ScreenPaddingHorizontal),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(HrColors.SurfaceAccent)
                .border(2.dp, HrColors.Accent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(FitVietIcons.Check, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(30.dp))
        }
        Text(
            text = stringResource(R.string.superset_done_title),
            style = HrType.titleL,
            color = HrColors.TextHi,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp).semantics { heading() },
        )
        // What was actually logged (a skipped half or an edited weight shows as it happened), not
        // the plan.
        val logged = (uiState.currentBlock?.orders ?: listOf(block.orderA, block.orderB)).flatMap { uiState.loggedFor(it) }.filterNot { it.isWarmup }
        val loggedVolume = logged.sumOf { it.volumeKg }
        Text(
            text = stringResource(R.string.superset_done_summary, block.totalRounds, logged.size, block.exerciseA.nameVi, block.exerciseB.nameVi),
            style = HrType.bodyS,
            color = HrColors.TextLow,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp),
        )
        Row(modifier = Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HrSummaryTile(value = logged.size.toString(), label = stringResource(R.string.workout_stat_sets), accent = true, modifier = Modifier.weight(1f))
            HrSummaryTile(
                value = formatVi(loggedVolume),
                label = stringResource(R.string.workout_stat_volume),
                modifier = Modifier.weight(1f),
            )
            HrSummaryTile(
                value = com.fitviet.app.util.formatMinutesSeconds(uiState.sessionElapsedSeconds),
                label = stringResource(R.string.workout_stat_time),
                modifier = Modifier.weight(1f),
            )
        }
        HrPrimaryActionButton(
            text = if (nextBlock != null) {
                stringResource(R.string.workout_next_exercise, exerciseLabelFor(nextBlock))
            } else {
                stringResource(R.string.workout_finish_session)
            },
            onClick = viewModel::advanceToNextBlock,
            modifier = Modifier.padding(top = 20.dp),
        )
    }
}
