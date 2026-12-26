package com.fitviet.app.ui.navigation

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Material 3 window width classes (breakpoints 600 dp and 840 dp). */
enum class WidthClass { Compact, Medium, Expanded }

/** Where the main navigation sits. */
enum class NavStyle { BottomBar, Rail }

/**
 * W3-I — the layout decisions for the current window, computed once at the top
 * ([com.fitviet.app.MainActivity]) and read through [LocalWindowLayout].
 *
 * - [navStyle]: a bottom bar on phones in portrait; a side rail from 600 dp wide (tablets, foldables
 *   open, phones in landscape — where a bottom bar would eat scarce height).
 * - [contentMaxWidth]: single-column screens stop growing at 600 dp and sit centred, so text lines,
 *   cards and buttons never stretch edge to edge on a tablet. [Dp.Unspecified] = no cap.
 * - [listDetail]: from 840 dp wide (and 480 dp tall), list/detail screens (the exercise library) show both panes.
 */
@Immutable
data class WindowLayout(
    val widthClass: WidthClass,
    val navStyle: NavStyle,
    val contentMaxWidth: Dp,
    val listDetail: Boolean,
) {
    companion object {
        const val MEDIUM_MIN_WIDTH_DP = 600
        const val EXPANDED_MIN_WIDTH_DP = 840
        const val LIST_DETAIL_MIN_HEIGHT_DP = 480
        val ContentMaxWidth: Dp = 600.dp

        /** Pure, so the decisions are unit-tested for phone, landscape, foldable and tablet sizes. */
        fun from(widthDp: Int, heightDp: Int): WindowLayout {
            val widthClass = when {
                widthDp >= EXPANDED_MIN_WIDTH_DP -> WidthClass.Expanded
                widthDp >= MEDIUM_MIN_WIDTH_DP -> WidthClass.Medium
                else -> WidthClass.Compact
            }
            val rail = widthClass != WidthClass.Compact
            return WindowLayout(
                widthClass = widthClass,
                navStyle = if (rail) NavStyle.Rail else NavStyle.BottomBar,
                contentMaxWidth = if (widthClass == WidthClass.Compact) Dp.Unspecified else ContentMaxWidth,
                // A landscape phone can be 840+ dp wide but too short for two scrolling panes.
                listDetail = widthClass == WidthClass.Expanded && heightDp >= LIST_DETAIL_MIN_HEIGHT_DP,
            )
        }

        val Phone = from(widthDp = 411, heightDp = 891)
    }
}

/** The current [WindowLayout]; defaults to a phone so previews and tests need no provider. */
val LocalWindowLayout = staticCompositionLocalOf { WindowLayout.Phone }
