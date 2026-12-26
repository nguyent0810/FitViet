package com.fitviet.app.ui.exercise

import com.fitviet.app.ui.common.SharedKeys
import com.fitviet.app.ui.common.hrSharedElement
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.domain.ExerciseDifficulty
import com.fitviet.app.domain.ExerciseInstructions
import com.fitviet.app.domain.ExerciseHistoryEntry
import com.fitviet.app.domain.ExerciseProgressSummary
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.HrLoading
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.PillShape
import com.fitviet.app.util.formatWeight
import com.fitviet.app.util.labelRes
import kotlin.math.roundToInt

/**
 * W3 (plan §4.4) — exercise detail: hero media with a start/end frame switch, name + muscle /
 * equipment / difficulty, suggested sets, then tabs: "Cách tập" (common mistakes first, then the
 * numbered steps), "Nhóm cơ" (chips + involvement %), "Tiến bộ" (PR tiles, an estimated-1RM chart
 * and the last sessions). "Bài thay thế" (same muscle group, ranked) sits under the tabs, and the
 * pinned "Thêm vào buổi hôm nay" action stays as before.
 */
@Composable
fun ExerciseDetailScreen(
    viewModel: ExerciseDetailViewModel,
    onBack: () -> Unit,
    onOpenExercise: (Long) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().background(HrColors.Bg)) {
        Row(
            modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HrBackChip(onClick = onBack)
            Text(text = stringResource(R.string.exercise_back), style = HrType.bodyS, color = HrColors.TextLow)
        }

        val exercise = uiState.exercise
        when {
            uiState.isLoading -> HrLoading(modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal))
            exercise == null -> HrEmptyState(
                title = stringResource(R.string.w3_exercise_not_found),
                actionLabel = stringResource(R.string.w3_common_back),
                onAction = onBack,
            )
            else -> ExerciseDetailContent(
                exercise = exercise,
                uiState = uiState,
                onAddToToday = viewModel::addToToday,
                onOpenExercise = onOpenExercise,
            )
        }
    }
}

private enum class ExerciseDetailTab { HOW_TO, MUSCLES, PROGRESS }

@Composable
private fun ExerciseDetailTab.label(): String = stringResource(
    when (this) {
        ExerciseDetailTab.HOW_TO -> R.string.exercise_tab_howto
        ExerciseDetailTab.MUSCLES -> R.string.exercise_tab_muscles
        ExerciseDetailTab.PROGRESS -> R.string.exercise_tab_progress
    },
)

@Composable
private fun ExerciseDetailContent(
    exercise: ExerciseEntity,
    uiState: ExerciseDetailUiState,
    onAddToToday: () -> Unit,
    onOpenExercise: (Long) -> Unit,
) {
    // rememberSaveable so the selected tab/frame survive rotation.
    var selectedTab by rememberSaveable { mutableStateOf(ExerciseDetailTab.HOW_TO) }
    var pinnedFrame by rememberSaveable(exercise.id) { mutableStateOf<Int?>(null) }
    val photoCount = remember(exercise.nameVi) { exercisePhotosFor(exercise.nameVi).size }
    val guide = remember(exercise.instructions) { ExerciseInstructions.split(exercise.instructions) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ExerciseMediaBox(
                    exercise = exercise,
                    height = 220.dp,
                    pinnedFrame = pinnedFrame,
                    // W2-E — continues the library thumbnail's shared-element transition.
                    modifier = Modifier.hrSharedElement(SharedKeys.exerciseMedia(exercise.id)),
                )
                if (photoCount >= 2) FrameSelector(pinnedFrame = pinnedFrame, onSelect = { pinnedFrame = it })
            }

            ExerciseHeader(exercise = exercise, modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal))

            Row(
                modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal).height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val tile = Modifier.weight(1f).fillMaxHeight()
                SuggestedTile(rangeText(exercise.suggestedSetsMin, exercise.suggestedSetsMax), stringResource(R.string.exercise_tile_sets), tile)
                SuggestedTile(rangeText(exercise.suggestedRepsMin, exercise.suggestedRepsMax), stringResource(R.string.exercise_tile_reps), tile)
                SuggestedTile(stringResource(R.string.exercise_rest_seconds, exercise.suggestedRestSeconds), stringResource(R.string.exercise_tile_rest), tile)
            }

            ExerciseDetailTabRow(
                selected = selectedTab,
                onSelect = { selectedTab = it },
                modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal),
            )

            Box(modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal)) {
                when (selectedTab) {
                    ExerciseDetailTab.HOW_TO -> HowToTabContent(guide)
                    ExerciseDetailTab.MUSCLES -> MusclesTabContent(exercise)
                    ExerciseDetailTab.PROGRESS -> ProgressTabContent(uiState.progress, uiState.history.size)
                }
            }

            if (uiState.alternatives.isNotEmpty()) {
                AlternativesSection(alternatives = uiState.alternatives, onOpenExercise = onOpenExercise)
            }
        }

        // Only offered while today actually has a session to add to — see
        // ExerciseDetailUiState.canAddToToday.
        if (uiState.canAddToToday) {
            AddToTodayBar(
                isInTodaySession = uiState.isInTodaySession,
                isTodayLocked = uiState.isTodayLocked,
                isAdding = uiState.isAdding,
                addMessage = uiState.addMessage,
                onAddToToday = onAddToToday,
            )
        }
    }
}

