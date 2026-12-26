package com.fitviet.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitviet.app.R
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrBody
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDisplay
import com.fitviet.app.ui.theme.PillShape
import com.fitviet.app.ui.common.TestTags
import androidx.compose.ui.platform.testTag

// [selectedIcon] is the duotone variant of [icon], shown while the tab is selected.
private data class NavItem(
    val destination: FitVietDestination,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

private val NAV_ITEMS_LEFT = listOf(
    NavItem(FitVietDestination.Home, R.string.nav_home, FitVietIcons.Home, FitVietIcons.HomeSelected),
    NavItem(FitVietDestination.Programs, R.string.nav_programs, FitVietIcons.Plan, FitVietIcons.PlanSelected),
)
// Redesign Phase 3b — Handbook dropped from here (see FitVietDestination.BOTTOM_NAV_ROUTES' own
// doc): reachable via the Kế hoạch tab's "Thư viện bài tập" row instead, per the mock's own "6 mục
// → 4 tab + TẬP" nav consolidation. Back to 2/2 with NAV_ITEMS_LEFT, which incidentally resolves
// the centering compromise the old 2-vs-3 split forced (see the Row below).
private val NAV_ITEMS_RIGHT = listOf(
    NavItem(FitVietDestination.Nutrition, R.string.nav_nutrition, FitVietIcons.Nutrition, FitVietIcons.NutritionSelected),
    // The 4th tab used to be Community, a local-only feed seeded with fake posts. It is hidden
    // until it has a real backend (the screen and its route still exist, unreachable from the UI);
    // the slot now opens the training diary as "Tiến độ" (progress).
    NavItem(FitVietDestination.Diary, R.string.nav_progress, FitVietIcons.Progress, FitVietIcons.ProgressSelected),
)

// The bar's own content height, excluding the system navigation-bar inset below it. A floor, not a
// fixed height: at a large font scale the labels grow and the row grows with them rather than
// clipping.
private val BarContentMinHeight = 58.dp

// How far the centre FAB is lifted out of the row's vertical centre — enough for it to break the
// bar's top edge by a few dp (the mock's "raised" look) without covering much screen content.
private val FabLift = 12.dp

/**
 * The app's persistent bottom bar: 2 tabs · raised "TẬP" FAB · 2 tabs.
 *
 * Window insets — the activity is edge-to-edge (see `MainActivity`), so this bar is laid out
 * *behind* the system navigation bar. The outer column's [HrColors.BgDeep] background therefore
 * runs all the way to the bottom of the screen, while the row of tabs is pushed up by
 * [navigationBarsPadding] — 48dp for a 3-button bar, ~16-24dp for the gesture pill, 0 on devices
 * that report none. (The previous fixed `bottom = 18.dp` ignored the inset entirely, leaving the
 * labels underneath a 3-button bar.) `Scaffold` measures this composable's full height, inset
 * included, and hands it to the screens as their bottom content padding, so no screen needs its
 * own inset handling.
 */
@Composable
fun BottomNavBar(
    currentRoute: String?,
    onNavigate: (FitVietDestination) -> Unit,
    onFabClick: () -> Unit,
) {
    val (onSelectTab, onFab) = rememberNavActions(currentRoute, onNavigate, onFabClick)
    Column(modifier = Modifier.fillMaxWidth().background(HrColors.BgDeep)) {
        // Prototype shows a 1px top divider only, not a full border.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(HrColors.Border),
        )
        // Redesign Phase 3b restored the 2 left / 2 right split (Handbook's removal, see
        // NAV_ITEMS_RIGHT's own doc) that Gate 25's 5th item had broken — weighting each side by
        // its own item count now gives every item an equal share AND puts the FAB at the bar's
        // true mathematical center, with no overlap risk. (Gate 25 through Phase 3a ran with an
        // asymmetric 2 left / 3 right split and an off-center FAB as a deliberate, documented
        // trade-off rather than risk the FAB's hit-test layer stealing taps from a nav item — that
        // trade-off is moot now that the counts match again.)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 4.dp)
                .heightIn(min = BarContentMinHeight)
                // One selectable group across both halves: the four tabs are this node's only
                // selectable semantic children (the FAB is a plain button), so TalkBack reads
                // "tab, 1 of 4".
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(modifier = Modifier.weight(NAV_ITEMS_LEFT.size.toFloat())) {
                NAV_ITEMS_LEFT.forEach { item ->
                    NavItemView(item = item, selected = item.destination.route == currentRoute, onClick = { onSelectTab(item) })
                }
            }
            WorkoutFab(onClick = onFab)
            Row(modifier = Modifier.weight(NAV_ITEMS_RIGHT.size.toFloat())) {
                NAV_ITEMS_RIGHT.forEach { item ->
                    NavItemView(item = item, selected = item.destination.route == currentRoute, onClick = { onSelectTab(item) })
                }
            }
        }
    }
}

