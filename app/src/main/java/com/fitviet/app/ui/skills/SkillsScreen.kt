package com.fitviet.app.ui.skills

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.data.skills.SkillsSnapshot
import com.fitviet.app.domain.skills.SkillTreeId
import com.fitviet.app.domain.skills.StepStatus
import com.fitviet.app.domain.skills.TreeProgress
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.HrErrorState
import com.fitviet.app.ui.common.HrLoading
import com.fitviet.app.ui.common.HrMessageKind
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.ui.common.entranceFade
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.exercise.ExerciseThumbnail
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.premiumShadow

/**
 * W3-F — the skill overview: the next step to train (with "Thêm vào buổi hôm nay"), then the eight
 * trees, how unlocking works, safety and sources.
 */
@Composable
fun SkillsScreen(
    viewModel: SkillsViewModel,
    onBack: () -> Unit,
    onOpenTree: (SkillTreeId) -> Unit,
    onOpenExercise: (Long) -> Unit,
    onStartFreeWorkout: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AddResultEffect(viewModel, onStartFreeWorkout)

    Column(modifier = Modifier.fillMaxSize().background(HrColors.Bg)) {
        SkillsTopBar(title = stringResource(R.string.w3f_title), subtitle = stringResource(R.string.w3f_subtitle), onBack = onBack)
        val snapshot = state.snapshot
        when {
            !state.isLoaded -> HrLoading(modifier = Modifier.padding(Dimens.ScreenPaddingHorizontal))
            state.loadFailed || snapshot == null -> HrErrorState(onRetry = viewModel::retry, modifier = Modifier.padding(Dimens.ScreenPaddingHorizontal))
            else -> SkillsOverview(
                snapshot = snapshot,
                addingExerciseId = state.addingExerciseId,
                onOpenTree = onOpenTree,
                onOpenExercise = onOpenExercise,
                onAddToToday = viewModel::addToToday,
            )
        }
    }

    state.celebration?.let { party ->
        SkillCelebrationDialog(
            celebration = party,
            exercises = state.snapshot?.exercises.orEmpty(),
            onDismiss = viewModel::dismissCelebration,
            onPrimary = {
                viewModel.dismissCelebration()
                onOpenTree(party.treeId)
            },
        )
    }
}

@Composable
internal fun SkillsTopBar(title: String, subtitle: String?, onBack: () -> Unit) {
    Row(
        modifier = Modifier.padding(horizontal = Dimens.ScreenPaddingHorizontal, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HrBackChip(onClick = onBack)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = HrType.headlineM, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })
            if (subtitle != null) Text(text = subtitle, style = HrType.bodyXS, color = HrColors.TextLow)
        }
    }
}

/** Snackbar and haptic for each "Thêm vào buổi hôm nay" result. */
@Composable
internal fun AddResultEffect(viewModel: SkillsViewModel, onStartFreeWorkout: () -> Unit) {
    val messenger = LocalHrMessenger.current
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(viewModel) {
        viewModel.addResults.collect { result ->
            when (result) {
                AddResult.ADDED -> {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    messenger.show(R.string.w3f_added, kind = HrMessageKind.Success)
                }
                AddResult.ALREADY -> messenger.show(R.string.w3f_already_added)
                AddResult.NO_DAY -> messenger.show(R.string.w3f_no_day, actionLabel = R.string.w3f_free_workout, onAction = onStartFreeWorkout)
                AddResult.DAY_LOCKED -> messenger.show(R.string.w3f_day_locked)
                AddResult.FAILED -> {
                    haptics.performHapticFeedback(HapticFeedbackType.Reject)
                    messenger.showError(R.string.w3f_add_failed)
                }
            }
        }
    }
}

@Composable
private fun SkillsOverview(
    snapshot: SkillsSnapshot,
    addingExerciseId: Long?,
    onOpenTree: (SkillTreeId) -> Unit,
    onOpenExercise: (Long) -> Unit,
    onAddToToday: (Long) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Dimens.ScreenPaddingHorizontal, end = Dimens.ScreenPaddingHorizontal, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(Dimens.ListGapLarge),
    ) {
        item(key = "hero") {
            FocusHero(
                focus = snapshot.focus,
                exercises = snapshot.exercises,
                addingExerciseId = addingExerciseId,
                onOpenTree = onOpenTree,
                onOpenExercise = onOpenExercise,
                onAddToToday = onAddToToday,
            )
        }
        val focusId = snapshot.focus?.tree?.id
        items(snapshot.trees, key = { it.tree.id.key }) { tree ->
            TreeCard(tree = tree, exercises = snapshot.exercises, isFocus = tree.tree.id == focusId, onClick = { onOpenTree(tree.tree.id) })
        }
        item(key = "how") { InfoCard(title = stringResource(R.string.w3f_how_title), body = stringResource(R.string.w3f_how_body), icon = FitVietIcons.Level3) }
        item(key = "safety") { InfoCard(title = stringResource(R.string.w3f_safety_title), body = stringResource(R.string.w3f_safety_body), icon = FitVietIcons.Shield) }
        item(key = "sources") { SourcesNote() }
    }
}

