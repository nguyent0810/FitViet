package com.fitviet.app.ui.exercise

import com.fitviet.app.ui.common.SharedKeys
import com.fitviet.app.ui.common.overlineCase
import com.fitviet.app.ui.common.hrSharedElement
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import java.util.Locale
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
import com.fitviet.app.ui.common.HrAutoShrinkText
import com.fitviet.app.ui.common.charts.HrLineChart
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.feedback.HapticEvent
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
    /** W3-A — "Sửa" on a custom exercise; null hides it. */
    onEditCustom: ((Long) -> Unit)? = null,
    /** R2 — a variant chip: show that family member instead of this one (replaces, not stacks). */
    onSwitchVariant: (Long) -> Unit = onOpenExercise,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().background(HrColors.Bg)) {
        val exercise = uiState.exercise
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HrBackChip(onClick = onBack)
            Text(
                text = stringResource(R.string.exercise_back),
                style = HrType.bodyS,
                color = HrColors.TextLow,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (exercise != null && exercise.isCustom && exercise.deletedAt == null && onEditCustom != null) {
                EditCustomButton(onClick = { onEditCustom(exercise.id) })
            }
        }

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
                onSwitchVariant = onSwitchVariant,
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
    onSwitchVariant: (Long) -> Unit,
) {
    // rememberSaveable so the selected tab/frame survive rotation.
    var selectedTab by rememberSaveable { mutableStateOf(ExerciseDetailTab.HOW_TO) }
    var pinnedFrame by rememberSaveable(exercise.id) { mutableStateOf<Int?>(null) }
    val photoCount = remember(exercise.nameVi) { exercisePhotosFor(exercise.nameVi).size }
    // R2 — English UI shows the English instructions when the catalog has them.
    val english = (LocalConfiguration.current.locales[0] ?: Locale.ROOT).language == "en"
    val instructions = if (english && exercise.instructionsEn.isNotEmpty()) exercise.instructionsEn else exercise.instructions
    val guide = remember(instructions) { ExerciseInstructions.split(instructions) }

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

            if (uiState.variants.size >= 2) {
                VariantChips(current = exercise, variants = uiState.variants, english = english, onSelect = onSwitchVariant)
            }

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

/** W3-A — the custom exercise's "Sửa" pill (edit form, which also offers delete). */
@Composable
private fun EditCustomButton(onClick: () -> Unit) {
    val label = stringResource(R.string.w3a_custom_edit_a11y)
    Row(
        modifier = Modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(PillShape)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .clip(PillShape)
                .border(1.dp, HrColors.BorderAccentDim, PillShape)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(imageVector = FitVietIcons.Pencil, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(16.dp))
            Text(text = stringResource(R.string.w3a_custom_edit), style = HrType.labelS, color = HrColors.Accent, modifier = Modifier.padding(start = 6.dp))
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
            if (exercise.isCustom) InfoChip(text = stringResource(R.string.w3a_custom_badge), highlighted = true)
            if (group != null) InfoChip(text = stringResource(group.labelRes()), highlighted = !exercise.isCustom)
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
    val haptics = rememberHrHaptics()
    LaunchedEffect(addMessage) {
        when (addMessage) {
            AddToTodayMessage.ADDED -> haptics.perform(HapticEvent.Confirm)
            AddToTodayMessage.FAILED, AddToTodayMessage.NO_TRAINABLE_DAY, AddToTodayMessage.DAY_LOCKED -> haptics.perform(HapticEvent.Reject)
            AddToTodayMessage.ALREADY_IN_SESSION, null -> Unit
        }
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
            guide.setup?.let { setup -> GuideNote(label = stringResource(R.string.r2lib_howto_setup), text = setup) }
            if (guide.steps.isEmpty() && guide.setup == null) {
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
            guide.breathing?.let { breathing -> GuideNote(label = stringResource(R.string.r2lib_howto_breathing), text = breathing) }
        }
    }
}

/** R2 — the starting position / breathing line of the instruction template: a small overline
 * label over the text, read as one item by TalkBack. */
@Composable
private fun GuideNote(label: String, text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Bg)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) { },
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(text = label.overlineCase(), style = HrType.overline, color = HrColors.Accent)
        Text(text = text, style = HrType.bodyM, color = HrColors.TextMid)
    }
}

/**
 * R2 — the exercise's variant family as a row of chips (base first). The current one is selected;
 * tapping another shows it in place of this one. Labels are the short variant labels ("Tạ đơn",
 * "Ghế nghiêng"), falling back to the name.
 */
