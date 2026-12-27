package com.fitviet.app.ui.exercise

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.exercise.motion.Ink
import com.fitviet.app.ui.exercise.motion.MotionClip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.fitviet.app.ui.exercise.motion.rememberMotionPalette
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.PillShape
import kotlin.math.abs

/** Camera presets of the hero player. [yaw] follows the engine: 0 = side view, 90 = front view. */
internal enum class MotionAngle(val yaw: Float, val labelRes: Int) {
    SIDE(0f, R.string.motion_angle_side),
    QUARTER(35f, R.string.motion_angle_quarter),
    FRONT(90f, R.string.motion_angle_front),
    ;

    companion object {
        /** The preset closest to the exercise's authored camera: selected first, and drawn with the authored yaw exactly. */
        fun nearest(authoredYaw: Float): MotionAngle = entries.minBy { abs(it.yaw - authoredYaw.coerceIn(0f, 90f)) }

        /** The yaw to render for [angle]: null (the authored camera) for the authored preset. */
        fun yawFor(angle: MotionAngle, authoredYaw: Float): Float? = if (angle == nearest(authoredYaw)) null else angle.yaw
    }
}

/**
 * The exercise detail hero: the looping animation with play/pause and 0.5×/1× speed on the card, a
 * camera-angle switch (side / 3/4 / front) and a muscle legend whose swatches are the exact highlight
 * colours of the figure. Starts paused on the still under reduced motion (play stays available). The
 * card carries [heroModifier] (the shared-bounds transition from the list thumbnail).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExerciseHeroPlayer(
    exercise: ExerciseEntity,
    modifier: Modifier = Modifier,
    heroModifier: Modifier = Modifier,
    height: Dp = 280.dp,
) {
    val lookup = rememberExerciseMotion(exercise)
    val reducedMotion = rememberReducedMotion()
    val haptics = rememberHrHaptics()
    var playing by rememberSaveable(exercise.id) { mutableStateOf(!reducedMotion) }
    var speed by rememberSaveable(exercise.id) { mutableFloatStateOf(1f) }
    val runtime = (lookup as? MotionLookup.Ready)?.runtime
    val authoredYaw = runtime?.spec?.camera?.yaw ?: 0f
    var angle by rememberSaveable(exercise.id) { mutableStateOf<MotionAngle?>(null) }
    val shownAngle = angle ?: MotionAngle.nearest(authoredYaw)
    // Lying exercises: "Chính diện" looks from the feet end, raised, instead of up the legs (design doc §11).
    val lyingFeetYaw by produceState<Float?>(initialValue = null, runtime, exercise.bodyPosition) {
        val spec = runtime?.spec
        value = if (spec == null || exercise.bodyPosition !in MotionFraming.LYING_POSITIONS) {
            null
        } else {
            withContext(Dispatchers.Default) { runCatching { MotionFraming.feetEndYaw(MotionClip(spec).staticSkeleton()) }.getOrNull() }
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = heroModifier
                .fillMaxWidth()
                .height(height)
                .clip(HrShapes.CardRegular)
                .background(HrColors.IllustrationPaper)
                .border(1.dp, HrColors.Border, HrShapes.CardRegular),
        ) {
            when (lookup) {
                null -> Unit
                MotionLookup.None -> ExercisePlaceholder(exercise = exercise, large = true, modifier = Modifier.fillMaxSize())
                is MotionLookup.Ready -> {
                    ExerciseMotionCanvas(
                        runtime = lookup.runtime,
                        playing = playing,
                        speed = speed,
                        camera = runtime?.spec?.camera?.let { MotionFraming.heroCamera(shownAngle, it, lyingFeetYaw) },
                        contentDescription = stringResource(R.string.motion_hero_cd, exercise.nameVi),
                        // The user's own play button wins over reduced motion; it only sets the initial state.
                        reducedMotionAware = false,
                        // The bottom strip is the controls' own: the figure (feet, bench legs) never runs under them.
                        modifier = Modifier.fillMaxSize().padding(bottom = CONTROLS_SAFE_AREA),
                    )
                    Row(
                        modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SpeedPill(speed = speed, onToggle = {
                            haptics.perform(HapticEvent.Tick)
                            speed = if (speed == 1f) 0.5f else 1f
                        })
                        PlayPauseButton(playing = playing, onToggle = {
                            haptics.perform(HapticEvent.Tick)
                            playing = !playing
                        })
                    }
                }
            }
        }
        if (runtime != null) {
            AngleSelector(selected = shownAngle, onSelect = {
                haptics.perform(HapticEvent.Tick)
                angle = it
            })
            MuscleLegend(exercise = exercise, hasPrimary = runtime.spec.primary.isNotEmpty(), hasSecondary = runtime.spec.secondary.isNotEmpty())
        }
    }
}

/** Bottom strip of the hero card kept free of the figure for the speed / play controls (48dp targets, 40dp chips). */
private val CONTROLS_SAFE_AREA = 40.dp

