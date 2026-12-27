package com.fitviet.app.ui.exercise

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.domain.CustomExerciseInput
import com.fitviet.app.domain.CustomExerciseRules
import com.fitviet.app.domain.CustomMotion
import com.fitviet.app.domain.CustomMotionGroup
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.ui.common.HrSelectableChip
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.PillShape

/**
 * r2-motion-polish — the "Kiểu chuyển động" section of the custom exercise form: a live preview of the
 * animation the exercise will get (the same engine and derivation as a saved custom row), the form's
 * suggestions for the chosen muscle group and equipment as quick picks, and every movement grouped by
 * body area behind "Tất cả kiểu chuyển động". The choice is optional; without one the exercise keeps
 * the placeholder.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomMotionSection(
    uiState: CustomExerciseUiState,
    muscleLabel: String?,
    equipmentLabel: String,
    onSelect: (CustomMotion) -> Unit,
    onClear: () -> Unit,
) {
    var showAll by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = stringResource(R.string.custom_motion_label), style = HrType.labelS, color = HrColors.TextLow)
            Text(text = stringResource(R.string.custom_motion_hint), style = HrType.bodyXS, color = HrColors.TextLow)
        }
        CustomMotionPreview(uiState = uiState)

        val suggestions = uiState.motionSuggestions
        if (suggestions.isEmpty()) {
            Text(text = stringResource(R.string.custom_motion_pick_group_first), style = HrType.bodyS, color = HrColors.TextLow)
        } else {
            Text(
                text = stringResource(R.string.custom_motion_suggested_for, muscleLabel.orEmpty(), equipmentLabel),
                style = HrType.bodyS,
                color = HrColors.TextMid,
            )
            FlowRow(
                modifier = Modifier.selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                suggestions.forEach { motion ->
                    HrSelectableChip(
                        label = stringResource(motion.labelRes()),
                        selected = uiState.motion == motion,
                        onClick = { onSelect(motion) },
                    )
                }
            }
        }

        ShowAllToggle(expanded = showAll, onToggle = { showAll = !showAll })
        AnimatedVisibility(
            visible = showAll,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                CustomMotionGroup.entries.forEach { group ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(group.labelRes()),
                            style = HrType.labelXS,
                            color = HrColors.TextLow,
                            modifier = Modifier.semantics { heading() },
                        )
                        FlowRow(
                            modifier = Modifier.selectableGroup(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CustomMotion.entries.filter { it.group == group }.forEach { motion ->
                                HrSelectableChip(
                                    label = stringResource(motion.labelRes()),
                                    selected = uiState.motion == motion,
                                    onClick = { onSelect(motion) },
                                )
                            }
                        }
                    }
                }
                HrSelectableChip(
                    label = stringResource(R.string.custom_motion_none),
                    selected = uiState.motion == null,
                    onClick = onClear,
                )
            }
        }
    }
}

/** The animation the form's current choices give (looping, theme-aware); a quiet empty state without a movement. */
@Composable
private fun CustomMotionPreview(uiState: CustomExerciseUiState) {
    val motion = uiState.motion
    val group = uiState.muscleGroup ?: MuscleGroup.FUNCTIONAL
    // A stand-in row built exactly like the saved one, so the preview is what the library will show.
    // Its uuid / updatedAt make one cache key per (movement, equipment, muscle) combination.
    val preview = remember(motion, uiState.equipment, group) {
        motion?.let {
            CustomExerciseRules.toEntity(CustomExerciseInput(name = "preview", muscleGroup = group, equipment = uiState.equipment, motion = it))
                .copy(uuid = "custom-motion-preview", updatedAt = (it.ordinal * 1_000L + group.ordinal) * 100L + uiState.equipment.hashCode().mod(100))
        }
    }
    val name = motion?.let { stringResource(it.labelRes()) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(PREVIEW_HEIGHT)
            .clip(HrShapes.CardRegular)
            .background(HrColors.IllustrationPaper)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular),
    ) {
        Crossfade(targetState = preview, label = "customMotionPreview") { entity ->
            if (entity == null) {
                PreviewEmpty()
            } else {
                PreviewAnimation(entity = entity, description = stringResource(R.string.custom_motion_preview_cd, name.orEmpty()))
            }
        }
        if (motion != null && uiState.motionSuggested) {
            Text(
                text = stringResource(R.string.custom_motion_suggested_badge),
                style = HrType.labelXS,
                color = HrColors.Accent,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(PillShape)
                    .background(HrColors.Surface.copy(alpha = 0.92f))
                    .border(1.dp, HrColors.Border, PillShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun PreviewAnimation(entity: com.fitviet.app.data.local.entity.ExerciseEntity, description: String) {
    when (val lookup = rememberExerciseMotion(entity)) {
        null -> Box(modifier = Modifier.fillMaxSize())
        MotionLookup.None -> ExercisePlaceholder(exercise = entity, large = true, modifier = Modifier.fillMaxSize())
        is MotionLookup.Ready -> ExerciseMotionCanvas(
            runtime = lookup.runtime,
            playing = true,
            contentDescription = description,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun PreviewEmpty() {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(FitVietIcons.Play, contentDescription = null, tint = HrColors.TextLow, modifier = Modifier.size(36.dp))
        Text(text = stringResource(R.string.custom_motion_preview_empty), style = HrType.labelM, color = HrColors.TextMid, textAlign = TextAlign.Center)
        Text(text = stringResource(R.string.custom_motion_preview_empty_body), style = HrType.bodyXS, color = HrColors.TextLow, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ShowAllToggle(expanded: Boolean, onToggle: () -> Unit) {
    val label = stringResource(if (expanded) R.string.custom_motion_hide_all else R.string.custom_motion_show_all)
    Row(
        modifier = Modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(PillShape)
            .clickable(role = Role.Button, onClick = onToggle)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(text = label, style = HrType.labelM, color = HrColors.Accent)
        Icon(
            imageVector = if (expanded) FitVietIcons.ChevronUp else FitVietIcons.ChevronDown,
            contentDescription = null,
            tint = HrColors.Accent,
            modifier = Modifier.size(18.dp),
        )
    }
}

private val PREVIEW_HEIGHT = 188.dp

@StringRes
internal fun CustomMotionGroup.labelRes(): Int = when (this) {
    CustomMotionGroup.LEGS -> R.string.custom_motion_group_legs
    CustomMotionGroup.PUSH -> R.string.custom_motion_group_push
    CustomMotionGroup.PULL -> R.string.custom_motion_group_pull
    CustomMotionGroup.ARMS -> R.string.custom_motion_group_arms
    CustomMotionGroup.CORE -> R.string.custom_motion_group_core
    CustomMotionGroup.FULL_BODY -> R.string.custom_motion_group_full_body
}

@StringRes
internal fun CustomMotion.labelRes(): Int = when (this) {
    CustomMotion.SQUAT -> R.string.custom_motion_squat
    CustomMotion.LUNGE -> R.string.custom_motion_lunge
    CustomMotion.HINGE -> R.string.custom_motion_hinge
    CustomMotion.HIP_THRUST -> R.string.custom_motion_hip_thrust
    CustomMotion.LEG_EXTENSION -> R.string.custom_motion_leg_extension
    CustomMotion.LEG_CURL -> R.string.custom_motion_leg_curl
    CustomMotion.GLUTE_KICKBACK -> R.string.custom_motion_glute_kickback
    CustomMotion.CALF_RAISE -> R.string.custom_motion_calf_raise
    CustomMotion.BENCH_PRESS -> R.string.custom_motion_bench_press
    CustomMotion.CHEST_PRESS -> R.string.custom_motion_chest_press
    CustomMotion.PUSH_UP -> R.string.custom_motion_push_up
    CustomMotion.CHEST_FLY -> R.string.custom_motion_chest_fly
    CustomMotion.SHOULDER_PRESS -> R.string.custom_motion_shoulder_press
    CustomMotion.DIP -> R.string.custom_motion_dip
    CustomMotion.ROW -> R.string.custom_motion_row
    CustomMotion.PULLDOWN -> R.string.custom_motion_pulldown
    CustomMotion.PULL_UP -> R.string.custom_motion_pull_up
    CustomMotion.BICEPS_CURL -> R.string.custom_motion_biceps_curl
    CustomMotion.TRICEPS_EXTENSION -> R.string.custom_motion_triceps_extension
    CustomMotion.TRICEPS_KICKBACK -> R.string.custom_motion_triceps_kickback
    CustomMotion.LATERAL_RAISE -> R.string.custom_motion_lateral_raise
    CustomMotion.REAR_DELT_FLY -> R.string.custom_motion_rear_delt_fly
    CustomMotion.WRIST_CURL -> R.string.custom_motion_wrist_curl
    CustomMotion.CRUNCH -> R.string.custom_motion_crunch
    CustomMotion.LEG_RAISE -> R.string.custom_motion_leg_raise
    CustomMotion.PLANK -> R.string.custom_motion_plank
    CustomMotion.SIDE_BEND -> R.string.custom_motion_side_bend
    CustomMotion.TWIST -> R.string.custom_motion_twist
    CustomMotion.ANTI_ROTATION -> R.string.custom_motion_anti_rotation
    CustomMotion.CARRY -> R.string.custom_motion_carry
    CustomMotion.JUMP -> R.string.custom_motion_jump
    CustomMotion.CARDIO -> R.string.custom_motion_cardio
    CustomMotion.STRETCH -> R.string.custom_motion_stretch
}
