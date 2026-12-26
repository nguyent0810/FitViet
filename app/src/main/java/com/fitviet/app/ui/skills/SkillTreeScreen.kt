package com.fitviet.app.ui.skills

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.domain.skills.SkillTreeId
import com.fitviet.app.domain.skills.StepProgress
import com.fitviet.app.domain.skills.StepStatus
import com.fitviet.app.domain.skills.TreeProgress
import com.fitviet.app.ui.common.HrErrorState
import com.fitviet.app.ui.common.HrLoading
import com.fitviet.app.ui.common.entranceFade
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.exercise.ExerciseThumbnail
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.premiumShadow

/**
 * W3-F — one tree as a vertical path: a node per step (mastered, passed, current, locked) joined by a
 * line that lights up as far as the user has come. The current step opens expanded with its goal,
 * best effort and "Thêm vào buổi hôm nay"; any step can be opened to see its goal and how it is done.
 */
@Composable
fun SkillTreeScreen(
    viewModel: SkillsViewModel,
    treeId: SkillTreeId,
    onBack: () -> Unit,
    onOpenExercise: (Long) -> Unit,
    onStartFreeWorkout: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AddResultEffect(viewModel, onStartFreeWorkout)
    val tree = state.snapshot?.trees?.firstOrNull { it.tree.id == treeId }

    Column(modifier = Modifier.fillMaxSize().background(HrColors.Bg)) {
        SkillsTopBar(
            title = stringResource(treeId.nameRes()),
            subtitle = tree?.let { t ->
                t.current?.let { stringResource(R.string.w3f_step_of, it.index + 1, t.steps.size) } ?: stringResource(R.string.w3f_tree_complete)
            },
            onBack = onBack,
        )
        when {
            !state.isLoaded -> HrLoading(modifier = Modifier.padding(Dimens.ScreenPaddingHorizontal))
            state.loadFailed || tree == null -> HrErrorState(onRetry = viewModel::retry, modifier = Modifier.padding(Dimens.ScreenPaddingHorizontal))
            else -> TreePath(
                tree = tree,
                exercises = state.snapshot?.exercises.orEmpty(),
                addingExerciseId = state.addingExerciseId,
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
            onPrimary = viewModel::dismissCelebration,
        )
    }
}

private const val HEADER_ITEMS = 1

@Composable
private fun TreePath(
    tree: TreeProgress,
    exercises: Map<String, ExerciseEntity>,
    addingExerciseId: Long?,
    onOpenExercise: (Long) -> Unit,
    onAddToToday: (Long) -> Unit,
) {
    var expandedId by rememberSaveable(tree.tree.id) { mutableStateOf(tree.current?.step?.id) }
    val listState = rememberLazyListState()
    val reducedMotion = rememberReducedMotion()
    // Bring the current step into view on open (deep trees put it below the fold).
    LaunchedEffect(tree.tree.id) {
        val index = tree.current?.index ?: return@LaunchedEffect
        if (index >= 2) {
            val target = HEADER_ITEMS + index - 1
            if (reducedMotion) listState.scrollToItem(target) else listState.animateScrollToItem(target)
        }
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Dimens.ScreenPaddingHorizontal, end = Dimens.ScreenPaddingHorizontal, bottom = 32.dp),
    ) {
        item(key = "header") { TreeHeader(tree) }
        itemsIndexed(tree.steps, key = { _, step -> step.step.id }) { index, step ->
            PathItem(
                step = step,
                isFirst = index == 0,
                isLast = index == tree.steps.lastIndex,
                previousDone = index > 0 && tree.steps[index - 1].isDone,
                exercise = exercises[step.step.exerciseNameVi],
                expanded = expandedId == step.step.id,
                adding = addingExerciseId != null,
                onToggle = { expandedId = if (expandedId == step.step.id) null else step.step.id },
                onOpenExercise = onOpenExercise,
                onAddToToday = onAddToToday,
            )
        }
        item(key = "tip") {
            Column(modifier = Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(Dimens.ListGapLarge)) {
                InfoCard(title = stringResource(R.string.w3f_safety_title), body = stringResource(tree.tree.id.tipRes()), icon = FitVietIcons.Shield)
                InfoCard(title = stringResource(R.string.w3f_how_title), body = stringResource(R.string.w3f_how_body), icon = FitVietIcons.Level3)
                SourcesNote()
            }
        }
    }
}

@Composable
private fun TreeHeader(tree: TreeProgress) {
    val id = tree.tree.id
    val stacked = LocalDensity.current.fontScale >= 1.5f
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 20.dp)
            .entranceFade()
            .premiumShadow(radius = 16.dp, accentBloom = tree.isComplete)
            .clip(HrShapes.CardHero)
            .background(Brush.linearGradient(listOf(HrColors.GradientCardStart, HrColors.GradientCardEnd)))
            .border(1.dp, HrColors.BorderGradient, HrShapes.CardHero)
            .semantics(mergeDescendants = true) { }
            .padding(Dimens.CardPaddingLarge),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val art: @Composable () -> Unit = {
            if (tree.isComplete) {
                SkillBadge(tree = id, earned = true, size = 76.dp)
            } else {
                SkillEmblem(tree = id, steps = tree.steps.size, done = tree.doneCount, currentFraction = tree.current?.fraction ?: 0f, size = 72.dp)
            }
        }
        val text: @Composable (Modifier) -> Unit = { mod ->
            Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (tree.isComplete) stringResource(R.string.w3f_tree_complete) else stringResource(id.descRes()),
                    style = HrType.titleS,
                    color = HrColors.TextHi,
                )
                Text(
                    text = stringResource(R.string.w3f_tree_done, tree.doneCount, tree.steps.size),
                    style = HrType.bodyS,
                    color = HrColors.TextMid,
                )
            }
        }
        if (stacked) {
            art()
            text(Modifier.fillMaxWidth())
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                art()
                text(Modifier.weight(1f))
            }
        }
        SkillProgressBar(fraction = tree.fraction)
    }
}

