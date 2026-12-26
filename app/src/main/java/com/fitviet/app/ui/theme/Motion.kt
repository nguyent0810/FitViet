package com.fitviet.app.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset

/**
 * The app's motion tokens (W2-E). One place for every duration, easing and spring, so screens tune
 * together instead of hand-picking numbers per call site.
 *
 * Values follow Material 3's motion scheme: the duration scale (short/medium/long), the emphasized
 * and standard easing curves, and the Material 3 Expressive spring scheme (spatial springs, which may
 * overshoot slightly, move things; effects springs, which never overshoot, change colour and alpha).
 * We only borrow the motion, not the components (see the R2 plan, Q11).
 *
 * Reduced motion: when the system animator scale is 0 ("Remove animations"),
 * [com.fitviet.app.ui.common.rememberReducedMotion] is true and callers pass `reduced = true` to the
 * helpers here, which then return [snap] (an instant cut) instead of a timed animation.
 */
object Motion {
    // ---- Durations (ms) — Material 3 duration scale ----------------------------------------------
    object Duration {
        /** Micro feedback: ripples, tiny colour changes. */
        const val Short2 = 100
        /** Small toggles: chip selection, switch thumb. */
        const val Short4 = 200
        /** Default for small/medium component changes (fade-through incoming half). */
        const val Medium1 = 250
        /** Screen-level transitions on phones (shared axis, forward/back). */
        const val Medium2 = 300
        /** Large surfaces entering: sheets, full-screen modal routes. */
        const val Medium4 = 400
        /** Colour washes over larger areas (muscle map fills). */
        const val Long1 = 450
        /** Hero and celebration entrances. */
        const val Long2 = 500
        /** Data drawing in: line reveal. */
        const val ExtraLong1 = 700
        /** Progress rings sweeping to their value. */
        const val ExtraLong2 = 800
        const val ExtraLong3 = 900
        /** One pass of the loading shimmer. */
        const val ShimmerLoop = 1200

        /** Fade-through: the outgoing screen leaves fast, the incoming one waits for it. */
        const val FadeThroughOut = 90
        const val FadeThroughIn = 210
    }

    // ---- Easing — Material 3 easing tokens -------------------------------------------------------
    object Easing {
        /** Standard: begins and ends on screen. */
        val Standard: androidx.compose.animation.core.Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
        val StandardDecelerate: androidx.compose.animation.core.Easing = CubicBezierEasing(0f, 0f, 0f, 1f)
        val StandardAccelerate: androidx.compose.animation.core.Easing = CubicBezierEasing(0.3f, 0f, 1f, 1f)

        /** Emphasized: expressive transitions (navigation, heroes). Decelerate = entering. */
        val Emphasized: androidx.compose.animation.core.Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
        val EmphasizedDecelerate: androidx.compose.animation.core.Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
        val EmphasizedAccelerate: androidx.compose.animation.core.Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
    }

    // ---- Springs — Material 3 Expressive motion scheme (standard flavour) ------------------------
    /** Damping/stiffness pair, kept as plain numbers so tests and non-Float springs can reuse them. */
    data class SpringToken(val dampingRatio: Float, val stiffness: Float) {
        fun <T> spec(visibilityThreshold: T? = null) = spring(dampingRatio, stiffness, visibilityThreshold)
    }

    object Springs {
        /** Small things moving: thumbs, indicators, press release. */
        val SpatialFast = SpringToken(dampingRatio = 0.9f, stiffness = 1400f)
        /** Default for things moving or resizing: cards, shared elements. */
        val SpatialDefault = SpringToken(dampingRatio = 0.9f, stiffness = 700f)
        /** Large things moving: screens, sheets. */
        val SpatialSlow = SpringToken(dampingRatio = 0.9f, stiffness = 300f)

        /** Alpha/colour changes: never overshoot. */
        val EffectsFast = SpringToken(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 3800f)
        val EffectsDefault = SpringToken(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 1600f)
        val EffectsSlow = SpringToken(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 800f)

        /** Expressive flavour: the playful overshoot kept for celebrations only. */
        val ExpressiveFast = SpringToken(dampingRatio = 0.6f, stiffness = 800f)
        val ExpressiveDefault = SpringToken(dampingRatio = 0.8f, stiffness = 380f)
    }

    // ---- Named springs used since the Premium pass (kept: many call sites depend on them) --------
    /** State transitions: selection, button press-scale, set-row change. */
    val SpringSnappy = spring<Float>(dampingRatio = 0.55f, stiffness = 400f)

    /** Card tilt release, ring value updates. */
    val SpringGentle = spring<Float>(dampingRatio = 0.75f, stiffness = 200f)

    /** Celebration overshoot: count-up tiles popping in. */
    val SpringBouncy = spring<Float>(dampingRatio = 0.45f, stiffness = 180f)

    // ---- Helpers -------------------------------------------------------------------------------
    /** A tween on the token scale, or an instant cut under reduced motion. */
    fun <T> tweenOrSnap(
        durationMillis: Int,
        easing: androidx.compose.animation.core.Easing = Easing.Standard,
        delayMillis: Int = 0,
        reduced: Boolean = false,
    ): FiniteAnimationSpec<T> = if (reduced) snap() else tween(durationMillis, delayMillis, easing)

    /** A token spring, or an instant cut under reduced motion. */
    fun <T> springOrSnap(token: SpringToken, reduced: Boolean = false, visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        if (reduced) snap() else token.spec(visibilityThreshold)

    /** Spatial spring for [IntOffset] slides (navigation, sheets). */
    fun offsetSpring(token: SpringToken = Springs.SpatialDefault): FiniteAnimationSpec<IntOffset> =
        token.spec(IntOffset(1, 1))

    /** Total time a [TweenSpec] occupies (delay + duration), for tests and sequencing. */
    fun totalMillis(spec: TweenSpec<*>): Int = spec.delay + spec.durationMillis
}
