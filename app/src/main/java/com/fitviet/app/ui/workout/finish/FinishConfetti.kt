package com.fitviet.app.ui.workout.finish

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import com.fitviet.app.ui.theme.HrColors
import kotlin.math.sin
import kotlin.random.Random

private const val CONFETTI_PARTICLE_COUNT = 140

// Must cover every particle's worst-case lifetime (max start delay + max fall duration), or slow
// particles freeze mid-fall when the clock loop exits.
private const val CONFETTI_MAX_START_DELAY_MS = 1200f
private const val CONFETTI_MAX_FALL_DURATION_MS = 3800f
private const val CONFETTI_DURATION_MS = CONFETTI_MAX_START_DELAY_MS + CONFETTI_MAX_FALL_DURATION_MS + 100f

private data class ConfettiParticle(
    val startXFraction: Float,
    val fallDurationMs: Float,
    val startDelayMs: Float,
    val driftAmplitudePx: Float,
    val rotationDegreesPerMs: Float,
    val sizePx: Float,
    val colorIndex: Int,
)

/**
 * Falling-rain confetti (Premium Moments 1a), moved here from `SessionFinishedContent` unchanged.
 * Since W2-D it only plays for a record or the week goal. One [withFrameNanos] clock drives every
 * particle; positions are a pure function of elapsed time. Callers skip it under reduced motion.
 */
@Composable
internal fun FinishConfetti(modifier: Modifier = Modifier) {
    // Variety from alpha/lightness of the one accent plus neutral text tokens (single-accent palette).
    // Color.copy(alpha=) replaces alpha, so each colour's base alpha is multiplied in at draw time.
    val colors = listOf(HrColors.Accent, HrColors.AccentHover, HrColors.AccentFill, HrColors.TextHi, HrColors.BorderAccentDim)
    val baseAlphas = listOf(1f, 1f, 0.8f, 1f, 1f)
    val particles = remember {
        val random = Random(seed = 42)
        List(CONFETTI_PARTICLE_COUNT) {
            ConfettiParticle(
                startXFraction = random.nextFloat(),
                fallDurationMs = 2200f + random.nextFloat() * 1600f,
                startDelayMs = random.nextFloat() * CONFETTI_MAX_START_DELAY_MS,
                driftAmplitudePx = 20f + random.nextFloat() * 40f,
                rotationDegreesPerMs = (random.nextFloat() - 0.5f) * 0.6f,
                sizePx = 6f + random.nextFloat() * 6f,
                colorIndex = random.nextInt(colors.size),
            )
        }
    }

    var elapsedMs by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        while (elapsedMs < CONFETTI_DURATION_MS) {
            val now = withFrameNanos { it }
            elapsedMs = (now - startNanos) / 1_000_000f
        }
    }

    Canvas(modifier = modifier) {
        particles.forEach { particle ->
            val localElapsed = elapsedMs - particle.startDelayMs
            if (localElapsed < 0f) return@forEach
            val fallProgress = (localElapsed / particle.fallDurationMs).coerceIn(0f, 1f)
            if (fallProgress >= 1f) return@forEach

            val y = fallProgress * (size.height + particle.sizePx * 2f) - particle.sizePx
            val drift = sin(fallProgress * Math.PI.toFloat() * 2f) * particle.driftAmplitudePx
            val x = particle.startXFraction * size.width + drift
            val alpha = (1f - fallProgress).coerceIn(0f, 1f)

            rotate(degrees = localElapsed * particle.rotationDegreesPerMs, pivot = Offset(x, y)) {
                drawRect(
                    color = colors[particle.colorIndex].copy(alpha = alpha * baseAlphas[particle.colorIndex]),
                    topLeft = Offset(x - particle.sizePx / 2f, y - particle.sizePx / 2f),
                    size = Size(particle.sizePx, particle.sizePx),
                )
            }
        }
    }
}