/** A frosted chip on the card: readable over the paper in both themes. */
@Composable
private fun Modifier.onCardChip(shape: androidx.compose.ui.graphics.Shape): Modifier = this
    .clip(shape)
    .background(HrColors.Surface.copy(alpha = 0.92f))
    .border(1.dp, HrColors.Border, shape)

@Composable
private fun PlayPauseButton(playing: Boolean, onToggle: () -> Unit) {
    val label = stringResource(if (playing) R.string.motion_pause else R.string.motion_play)
    Box(
        modifier = Modifier
            .size(Dimens.MinTouchTarget)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onToggle)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(modifier = Modifier.size(40.dp).onCardChip(CircleShape), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (playing) FitVietIcons.Pause else FitVietIcons.Play,
                contentDescription = null,
                tint = HrColors.TextHi,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun SpeedPill(speed: Float, onToggle: () -> Unit) {
    val value = stringResource(if (speed == 1f) R.string.motion_speed_normal else R.string.motion_speed_slow)
    val a11y = stringResource(R.string.motion_speed_a11y, value)
    Box(
        modifier = Modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .widthIn(min = Dimens.MinTouchTarget)
            .clip(PillShape)
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics { contentDescription = a11y },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .onCardChip(PillShape)
                .then(if (speed != 1f) Modifier.border(1.dp, HrColors.Accent, PillShape) else Modifier)
                .padding(horizontal = 12.dp, vertical = 9.dp),
        ) {
            Text(text = value, style = HrType.labelS, color = if (speed != 1f) HrColors.Accent else HrColors.TextHi, maxLines = 1)
        }
    }
}

/** Side · 3/4 · Front, in the same segmented style as the rest of the detail screen. */
@Composable
private fun AngleSelector(selected: MotionAngle, onSelect: (MotionAngle) -> Unit) {
    val groupLabel = stringResource(R.string.motion_angle_label)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PillShape)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, PillShape)
            .padding(3.dp)
            .semantics { contentDescription = groupLabel }
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = FitVietIcons.Camera,
            contentDescription = null,
            tint = HrColors.TextLow,
            modifier = Modifier.padding(start = 10.dp, end = 4.dp).size(16.dp),
        )
        MotionAngle.entries.forEach { angle ->
            val isSelected = angle == selected
            val label = stringResource(angle.labelRes)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = Dimens.MinTouchTarget - 6.dp)
                    .clip(PillShape)
                    .background(if (isSelected) HrColors.AccentFill else Color.Transparent)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(angle) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = HrType.labelS,
                    color = if (isSelected) HrColors.OnAccent else HrColors.TextMid,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }
        }
    }
}

/** Swatches use the figure's own highlight colours (primary = AccentFill, secondary = the blended tone). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MuscleLegend(exercise: ExerciseEntity, hasPrimary: Boolean, hasSecondary: Boolean) {
    if (!hasPrimary && !hasSecondary) return
    val palette = rememberMotionPalette()
    val primaryColor = Color(palette.color(Ink.MUSCLE_PRIMARY))
    val secondaryColor = Color(palette.color(Ink.MUSCLE_SECONDARY))
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val primary = muscleLabel(exercise.primaryMuscle)
        if (hasPrimary && primary.isNotBlank()) {
            LegendItem(color = primaryColor, title = stringResource(R.string.motion_legend_primary), body = primary)
        }
        val secondary = exercise.secondaryMuscles.map(::muscleLabel).filter { it.isNotBlank() }.joinToString(", ")
        if (hasSecondary && secondary.isNotBlank()) {
            LegendItem(color = secondaryColor, title = stringResource(R.string.motion_legend_secondary), body = secondary)
        }
    }
}

/** "Ngực · chính" (custom exercises) → "Ngực": the legend already says which role it is. */
private fun muscleLabel(raw: String): String = raw.substringBefore(" · ").trim()

@Composable
private fun LegendItem(color: Color, title: String, body: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.semantics(mergeDescendants = true) {},
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
                .border(1.dp, HrColors.Border, CircleShape),
        )
        Text(text = title, style = HrType.labelXS, color = HrColors.TextMid, maxLines = 1)
        Text(text = body, style = HrType.bodyXS, color = HrColors.TextLow, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