/** The step to train next, big and actionable. When every tree is done, a quiet congratulation. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusHero(
    focus: TreeProgress?,
    exercises: Map<String, ExerciseEntity>,
    addingExerciseId: Long?,
    onOpenTree: (SkillTreeId) -> Unit,
    onOpenExercise: (Long) -> Unit,
    onAddToToday: (Long) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 6.dp)
            .entranceFade()
            .premiumShadow(radius = 18.dp, accentBloom = true)
            .clip(HrShapes.CardHero)
            .background(Brush.linearGradient(listOf(HrColors.GradientCardStart, HrColors.GradientCardEnd)))
            .border(1.dp, HrColors.BorderGradient, HrShapes.CardHero)
            .padding(Dimens.CardPaddingLarge),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val current = focus?.current
        if (focus == null || current == null) {
            Text(text = stringResource(R.string.w3f_all_done_title), style = HrType.titleL, color = HrColors.TextHi)
            Text(text = stringResource(R.string.w3f_all_done_body), style = HrType.bodyM, color = HrColors.TextMid)
            return@Column
        }
        val treeName = stringResource(focus.tree.id.nameRes())
        val exercise = exercises[current.step.exerciseNameVi]
        val name = exerciseName(exercise, current.step.exerciseNameVi)
        val eyebrow = stringResource(if (focus.lastActivityAt == null) R.string.w3f_start_eyebrow else R.string.w3f_next_eyebrow)
        val stepOf = stringResource(R.string.w3f_step_of, current.index + 1, focus.steps.size)
        val stacked = LocalDensity.current.fontScale >= 1.5f

        Column(
            modifier = Modifier.semantics(mergeDescendants = true) { },
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = "$eyebrow · ${treeName.uppercase()}", style = HrType.overline, color = HrColors.Accent)
            val header: @Composable (Modifier) -> Unit = { mod ->
                Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = stepOf, style = HrType.labelS, color = HrColors.TextLow)
                    Text(text = name, style = HrType.titleL, color = HrColors.TextHi)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SkillPill(text = goalShort(current.step.goal), accent = true)
                        SkillPill(text = bestText(current))
                    }
                }
            }
            if (stacked) {
                if (exercise != null) ExerciseThumbnail(exercise = exercise, size = 72.dp)
                header(Modifier.fillMaxWidth())
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (exercise != null) ExerciseThumbnail(exercise = exercise, size = 72.dp)
                    header(Modifier.weight(1f))
                }
            }
            SkillProgressBar(fraction = current.fraction)
        }
        if (exercise != null) {
            SkillPrimaryButton(
                text = stringResource(R.string.w3f_add_today),
                onClick = { onAddToToday(exercise.id) },
                enabled = addingExerciseId == null,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SkillSecondaryButton(text = stringResource(R.string.w3f_open_tree), onClick = { onOpenTree(focus.tree.id) }, modifier = Modifier.weight(1f))
            if (exercise != null) {
                SkillSecondaryButton(text = stringResource(R.string.w3f_how_to_short), onClick = { onOpenExercise(exercise.id) }, modifier = Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TreeCard(tree: TreeProgress, exercises: Map<String, ExerciseEntity>, isFocus: Boolean, onClick: () -> Unit) {
    val name = stringResource(tree.tree.id.nameRes())
    val current = tree.current
    val subtitle = if (current == null) {
        stringResource(R.string.w3f_tree_complete)
    } else if (tree.lastActivityAt == null) {
        stringResource(tree.tree.id.descRes())
    } else {
        stringResource(R.string.w3f_step_n, current.index + 1) + " · " + exerciseName(exercises[current.step.exerciseNameVi], current.step.exerciseNameVi)
    }
    val a11y = stringResource(R.string.w3f_tree_a11y, name, subtitle, tree.doneCount, tree.steps.size)
    Row(
        modifier = Modifier
            .skillCard(highlight = isFocus)
            .heightIn(min = 88.dp)
            .pressScale(onClick = onClick)
            .clearAndSetSemantics { contentDescription = a11y; role = androidx.compose.ui.semantics.Role.Button }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (tree.isComplete) {
            SkillBadge(tree = tree.tree.id, earned = true, size = 56.dp)
        } else {
            SkillEmblem(tree = tree.tree.id, steps = tree.steps.size, done = tree.doneCount, currentFraction = current?.fraction ?: 0f)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = name, style = HrType.titleS, color = HrColors.TextHi, modifier = Modifier.weight(1f, fill = false))
                Text(text = "${tree.doneCount}/${tree.steps.size}", style = HrType.labelS, color = if (tree.doneCount > 0) HrColors.Accent else HrColors.TextFaint)
            }
            Text(text = subtitle, style = HrType.bodyS, color = HrColors.TextLow, maxLines = 2, overflow = TextOverflow.Ellipsis)
            // One dot per step, so the whole path reads at a glance.
            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(top = 4.dp)) {
                tree.steps.forEach { step ->
                    val color = when (step.status) {
                        StepStatus.MASTERED, StepStatus.PASSED, StepStatus.CURRENT -> HrColors.Accent
                        StepStatus.LOCKED -> HrColors.BarDim
                    }
                    if (step.status == StepStatus.CURRENT) {
                        Box(Modifier.size(width = 18.dp, height = 6.dp).clip(HrShapes.ButtonCta).border(1.5.dp, color, HrShapes.ButtonCta))
                    } else {
                        Box(Modifier.size(width = 18.dp, height = 6.dp).clip(HrShapes.ButtonCta).background(color))
                    }
                }
            }
        }
        Icon(imageVector = FitVietIcons.ChevronRight, contentDescription = null, tint = HrColors.TextLow, modifier = Modifier.size(20.dp))
    }
}

@Composable
internal fun InfoCard(title: String, body: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(
        modifier = Modifier.skillCard().semantics(mergeDescendants = true) { }.padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(HrColors.SurfaceAccent), contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = title, style = HrType.labelL, color = HrColors.TextHi)
            Text(text = body, style = HrType.bodyS, color = HrColors.TextMid)
        }
    }
}

@Composable
internal fun SourcesNote() {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp).semantics(mergeDescendants = true) { }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = stringResource(R.string.w3f_sources_title), style = HrType.labelS, color = HrColors.TextLow)
        Text(text = stringResource(R.string.w3f_sources_body), style = HrType.bodyXS, color = HrColors.TextFaint)
    }
}