/** "Chuyển động · Bắt đầu · Kết thúc": loop the two frames, or hold one to study the position. */
@Composable
private fun FrameSelector(pinnedFrame: Int?, onSelect: (Int?) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PillShape)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, PillShape)
            .padding(3.dp)
            .selectableGroup(),
    ) {
        listOf(null to R.string.w3_frame_loop, 0 to R.string.w3_frame_start, 1 to R.string.w3_frame_end).forEach { (frame, labelRes) ->
            val selected = pinnedFrame == frame
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = Dimens.MinTouchTarget - 6.dp)
                    .clip(PillShape)
                    .background(if (selected) HrColors.AccentFill else Color.Transparent)
                    .selectable(selected = selected, role = Role.RadioButton, onClick = { onSelect(frame) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(labelRes),
                    style = HrType.labelS,
                    color = if (selected) HrColors.OnAccent else HrColors.TextMid,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseHeader(exercise: ExerciseEntity, modifier: Modifier = Modifier) {
    val group = MuscleGroup.entries.find { it.name == exercise.muscleGroupCode }
    val level = ExerciseDifficulty.entries.find { it.name == exercise.difficultyCode }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column {
            Text(text = exercise.nameVi, style = HrType.headlineM, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })
            if (exercise.nameEn.isNotBlank() && exercise.nameEn != exercise.nameVi) {
                Text(text = exercise.nameEn, style = HrType.bodyS, color = HrColors.TextFaint)
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (group != null) InfoChip(text = stringResource(group.labelRes()), highlighted = true)
            if (exercise.equipment.isNotBlank()) InfoChip(text = exercise.equipment, highlighted = false)
            if (level != null) {
                Box(
                    modifier = Modifier
                        .clip(PillShape)
                        .background(HrColors.Surface)
                        .border(1.dp, HrColors.Border, PillShape)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) { DifficultyMeter(level = level, modifier = Modifier.padding(bottom = 2.dp)) }
            }
        }
    }
}

/**
 * The pinned "Thêm vào buổi hôm nay" action plus its one-line inline feedback. Three button states:
 * addable (solid accent), already in today's session (outlined "added", disabled), not addable right
 * now (muted, disabled). A successful add also gives a confirm haptic.
 */
@Composable
private fun AddToTodayBar(
    isInTodaySession: Boolean,
    isTodayLocked: Boolean,
    isAdding: Boolean,
    addMessage: AddToTodayMessage?,
    onAddToToday: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(addMessage) {
        if (addMessage == AddToTodayMessage.ADDED) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    val enabled = !isInTodaySession && !isTodayLocked && !isAdding
    val messageRes: Int? = when {
        addMessage == AddToTodayMessage.ADDED -> R.string.exercise_add_result_added
        addMessage == AddToTodayMessage.FAILED -> R.string.exercise_add_result_failed
        addMessage == AddToTodayMessage.NO_TRAINABLE_DAY -> R.string.exercise_add_result_no_session
        addMessage == AddToTodayMessage.DAY_LOCKED -> R.string.exercise_add_result_locked
        isInTodaySession -> null
        isTodayLocked -> R.string.exercise_add_result_locked
        else -> null
    }
    val isPositive = addMessage == AddToTodayMessage.ADDED

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(HrColors.Bg)
            .padding(start = HrDimens.ScreenPaddingHorizontal, end = HrDimens.ScreenPaddingHorizontal, top = 8.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (messageRes != null) {
            Text(
                text = stringResource(messageRes),
                style = HrType.bodyXS,
                color = if (isPositive) HrColors.Accent else HrColors.TextLow,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        val background = when {
            isInTodaySession -> Color.Transparent
            enabled -> HrColors.AccentFill
            else -> HrColors.Surface
        }
        val borderColor = when {
            isInTodaySession -> HrColors.Accent
            enabled -> HrColors.AccentFill
            else -> HrColors.Border
        }
        val textColor = when {
            isInTodaySession -> HrColors.Accent
            enabled -> HrColors.OnAccent
            else -> HrColors.TextFaint
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = HrDimens.CtaHeight)
                .clip(HrShapes.ButtonCta)
                .background(background)
                .border(Dimens.SelectedBorderWidth, borderColor, HrShapes.ButtonCta)
                .clickable(enabled = enabled, role = Role.Button, onClick = onAddToToday)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!isInTodaySession) {
                Icon(imageVector = FitVietIcons.Plus, contentDescription = null, tint = textColor, modifier = Modifier.size(18.dp))
                Box(Modifier.width(8.dp))
            }
            Text(
                text = stringResource(if (isInTodaySession) R.string.exercise_added else R.string.exercise_add_to_workout),
                style = HrType.button,
                color = textColor,
            )
        }
    }
}

/** Left-aligned underline tabs over a 1dp rail; each tab is a 48dp `Role.Tab` target. Tabs size
 * to their own label (`IntrinsicSize.Max`) so the underline matches the text width. */
@Composable
private fun ExerciseDetailTabRow(selected: ExerciseDetailTab, onSelect: (ExerciseDetailTab) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ExerciseDetailTab.entries.forEach { tab ->
                val isSelected = tab == selected
                Column(
                    modifier = Modifier
                        .width(IntrinsicSize.Max)
                        .heightIn(min = Dimens.MinTouchTarget)
                        .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(tab) })
                        .padding(horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Text(
                        text = tab.label(),
                        style = HrType.labelM,
                        color = if (isSelected) HrColors.Accent else HrColors.TextLow,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    Box(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(if (isSelected) HrColors.Accent else Color.Transparent),
                    )
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(HrColors.Border))
    }
}

@Composable
private fun HowToTabContent(guide: ExerciseInstructions.Split) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (guide.mistakes.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(HrShapes.CardRegular)
                    .background(HrColors.SurfaceAccent)
                    .border(1.dp, HrColors.BorderAccentDim, HrShapes.CardRegular)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(imageVector = FitVietIcons.AlertCircle, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(20.dp))
                    Text(text = stringResource(R.string.w3_exercise_mistakes_title), style = HrType.titleS, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })
                }
                guide.mistakes.forEach { line ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.semantics(mergeDescendants = true) { }) {
                        Box(
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(HrColors.Accent),
                        )
                        Text(text = line, style = HrType.bodyM, color = HrColors.TextMid, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(HrShapes.CardRegular)
                .background(HrColors.Surface)
                .border(1.dp, HrColors.Border, HrShapes.CardRegular)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(text = stringResource(R.string.exercise_instructions_title), style = HrType.titleS, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })
            if (guide.steps.isEmpty()) {
                Text(text = stringResource(R.string.w3_exercise_no_steps), style = HrType.bodyM, color = HrColors.TextLow)
            }
            guide.steps.forEachIndexed { index, step ->
                val stepLabel = stringResource(R.string.w3_exercise_step_cd, index + 1)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "$stepLabel. $step" },
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(HrColors.SurfaceAccent)
                            .border(1.dp, HrColors.BorderAccentDim, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = (index + 1).toString(), style = HrType.labelS, color = HrColors.Accent)
                    }
                    Text(text = step, style = HrType.bodyM, color = HrColors.TextMid, modifier = Modifier.weight(1f).padding(top = 4.dp))
                }
            }
        }
    }
}

