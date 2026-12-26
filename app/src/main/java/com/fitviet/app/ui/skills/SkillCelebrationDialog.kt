package com.fitviet.app.ui.skills

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.Motion
import com.fitviet.app.ui.theme.premiumShadow
import kotlin.math.cos
import kotlin.math.sin

/**
 * "Mở khoá bậc mới": the newest step mastered since the last visit, its tree's medallion springing
 * in over slowly turning light rays, and the step that just opened. Completing a tree shows the
 * earned badge instead. One confirm haptic; no motion at all under reduced motion.
 */
@Composable
internal fun SkillCelebrationDialog(
    celebration: SkillCelebration,
    exercises: Map<String, ExerciseEntity>,
    onDismiss: () -> Unit,
    onPrimary: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val reducedMotion = rememberReducedMotion()
        val haptics = LocalHapticFeedback.current
        LaunchedEffect(celebration.step.step.id) { haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
        val scale = remember(celebration.step.step.id) { Animatable(if (reducedMotion) 1f else 0.4f) }
        LaunchedEffect(celebration.step.step.id, reducedMotion) {
            if (reducedMotion) scale.snapTo(1f) else scale.animateTo(1f, Motion.SpringBouncy)
        }

        val treeName = stringResource(celebration.treeId.nameRes())
        val stepName = exerciseName(exercises[celebration.step.step.exerciseNameVi], celebration.step.step.exerciseNameVi)
        val title = if (celebration.treeComplete) {
            stringResource(R.string.w3f_celebrate_tree_title, treeName)
        } else {
            stringResource(R.string.w3f_celebrate_title, stepName)
        }
        val body = celebration.next?.let { next ->
            stringResource(
                R.string.w3f_celebrate_body,
                treeName,
                stringResource(R.string.w3f_step_of, celebration.step.index + 1, celebration.treeSize),
                exerciseName(exercises[next.step.exerciseNameVi], next.step.exerciseNameVi),
                goalShort(next.step.goal),
            )
        } ?: stringResource(R.string.w3f_celebrate_tree_body, celebration.treeSize)

        Column(
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .premiumShadow(radius = 24.dp, accentBloom = true)
                .clip(HrShapes.CardHero)
                .background(Brush.linearGradient(listOf(HrColors.GradientCardStart, HrColors.GradientCardEnd)))
                .border(1.dp, HrColors.BorderGradient, HrShapes.CardHero)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(modifier = Modifier.size(168.dp), contentAlignment = Alignment.Center) {
                if (!reducedMotion) Rays(modifier = Modifier.fillMaxSize())
                val badgeLabel = stringResource(R.string.w3f_badge_a11y, treeName)
                if (celebration.treeComplete) {
                    SkillBadge(
                        tree = celebration.treeId,
                        earned = true,
                        size = 112.dp,
                        modifier = Modifier.scale(scale.value).semantics { contentDescription = badgeLabel },
                    )
                } else {
                    // A step: the tree's emblem with the new step lit.
                    Box(modifier = Modifier.scale(scale.value).clearAndSetSemantics { }) {
                        SkillEmblem(
                            tree = celebration.treeId,
                            steps = celebration.treeSize,
                            done = celebration.step.index + 1,
                            currentFraction = 0f,
                            size = 112.dp,
                            complete = true,
                        )
                    }
                }
            }
            Text(
                text = stringResource(R.string.w3f_celebrate_eyebrow),
                style = HrType.overline,
                color = HrColors.Accent,
                modifier = Modifier.clearAndSetSemantics { },
            )
            Column(
                modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(text = title, style = HrType.headlineL, color = HrColors.TextHi, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
                Text(text = body, style = HrType.bodyM, color = HrColors.TextMid, textAlign = TextAlign.Center)
                if (celebration.others > 0) {
                    Text(text = pluralStringResource(R.plurals.w3f_celebrate_more, celebration.others, celebration.others), style = HrType.bodyS, color = HrColors.TextLow, textAlign = TextAlign.Center)
                }
            }
            SkillPrimaryButton(
                text = stringResource(if (celebration.treeComplete) R.string.w3f_celebrate_view_tree else R.string.w3f_celebrate_next),
                onClick = onPrimary,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            )
            SkillSecondaryButton(text = stringResource(R.string.w3f_celebrate_close), onClick = onDismiss, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** Soft lime rays turning slowly behind the medallion. */
@Composable
private fun Rays(modifier: Modifier = Modifier) {
    val color = HrColors.Accent
    val transition = rememberInfiniteTransition(label = "skillRays")
    val angle by transition.animateFloat(0f, 360f, infiniteRepeatable(tween(24_000, easing = LinearEasing), RepeatMode.Restart), label = "skillRaysAngle")
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension / 2f
        rotate(angle, c) {
            for (i in 0 until 16) {
                val a = Math.toRadians(i * 22.5)
                val from = Offset(c.x + cos(a).toFloat() * r * 0.55f, c.y + sin(a).toFloat() * r * 0.55f)
                val to = Offset(c.x + cos(a).toFloat() * r, c.y + sin(a).toFloat() * r)
                drawLine(color.copy(alpha = if (i % 2 == 0) 0.35f else 0.15f), from, to, strokeWidth = r * 0.05f)
            }
        }
    }
}