@Composable
private fun PathItem(
    step: StepProgress,
    isFirst: Boolean,
    isLast: Boolean,
    previousDone: Boolean,
    exercise: ExerciseEntity?,
    expanded: Boolean,
    adding: Boolean,
    onToggle: () -> Unit,
    onOpenExercise: (Long) -> Unit,
    onAddToToday: (Long) -> Unit,
) {
    val lit = HrColors.Accent
    val dim = HrColors.BarDim
    val reached = step.status != StepStatus.LOCKED
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        // The rail: a line into the node (lit once this step is reached) and out of it (lit once done).
        Box(modifier = Modifier.width(52.dp).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val x = size.width / 2f
                val nodeCenter = 32.dp.toPx()
                val w = 3.dp.toPx()
                if (!isFirst) drawLine(if (reached && previousDone) lit else dim, Offset(x, 0f), Offset(x, nodeCenter), w, StrokeCap.Round)
                if (!isLast) drawLine(if (step.isDone) lit else dim, Offset(x, nodeCenter), Offset(x, size.height), w, StrokeCap.Round)
            }
            Box(modifier = Modifier.padding(top = 6.dp)) { SkillNode(status = step.status, number = step.index + 1, fraction = step.fraction) }
        }
        Column(modifier = Modifier.weight(1f).padding(start = 8.dp, bottom = 12.dp)) {
            StepCard(
                step = step,
                exercise = exercise,
                expanded = expanded,
                adding = adding,
                onToggle = onToggle,
                onOpenExercise = onOpenExercise,
                onAddToToday = onAddToToday,
            )
        }
    }
}

@Composable
private fun StepCard(
    step: StepProgress,
    exercise: ExerciseEntity?,
    expanded: Boolean,
    adding: Boolean,
    onToggle: () -> Unit,
    onOpenExercise: (Long) -> Unit,
    onAddToToday: (Long) -> Unit,
) {
    val name = exerciseName(exercise, step.step.exerciseNameVi)
    val stepLabel = stringResource(R.string.w3f_step_n, step.index + 1)
    val goal = goalShort(step.step.goal)
    val status = statusText(step)
    val a11y = stringResource(R.string.w3f_step_a11y, stepLabel, name, goal, status)
    val expandedLabel = stringResource(if (expanded) R.string.w3f_a11y_expanded else R.string.w3f_a11y_collapsed)
    val locked = step.status == StepStatus.LOCKED
    val isCurrent = step.status == StepStatus.CURRENT

    Column(modifier = Modifier.skillCard(highlight = isCurrent)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .pressScale(enabled = true, onClick = onToggle)
                .clearAndSetSemantics {
                    contentDescription = a11y
                    stateDescription = expandedLabel
                    role = androidx.compose.ui.semantics.Role.Button
                }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "$stepLabel · $status",
                    style = HrType.labelXS,
                    color = when (step.status) {
                        StepStatus.MASTERED, StepStatus.CURRENT -> HrColors.Accent
                        else -> HrColors.TextLow
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(text = name, style = HrType.titleS, color = if (locked) HrColors.TextMid else HrColors.TextHi)
                SkillPill(text = goal, accent = isCurrent)
            }
            if (exercise != null) {
                Box(modifier = Modifier.clip(HrShapes.CardSmall)) {
                    ExerciseThumbnail(exercise = exercise, size = 52.dp)
                    if (locked) Box(Modifier.width(52.dp).height(52.dp).background(HrColors.Bg.copy(alpha = 0.45f)))
                }
            }
        }
        AnimatedVisibility(visible = expanded, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(HrColors.Border))
                Text(text = goalLong(step.step.goal), style = HrType.bodyS, color = HrColors.TextMid)
                when (step.status) {
                    StepStatus.CURRENT -> {
                        Text(text = bestText(step), style = HrType.labelM, color = HrColors.TextHi)
                        SkillProgressBar(fraction = step.fraction)
                    }
                    StepStatus.LOCKED -> Text(text = stringResource(R.string.w3f_locked_note), style = HrType.bodyS, color = HrColors.TextLow)
                    StepStatus.PASSED -> Text(text = stringResource(R.string.w3f_passed_note), style = HrType.bodyS, color = HrColors.TextLow)
                    StepStatus.MASTERED -> if (step.best != null) Text(text = bestText(step), style = HrType.bodyS, color = HrColors.TextLow)
                }
                if (exercise != null) {
                    if (!locked) {
                        SkillPrimaryButton(
                            text = stringResource(R.string.w3f_add_today),
                            onClick = { onAddToToday(exercise.id) },
                            enabled = !adding,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    SkillSecondaryButton(text = stringResource(R.string.w3f_view_exercise), onClick = { onOpenExercise(exercise.id) }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}