/** Muscle chips always render (primary + secondary), so the tab is never blank; the involvement
 * card adds the editorial % split when the exercise has one. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MusclesTabContent(exercise: ExerciseEntity) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            InfoChip(text = exercise.primaryMuscle, highlighted = true)
            exercise.secondaryMuscles.forEach { InfoChip(text = it, highlighted = false) }
        }
        com.fitviet.app.ui.common.musclemap.ExerciseMuscleMap(exercise.primaryMuscle, exercise.secondaryMuscles, exercise.muscleGroupCode)
        MuscleInvolvementCard(exercise = exercise)
    }
}

@Composable
private fun ProgressTabContent(progress: ExerciseProgressSummary, sessionCount: Int) {
    if (progress.points.isEmpty()) {
        HrEmptyState(
            title = stringResource(R.string.w3_exercise_progress_empty_title),
            body = stringResource(R.string.exercise_progress_empty),
            icon = FitVietIcons.Trophy,
            modifier = Modifier.padding(top = 0.dp),
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val tile = Modifier.weight(1f).fillMaxHeight()
            if (progress.hasLoad) {
                SuggestedTile(
                    value = stringResource(R.string.w3_kg_value, formatWeight(progress.best?.estimatedOneRepMaxKg ?: 0.0)),
                    label = stringResource(R.string.w3_exercise_pr_e1rm),
                    modifier = tile,
                    accent = true,
                )
                SuggestedTile(stringResource(R.string.w3_kg_value, formatWeight(progress.heaviestKg)), stringResource(R.string.w3_exercise_pr_heaviest), tile)
            } else {
                SuggestedTile(progress.bestReps.toString(), stringResource(R.string.w3_exercise_pr_reps), tile, accent = true)
            }
            SuggestedTile(sessionCount.toString(), stringResource(R.string.w3_exercise_sessions), tile)
        }
        if (progress.points.size >= 2) ProgressChartCard(progress)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(HrShapes.CardRegular)
                .background(HrColors.Surface)
                .border(1.dp, HrColors.Border, HrShapes.CardRegular)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = stringResource(R.string.w3_exercise_recent_title), style = HrType.titleS, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })
            progress.recent.forEach { entry -> ProgressHistoryRow(entry, isBest = progress.best?.date == entry.date) }
        }
    }
}

/**
 * Estimated 1RM (or reps, for bodyweight work) over time. Hand-drawn on a [Canvas] — the app has no
 * chart library. The line draws in once (skipped under reduced motion); the PR point gets a ring.
 * TalkBack reads one summary sentence instead of the shapes.
 */