@Composable
private fun VariantChips(current: ExerciseEntity, variants: List<ExerciseEntity>, english: Boolean, onSelect: (Long) -> Unit) {
    val haptics = rememberHrHaptics()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.r2lib_variants_title).overlineCase(),
            style = HrType.overline,
            color = HrColors.TextLow,
            modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal).semantics { heading() },
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            contentPadding = PaddingValues(horizontal = HrDimens.ScreenPaddingHorizontal),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(variants, key = { it.id }) { variant ->
                val label = (if (english) variant.variantLabelEn else variant.variantLabelVi)?.takeIf { it.isNotBlank() } ?: variant.nameVi
                val selected = variant.id == current.id
                val currentCd = stringResource(R.string.r2lib_variant_current_cd, label)
                Box(
                    modifier = Modifier
                        .heightIn(min = Dimens.MinTouchTarget)
                        .clip(PillShape)
                        .selectable(
                            selected = selected,
                            role = Role.RadioButton,
                            onClick = {
                                if (!selected) {
                                    haptics.perform(HapticEvent.Tick)
                                    onSelect(variant.id)
                                }
                            },
                        )
                        .semantics { if (selected) contentDescription = currentCd },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = HrType.labelS,
                        color = if (selected) HrColors.OnAccent else HrColors.TextMid,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(PillShape)
                            .background(if (selected) HrColors.AccentFill else HrColors.Surface)
                            .border(1.dp, if (selected) HrColors.AccentFill else HrColors.Border, PillShape)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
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
internal fun ProgressTabContent(progress: ExerciseProgressSummary, sessionCount: Int) {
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
 * Estimated 1RM (or reps, for bodyweight work) over time, drawn by the shared [HrLineChart] so it
 * looks and animates exactly like the Progress tab's record chart (W2-H): area fill, faint grid,
 * the best point ringed and labelled "PR …" on the chart. TalkBack reads one summary sentence.
 */
@Composable
private fun ProgressChartCard(progress: ExerciseProgressSummary) {
    val values = progress.points.map { if (progress.hasLoad) it.estimatedOneRepMaxKg else it.reps.toDouble() }
    // A long history is grouped into at most 30 points (each the best of its stretch) so the line
    // stays legible; the record is always one of them.
    val chartValues = remember(values) { ExerciseChartSeries.bucketBest(values) }
    val bestIndex = remember(chartValues) { ExerciseChartSeries.bestIndex(chartValues) }
    val first = values.first()
    val last = values.last()
    val title = stringResource(if (progress.hasLoad) R.string.w3_exercise_chart_e1rm else R.string.w3_exercise_chart_reps)
    val description = stringResource(
        R.string.w3_exercise_chart_cd,
        title,
        chartValueText(first, progress.hasLoad),
        chartValueText(last, progress.hasLoad),
        values.size,
    )
    val change = progress.change
    val changeText = when {
        change > 0.05 -> if (progress.hasLoad) stringResource(R.string.w3a_chart_change_up_kg, formatWeight(change)) else change.roundToInt().let { pluralStringResource(R.plurals.w3a_chart_change_up_reps, it, it) }
        change < -0.05 -> if (progress.hasLoad) stringResource(R.string.w3a_chart_change_down_kg, formatWeight(-change)) else (-change).roundToInt().let { pluralStringResource(R.plurals.w3a_chart_change_down_reps, it, it) }
        else -> stringResource(R.string.w3a_chart_change_flat)
    }
    val prLabel = bestIndex?.let { index ->
        if (progress.hasLoad) {
            stringResource(R.string.w2h_pr_label, formatWeight(chartValues[index]))
        } else {
            chartValues[index].roundToInt().let { pluralStringResource(R.plurals.w3a_chart_pr_reps, it, it) }
        }
    }
    val firstDate = progress.points.first().date
    val lastDate = progress.points.last().date
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.semantics(mergeDescendants = true) { }) {
            Text(text = title, style = HrType.titleS, color = HrColors.TextHi, modifier = Modifier.weight(1f).semantics { heading() })
            Text(text = changeText, style = HrType.labelM, color = if (change > 0.05) HrColors.Accent else HrColors.TextLow)
        }
        HrLineChart(
            values = chartValues,
            startLabel = stringResource(R.string.w2h_short_date, firstDate.dayOfMonth, firstDate.monthValue),
            endLabel = stringResource(R.string.w2h_short_date, lastDate.dayOfMonth, lastDate.monthValue),
            description = description,
            prIndex = bestIndex,
            prLabel = prLabel,
        )
    }
}

@Composable
private fun chartValueText(value: Double, hasLoad: Boolean): String =
    if (hasLoad) stringResource(R.string.w3_kg_value, formatWeight(value)) else value.roundToInt().toString()

/** "3" rather than "3–3" when the range is a single value. */
@Composable
private fun rangeText(min: Int, max: Int): String =
    if (min == max) min.toString() else stringResource(R.string.exercise_sets_range, min, max)

@Composable
private fun ProgressHistoryRow(entry: ExerciseHistoryEntry, isBest: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.w3a_history_date, entry.date.dayOfMonth, entry.date.monthValue, entry.date.year),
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
                stringResource(R.string.w3a_history_load, formatWeight(entry.weightKg), stringResource(R.string.exercise_progress_reps, entry.reps))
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
        // One line that shrinks instead of "102,…" at large font sizes (W3-A).
        HrAutoShrinkText(
            text = value,
            maxFontSize = HrType.titleM.fontSize,
            minFontSize = HrType.MinTextSize,
            color = if (accent) HrColors.Accent else HrColors.TextHi,
            fontFamily = HrType.titleM.fontFamily,
            fontWeight = HrType.titleM.fontWeight,
        )
        Text(text = label, style = HrType.bodyXS, color = HrColors.TextLow, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 2.dp))
    }
}
