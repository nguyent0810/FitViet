package com.fitviet.app.ui.common

import androidx.compose.foundation.layout.sizeIn
import androidx.compose.ui.Modifier
import com.fitviet.app.ui.theme.Dimens

/**
 * W1-E — guarantees a tappable element is at least [Dimens.MinTouchTarget] (48dp) wide and tall,
 * the Android/Material accessibility minimum. Put it *before* `clickable`/`selectable` so the whole
 * 48dp box takes the touch, and draw a smaller visual inside it if the design wants one (the
 * small-visual/large-target split [HrBackChip] and [HrSelectableChip] use).
 *
 * Unlike `Modifier.size(48.dp)` it only sets a floor: a longer label or a larger font scale can still
 * grow the element.
 */
fun Modifier.hrMinTouchTarget(): Modifier =
    this.sizeIn(minWidth = Dimens.MinTouchTarget, minHeight = Dimens.MinTouchTarget)