@Composable
private fun ProgressChartCard(progress: ExerciseProgressSummary) {
    val values = progress.points.map { if (progress.hasLoad) it.estimatedOneRepMaxKg else it.reps.toDouble() }
    val bestIndex = progress.points.indexOf(progress.best)
    val reducedMotion = rememberReducedMotion()
    var started by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) { started = true }
    val reveal by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(if (reducedMotion) 0 else 700),
        label = "chartReveal",
    )
    val first = values.first()
    val last = values.last()
    val title = stringResource(if (progress.hasLoad) R.string.w3_exercise_chart_e1rm else R.string.w3_exercise_chart_reps)
    val description = stringResource(
        R.string.w3_exercise_chart_cd,
        title,
        if (progress.hasLoad) stringResource(R.string.w3_kg_value, formatWeight(first)) else first.roundToInt().toString(),
        if (progress.hasLoad) stringResource(R.string.w3_kg_value, formatWeight(last)) else last.roundToInt().toString(),
        values.size,
    )
    val accent = HrColors.Accent
    val grid = HrColors.Border
    val surface = HrColors.Surface
    val change = progress.change
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .clearAndSetSemantics { contentDescription = description }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = title, style = HrType.titleS, color = HrColors.TextHi, modifier = Modifier.weight(1f))
            val changeText = when {
                change > 0.05 -> "+" + if (progress.hasLoad) formatWeight(change) + " kg" else change.roundToInt().toString()
                change < -0.05 -> "−" + if (progress.hasLoad) formatWeight(-change) + " kg" else (-change).roundToInt().toString()
                else -> "±0"
            }
            Text(text = changeText, style = HrType.labelM, color = if (change > 0.05) HrColors.Accent else HrColors.TextLow)
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
            val minV = values.min()
            val maxV = values.max()
            val span = (maxV - minV).takeIf { it > 0.0 } ?: 1.0
            val padY = 10.dp.toPx()
            val usableH = size.height - padY * 2
            fun x(i: Int) = if (values.size == 1) size.width / 2 else i * size.width / (values.size - 1)
            fun y(v: Double) = padY + usableH - ((v - minV) / span * usableH).toFloat()
            // Grid: three faint horizontals.
            repeat(3) { row ->
                val gy = padY + usableH * row / 2f
                drawLine(grid, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.dp.toPx())
            }
            val revealX = size.width * reveal
            val line = Path()
            val fill = Path()
            values.forEachIndexed { i, v ->
                val px = x(i)
                val py = y(v)
                if (i == 0) {
                    line.moveTo(px, py)
                    fill.moveTo(px, size.height)
                    fill.lineTo(px, py)
                } else {
                    line.lineTo(px, py)
                    fill.lineTo(px, py)
                }
            }
            fill.lineTo(x(values.lastIndex), size.height)
            fill.close()
            drawContext.canvas.save()
            drawContext.canvas.clipRect(0f, 0f, revealX.coerceAtLeast(1f), size.height)
            drawPath(fill, Brush.verticalGradient(listOf(accent.copy(alpha = 0.22f), accent.copy(alpha = 0f))))
            drawPath(line, accent, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            values.forEachIndexed { i, v ->
                val center = Offset(x(i), y(v))
                if (i == bestIndex) {
                    drawCircle(accent, radius = 7.dp.toPx(), center = center, style = Stroke(width = 2.dp.toPx()))
                    drawCircle(accent, radius = 3.5.dp.toPx(), center = center)
                } else {
                    drawCircle(surface, radius = 3.5.dp.toPx(), center = center)
                    drawCircle(accent, radius = 3.5.dp.toPx(), center = center, style = Stroke(width = 1.5.dp.toPx()))
                }
            }
            drawContext.canvas.restore()
        }
        Row {
            Text(text = formatShortDate(progress.points.first().date), style = HrType.caption, color = HrColors.TextFaint, modifier = Modifier.weight(1f))
            Text(text = formatShortDate(progress.points.last().date), style = HrType.caption, color = HrColors.TextFaint)
        }
    }
}

