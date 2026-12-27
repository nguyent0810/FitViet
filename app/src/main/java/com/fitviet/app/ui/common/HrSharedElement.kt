package com.fitviet.app.ui.common

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import com.fitviet.app.ui.theme.Motion

/**
 * W2-E — shared-element transitions with one line per screen.
 *
 * The nav graph provides the [SharedTransitionScope] (once, around the NavHost) and, for each
 * destination that takes part, its [AnimatedVisibilityScope] via [ProvideNavAnimatedScope]. A screen
 * then only adds `Modifier.hrSharedElement(SharedKeys.exerciseMedia(id))` to the element on both
 * ends. With no scope (previews, a two-pane layout, a screen reached some other way) or under
 * reduced motion the modifier does nothing, so it is always safe to add.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalHrSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalHrNavAnimatedScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** Stable keys: both ends of a transition must build the same key. */
object SharedKeys {
    fun exerciseMedia(exerciseId: Long): String = "exercise-media-$exerciseId"
    fun programCard(programId: Long): String = "program-card-$programId"
    fun muscleGroup(code: String): String = "muscle-group-$code"
    fun foodGroup(category: String): String = "food-group-$category"
}

@Composable
fun ProvideNavAnimatedScope(scope: AnimatedVisibilityScope?, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalHrNavAnimatedScope provides scope, content = content)
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.hrSharedElement(key: Any): Modifier {
    val sharedScope = LocalHrSharedTransitionScope.current ?: return this
    val animatedScope = LocalHrNavAnimatedScope.current ?: return this
    if (rememberReducedMotion()) return this
    return with(sharedScope) {
        this@hrSharedElement.sharedElement(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = animatedScope,
            boundsTransform = SharedBoundsTransform,
        )
    }
}

/**
 * Container transform: the element's bounds morph from one end to the other while the two contents
 * cross-fade (the right tool when both ends look different, e.g. a program card growing into the
 * program detail hero). Same no-op rules as [hrSharedElement].
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.hrSharedBounds(key: Any): Modifier {
    val sharedScope = LocalHrSharedTransitionScope.current ?: return this
    val animatedScope = LocalHrNavAnimatedScope.current ?: return this
    if (rememberReducedMotion()) return this
    return with(sharedScope) {
        this@hrSharedBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = animatedScope,
            enter = fadeIn(Motion.Springs.EffectsDefault.spec<Float>()),
            exit = fadeOut(Motion.Springs.EffectsDefault.spec<Float>()),
            boundsTransform = SharedBoundsTransform,
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
private val SharedBoundsTransform = BoundsTransform { _, _ ->
    Motion.Springs.SpatialDefault.spec(Rect.VisibilityThreshold)
}