@Composable
private fun RowScope.NavItemView(item: NavItem, selected: Boolean, onClick: () -> Unit) {
    val tint = if (selected) HrColors.Accent else HrColors.TextLow
    // P1-11: the five labels share a narrow bar, so above 1.15× system font scale the label stops
    // growing (an icon sits right above it and TalkBack still reads the full text). Without the cap,
    // "Dinh dưỡng" was cut to "Dinh dư…" at 1.3×.
    val fontScale = LocalDensity.current.fontScale
    val labelScale = if (fontScale > NAV_LABEL_MAX_FONT_SCALE) NAV_LABEL_MAX_FONT_SCALE / fontScale else 1f
    Column(
        modifier = Modifier
            // weight(1f) caps each item to an equal share of its side's width so a long
            // Vietnamese label (e.g. "Dinh dưỡng") can't push its neighbors into clipping/overlap
            // on narrow screens; heightIn keeps the whole bar-height strip tappable (well past the
            // 48dp touch-target floor).
            .weight(1f)
            .heightIn(min = BarContentMinHeight)
            // Clip first so the ripple is bounded to a soft rounded rect, not the raw cell.
            .clip(RoundedCornerShape(14.dp))
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .testTag(TestTags.navTab(item.destination.route))
            .padding(horizontal = 2.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // The selected-tab indicator: a short accent bar above the icon (the pre-icon design's
        // 5dp dot, stretched so it still reads next to a 22dp glyph). Always laid out, transparent
        // when idle, so selecting a tab never shifts the icon/label.
        Box(
            modifier = Modifier
                .width(16.dp)
                .height(3.dp)
                .background(color = if (selected) HrColors.Accent else Color.Transparent, shape = PillShape),
        )
        Icon(
            imageVector = if (selected) item.selectedIcon else item.icon,
            // Decorative — the label right below it is this tab's accessible name.
            contentDescription = null,
            tint = tint,
            modifier = Modifier.padding(top = 4.dp).size(22.dp),
        )
        Text(
            text = stringResource(item.labelRes),
            fontFamily = HrBody,
            fontWeight = FontWeight.Bold,
            fontSize = (11f * labelScale).sp,
            lineHeight = (14f * labelScale).sp,
            color = tint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
private fun WorkoutFab(onClick: () -> Unit) {
    val fabDescription = stringResource(R.string.nav_workout_fab_cd)
    Box(
        modifier = Modifier
            .offset(y = -FabLift)
            // A minimum, not a fixed size: "TẬP" fits the 46dp circle, but the English "TRAIN" (or
            // either label at a large font scale) doesn't — CircleShape is a 50% corner radius, so
            // the FAB then widens into a pill instead of clipping its own label.
            .defaultMinSize(minWidth = Dimens.FabSize, minHeight = Dimens.FabSize)
            .clip(CircleShape)
            .background(color = HrColors.AccentFill, shape = CircleShape)
            // "TẬP" alone is a terse visual label; announce the action it performs instead.
            .semantics { contentDescription = fabDescription }
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(TestTags.NAV_FAB)
            .padding(horizontal = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.nav_workout_fab),
            fontFamily = HrDisplay,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.sp,
            color = HrColors.OnAccent,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.clearAndSetSemantics { },
        )
    }
}

private const val NAV_LABEL_MAX_FONT_SCALE = 1.15f

/** W2-F — tab selection ticks once (only when the tab actually changes); starting a workout from
 * the FAB confirms. Shared by the bottom bar and the rail. */
@Composable
private fun rememberNavActions(
    currentRoute: String?,
    onNavigate: (FitVietDestination) -> Unit,
    onFabClick: () -> Unit,
): Pair<(NavItem) -> Unit, () -> Unit> {
    val haptics = rememberHrHaptics()
    val onSelectTab: (NavItem) -> Unit = { item ->
        if (item.destination.route != currentRoute) haptics.perform(HapticEvent.Tick)
        onNavigate(item.destination)
    }
    val onFab: () -> Unit = {
        haptics.perform(HapticEvent.Confirm)
        onFabClick()
    }
    return onSelectTab to onFab
}

private val RailWidth = 88.dp

/**
 * W3-I — the same destinations as [BottomNavBar] as a side rail, for windows 600 dp and wider
 * (tablets, open foldables, phones in landscape). The "TẬP" action leads at the top, the four tabs
 * follow, centred in the remaining height. Same test tags and semantics as the bottom bar, so
 * automation and TalkBack behave the same in both layouts.
 */
@Composable
fun NavRail(
    currentRoute: String?,
    onNavigate: (FitVietDestination) -> Unit,
    onFabClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (onSelectTab, onFab) = rememberNavActions(currentRoute, onNavigate, onFabClick)
    val railDescription = stringResource(R.string.nav_rail_cd)
    Row(modifier = modifier.fillMaxHeight().background(HrColors.BgDeep)) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
                .width(RailWidth)
                .padding(vertical = 16.dp)
                .semantics { contentDescription = railDescription },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(modifier = Modifier.offset(y = FabLift)) { WorkoutFab(onClick = onFab) }
            Spacer(modifier = Modifier.height(32.dp))
            Column(
                modifier = Modifier.weight(1f).selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                (NAV_ITEMS_LEFT + NAV_ITEMS_RIGHT).forEach { item ->
                    Row(modifier = Modifier.width(RailWidth)) {
                        NavItemView(item = item, selected = item.destination.route == currentRoute, onClick = { onSelectTab(item) })
                    }
                }
            }
        }
        // Hairline divider, the rail's equivalent of the bottom bar's top border.
        Box(modifier = Modifier.fillMaxHeight().width(1.dp).background(HrColors.Border))
    }
}