/** "3" rather than "3–3" when the range is a single value. */
@Composable
private fun rangeText(min: Int, max: Int): String =
    if (min == max) min.toString() else stringResource(R.string.exercise_sets_range, min, max)

private fun formatShortDate(date: java.time.LocalDate): String = "${date.dayOfMonth}/${date.monthValue}"

@Composable
private fun ProgressHistoryRow(entry: ExerciseHistoryEntry, isBest: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${entry.date.dayOfMonth}/${entry.date.monthValue}/${entry.date.year}",
            style = HrType.bodyM,
            color = HrColors.TextHi,
            modifier = Modifier.weight(1f),
        )
        if (isBest) {
            Text(
                text = stringResource(R.string.w3_exercise_pr_badge),
                style = HrType.labelXS,
                color = HrColors.OnAccent,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .clip(PillShape)
                    .background(HrColors.AccentFill)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        Text(
            text = if (entry.weightKg > 0.0) {
                "${formatWeight(entry.weightKg)} kg × ${stringResource(R.string.exercise_progress_reps, entry.reps)}"
            } else {
                stringResource(R.string.exercise_progress_reps, entry.reps)
            },
            style = HrType.bodyM,
            color = HrColors.TextLow,
        )
    }
}

@Composable
private fun AlternativesSection(alternatives: List<ExerciseEntity>, onOpenExercise: (Long) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(imageVector = FitVietIcons.Swap, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(20.dp))
                Text(text = stringResource(R.string.w3_exercise_alternatives_title), style = HrType.titleM, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })
            }
            Text(text = stringResource(R.string.w3_exercise_alternatives_body), style = HrType.bodyS, color = HrColors.TextLow)
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = HrDimens.ScreenPaddingHorizontal),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(alternatives, key = { it.id }) { alternative ->
                Column(
                    modifier = Modifier
                        .width(150.dp)
                        .clip(HrShapes.CardRegular)
                        .background(HrColors.Surface)
                        .border(1.dp, HrColors.Border, HrShapes.CardRegular)
                        .clickable(role = Role.Button) { onOpenExercise(alternative.id) }
                        .semantics(mergeDescendants = true) { }
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ExerciseThumbnail(
                        exercise = alternative,
                        size = 134.dp,
                        modifier = Modifier.hrSharedElement(SharedKeys.exerciseMedia(alternative.id)).height(90.dp),
                    )
                    Text(text = alternative.nameVi, style = HrType.labelM, color = HrColors.TextHi, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 2.dp))
                    Text(text = alternative.equipment, style = HrType.caption, color = HrColors.TextLow, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 2.dp))
                }
            }
        }
    }
}

