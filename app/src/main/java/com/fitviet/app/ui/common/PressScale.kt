package com.fitviet.app.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import com.fitviet.app.ui.theme.Motion

/**
 * Premium-pass press feedback (Gate A2/D1) — drop-in replacement for a plain
 * `Modifier.clickable(onClick = X)` that adds a 0.97 press-scale with a snappy spring release.
 * Owns the click handling itself (via its own [MutableInteractionSource]) rather than layering a
 * second gesture detector alongside an existing `.clickable`, so it composes safely as a direct
 * swap at any call site.
 *
 * Accessibility: because the click is a real `clickable` (not a raw `pointerInput` gesture), the
 * semantics `onClick` action, keyboard/D-pad activation and TalkBack double-tap all work. [role]
 * defaults to [Role.Button] — every call site is a CTA or a tappable card — so screen readers
 * announce the element as actionable instead of as bare text; pass `null` to opt out.
 * [onClickLabel] optionally names the action ("double-tap to …").
 */
@Composable
fun Modifier.pressScale(onClick: () -> Unit): Modifier = pressScale(enabled = true, onClick = onClick)

/** [pressScale] with explicit control over [enabled] and the announced [role]/[onClickLabel].
 * [enabled] has no default on purpose: it keeps this overload from ever being ambiguous with the
 * one-argument form above, which every pre-existing call site (`pressScale(onClick = …)`) uses. */
@Composable
fun Modifier.pressScale(
    enabled: Boolean,
    role: Role? = Role.Button,
    onClickLabel: String? = null,
    onClick: () -> Unit,
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = Motion.SpringSnappy,
        label = "pressScale",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = role,
            onClick = onClick,
        )
}
