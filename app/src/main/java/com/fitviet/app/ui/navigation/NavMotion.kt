package com.fitviet.app.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.navigation.NavBackStackEntry
import com.fitviet.app.ui.recap.HighlightsRoutes
import com.fitviet.app.ui.theme.Motion

/**
 * W2-E — what kind of move a navigation is, so every transition answers "where did I come from,
 * where am I going".
 *
 * - [TabSwitch]: between two bottom-nav (or rail) tabs. Siblings, no spatial relation: fade-through.
 * - [Forward]/[Back]: going deeper / coming back up a hierarchy: a short shared-axis X slide with a
 *   fade. Back is also what the predictive-back gesture scrubs through.
 * - [ModalEnter]/[ModalExit]: full-screen tasks that sit "on top" of the app (the live workout, a
 *   recap story): rise from the bottom, sink back down on exit.
 * - [None]: no animation (the very first destination, or reduced motion).
 */
enum class NavMotionKind { TabSwitch, Forward, Back, ModalEnter, ModalExit, None }

object NavMotion {
    /** Routes that behave as full-screen modal tasks rather than pages in a hierarchy. */
    private val MODAL_PREFIXES = listOf(
        "workout?",
        FitVietDestination.WorkoutEmpty.route,
        FitVietDestination.WorkoutBackdated.route,
        FitVietDestination.DiaryWeeklyRecap.route,
        HighlightsRoutes.RECAP_STORY,
    )

    fun isTab(route: String?): Boolean = route != null && route in BOTTOM_NAV_ROUTES

    fun isModal(route: String?): Boolean =
        route != null && MODAL_PREFIXES.any { prefix -> route == prefix || route.startsWith(prefix) }

    /**
     * The motion for a push (`pop = false`) or a pop (`pop = true`) from [from] to [to] (route
     * patterns, as `NavDestination.route` reports them). Pure, so it is unit-tested.
     */
    fun kindFor(from: String?, to: String?, pop: Boolean, reducedMotion: Boolean = false): NavMotionKind = when {
        reducedMotion || from == null || to == null -> NavMotionKind.None
        isTab(from) && isTab(to) -> NavMotionKind.TabSwitch
        !pop && isModal(to) -> NavMotionKind.ModalEnter
        pop && isModal(from) -> NavMotionKind.ModalExit
        pop -> NavMotionKind.Back
        else -> NavMotionKind.Forward
    }

    /** Shared-axis slide distance as a fraction of the container width (Material uses ~30dp on a
     * phone; a fraction keeps the feel the same on a tablet). */
    const val SLIDE_FRACTION = 0.08f
    const val MODAL_RISE_FRACTION = 0.10f
    const val FADE_THROUGH_SCALE = 0.94f

    fun enter(kind: NavMotionKind): EnterTransition = when (kind) {
        NavMotionKind.None -> EnterTransition.None
        NavMotionKind.TabSwitch ->
            fadeIn(Motion.tweenOrSnap(Motion.Duration.FadeThroughIn, Motion.Easing.EmphasizedDecelerate, Motion.Duration.FadeThroughOut)) +
                scaleIn(
                    Motion.tweenOrSnap(Motion.Duration.FadeThroughIn, Motion.Easing.EmphasizedDecelerate, Motion.Duration.FadeThroughOut),
                    initialScale = FADE_THROUGH_SCALE,
                )
        NavMotionKind.Forward ->
            slideInHorizontally(Motion.offsetSpring(Motion.Springs.SpatialSlow)) { width -> (width * SLIDE_FRACTION).toInt() } +
                fadeIn(Motion.tweenOrSnap(Motion.Duration.Medium1, Motion.Easing.EmphasizedDecelerate, Motion.Duration.Short2 / 2))
        NavMotionKind.Back ->
            slideInHorizontally(Motion.offsetSpring(Motion.Springs.SpatialSlow)) { width -> -(width * SLIDE_FRACTION).toInt() } +
                fadeIn(Motion.tweenOrSnap(Motion.Duration.Medium1, Motion.Easing.EmphasizedDecelerate, Motion.Duration.Short2 / 2))
        NavMotionKind.ModalEnter ->
            slideInVertically(Motion.offsetSpring(Motion.Springs.SpatialSlow)) { height -> (height * MODAL_RISE_FRACTION).toInt() } +
                fadeIn(Motion.tweenOrSnap(Motion.Duration.Medium1, Motion.Easing.EmphasizedDecelerate))
        // The screen under a closing modal simply fades back in place.
        NavMotionKind.ModalExit -> fadeIn(Motion.tweenOrSnap(Motion.Duration.Medium1, Motion.Easing.Standard))
    }

    fun exit(kind: NavMotionKind): ExitTransition = when (kind) {
        NavMotionKind.None -> ExitTransition.None
        NavMotionKind.TabSwitch -> fadeOut(Motion.tweenOrSnap(Motion.Duration.FadeThroughOut, Motion.Easing.EmphasizedAccelerate))
        NavMotionKind.Forward ->
            slideOutHorizontally(Motion.offsetSpring(Motion.Springs.SpatialSlow)) { width -> -(width * SLIDE_FRACTION).toInt() } +
                fadeOut(Motion.tweenOrSnap(Motion.Duration.Short2, Motion.Easing.EmphasizedAccelerate))
        NavMotionKind.Back ->
            slideOutHorizontally(Motion.offsetSpring(Motion.Springs.SpatialSlow)) { width -> (width * SLIDE_FRACTION).toInt() } +
                fadeOut(Motion.tweenOrSnap(Motion.Duration.Short2, Motion.Easing.EmphasizedAccelerate))
        // The page under an opening modal stays put and dims out underneath it.
        NavMotionKind.ModalEnter -> fadeOut(Motion.tweenOrSnap(Motion.Duration.Medium1, Motion.Easing.Standard))
        NavMotionKind.ModalExit ->
            slideOutVertically(Motion.offsetSpring(Motion.Springs.SpatialDefault)) { height -> (height * MODAL_RISE_FRACTION).toInt() } +
                fadeOut(Motion.tweenOrSnap(Motion.Duration.Short4, Motion.Easing.EmphasizedAccelerate))
    }
}

// ---- NavHost adapters --------------------------------------------------------------------------

private val AnimatedContentTransitionScope<NavBackStackEntry>.fromRoute get() = initialState.destination.route
private val AnimatedContentTransitionScope<NavBackStackEntry>.toRoute get() = targetState.destination.route

internal fun AnimatedContentTransitionScope<NavBackStackEntry>.navEnter(reduced: Boolean, pop: Boolean): EnterTransition =
    NavMotion.enter(NavMotion.kindFor(fromRoute, toRoute, pop, reduced))

internal fun AnimatedContentTransitionScope<NavBackStackEntry>.navExit(reduced: Boolean, pop: Boolean): ExitTransition =
    NavMotion.exit(NavMotion.kindFor(fromRoute, toRoute, pop, reduced))