@Composable
private fun InfoChip(text: String, highlighted: Boolean) {
    Box(
        modifier = Modifier
            .clip(PillShape)
            .background(if (highlighted) HrColors.SurfaceAccent else HrColors.Surface)
            .border(1.dp, if (highlighted) HrColors.BorderAccentDim else HrColors.Border, PillShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(text = text, style = HrType.labelS, color = if (highlighted) HrColors.Accent else HrColors.TextMid)
    }
}

/** Gate 45 — renders the validated `involvementPercents`; hidden when the list is empty (the
 * deliberate "no clean split" signal, not missing data). */
@Composable
private fun MuscleInvolvementCard(exercise: ExerciseEntity) {
    if (exercise.involvementPercents.isEmpty()) return
    val muscleLabels = listOf(exercise.primaryMuscle) + exercise.secondaryMuscles

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text = stringResource(R.string.exercise_involvement_title), style = HrType.titleS, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })
        muscleLabels.forEachIndexed { index, label ->
            val percent = exercise.involvementPercents.getOrElse(index) { 0 }
            InvolvementRow(label = label, percent = percent, color = involvementBarColor(index))
        }
        Text(text = stringResource(R.string.exercise_involvement_caption), style = HrType.caption, color = HrColors.TextFaint)
    }
}

@Composable
private fun InvolvementRow(label: String, percent: Int, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.semantics(mergeDescendants = true) { },
    ) {
        Text(
            text = label,
            style = HrType.bodyXS,
            color = HrColors.TextLow,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(96.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(HrShapes.CardSmall)
                .background(HrColors.BarDim),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth((percent / 100f).coerceIn(0f, 1f))
                    .clip(HrShapes.CardSmall)
                    .background(color),
            )
        }
        // Fixed text colour (not the bar's faded tier colour) so the number stays ≥4.5:1.
        Text(text = "$percent%", style = HrType.titleS, color = HrColors.TextMid, textAlign = TextAlign.End, modifier = Modifier.width(48.dp))
    }
}

/** Descending accent alpha per tier, floored so every tier's fill stays legible (Gate 3d review). */
private fun involvementBarColor(index: Int): Color = when (index) {
    0 -> HrColors.Accent
    else -> HrColors.Accent.copy(alpha = (1f - 0.15f * index).coerceAtLeast(0.55f))
}

@Composable
private fun SuggestedTile(value: String, label: String, modifier: Modifier = Modifier, accent: Boolean = false) {
    Column(
        modifier = modifier
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .semantics(mergeDescendants = true) { }
            .padding(horizontal = 6.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = value, style = HrType.titleM, color = if (accent) HrColors.Accent else HrColors.TextHi, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(text = label, style = HrType.bodyXS, color = HrColors.TextLow, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 2.dp))
    }
}
