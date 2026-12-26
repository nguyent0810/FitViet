package com.fitviet.app.ui.recap

import android.util.Log
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.domain.recap.Recap
import com.fitviet.app.domain.recap.RecapKind
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.HrErrorState
import com.fitviet.app.ui.common.HrLoading
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.recap.share.HighlightImageSharer
import com.fitviet.app.ui.recap.share.OffscreenShareCard
import com.fitviet.app.ui.recap.share.SHARE_WIDTH_PX
import com.fitviet.app.ui.recap.share.rememberShareCardCapture
import com.fitviet.app.ui.recap.share.rememberShareSheetSharer
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** Story share images are 9:16 (1080 × 1920), the size stories and status updates use. */
private const val STORY_SHARE_HEIGHT_PX = SHARE_WIDTH_PX * 16 / 9

object RecapTestTags {
    const val PAGER = "recap_pager"
    const val NEXT = "recap_next"
    const val PREV = "recap_prev"
    const val SHARE = "recap_share"
    const val CLOSE = "recap_close"
}

@Composable
fun RecapStoryScreen(
    viewModel: RecapStoryViewModel,
    onClose: () -> Unit,
    sharer: HighlightImageSharer = rememberShareSheetSharer(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    when (val s = state) {
        RecapStoryUiState.Loading -> Box(Modifier.fillMaxSize().background(HrColors.Bg)) { HrLoading(Modifier.padding(Dimens.ScreenPaddingHorizontal)) }
        RecapStoryUiState.Failed -> Box(Modifier.fillMaxSize().background(HrColors.Bg)) {
            HrErrorState(onRetry = viewModel::retry, modifier = Modifier.padding(Dimens.ScreenPaddingHorizontal))
        }
        is RecapStoryUiState.Ready -> if (s.recap.isEmpty) {
            Box(Modifier.fillMaxSize().background(HrColors.Bg)) {
                val isWeek = s.recap.period.kind == RecapKind.WEEK
                HrEmptyState(
                    title = stringResource(if (isWeek) R.string.weekly_recap_empty else R.string.w2c_empty_title),
                    body = stringResource(if (isWeek) R.string.weekly_recap_empty_hint else R.string.w2c_empty_no_session),
                    actionLabel = stringResource(R.string.w2b_close),
                    onAction = onClose,
                    modifier = Modifier.padding(Dimens.ScreenPaddingHorizontal),
                )
            }
        } else {
            RecapStory(recap = s.recap, today = LocalDate.now(), onClose = onClose, sharer = sharer)
        }
    }
}

/**
 * The tap-through story: swipe or tap the right side for the next page, the left side for the
 * previous one; explicit ‹ › buttons and TalkBack actions do the same. Each page can be shared as a
 * 1080 × 1920 image rendered off screen.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecapStory(recap: Recap, today: LocalDate, onClose: () -> Unit, sharer: HighlightImageSharer, initialPage: Int = 0) {
    val pages = remember(recap) { recapPages(recap) }
    val pagerState = rememberPagerState(initialPage = initialPage.coerceIn(0, pages.lastIndex)) { pages.size }
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()
    val haptics = LocalHapticFeedback.current
    val messenger = LocalHrMessenger.current
    val capture = rememberShareCardCapture()
    val inProgress = !today.isAfter(recap.period.end)
    val shareTitle = stringResource(R.string.w2c_share_chooser)
    var sharing by remember { mutableStateOf(false) }

    fun goTo(page: Int) {
        val target = page.coerceIn(0, pages.lastIndex)
        if (target == pagerState.currentPage) return
        scope.launch { if (reducedMotion) pagerState.scrollToPage(target) else pagerState.animateScrollToPage(target) }
    }
    val next = { goTo(pagerState.currentPage + 1) }
    val prev = { goTo(pagerState.currentPage - 1) }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.distinctUntilChanged().drop(1).collect {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        }
    }

    val nextLabel = stringResource(R.string.w2c_next_page)
    val prevLabel = stringResource(R.string.w2c_prev_page)
    val pageOf = stringResource(R.string.w2c_page_of, pagerState.currentPage + 1, pages.size)

    Box(modifier = Modifier.fillMaxSize().background(HrColors.BgDeep)) {
        // The current page at share size, recorded off screen so "Chia sẻ" grabs it instantly.
        OffscreenShareCard(capture = capture, heightPx = STORY_SHARE_HEIGHT_PX) {
            RecapPage(kind = pages[pagerState.settledPage], recap = recap, revealProgress = 1f, inProgress = inProgress, forShare = true)
        }

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 0,
            modifier = Modifier
                .fillMaxSize()
                .testTag(RecapTestTags.PAGER)
                .semantics {
                    stateDescription = pageOf
                    customActions = listOf(
                        CustomAccessibilityAction(nextLabel) { next(); true },
                        CustomAccessibilityAction(prevLabel) { prev(); true },
                    )
                },
        ) { index ->
            val active = pagerState.settledPage == index
            val reveal = rememberReveal(active = active, reducedMotion = reducedMotion)
            RecapPage(
                kind = pages[index],
                recap = recap,
                revealProgress = reveal,
                inProgress = inProgress,
                forShare = false,
                modifier = Modifier
                    .pointerInput(pages.size) {
                        detectTapGestures { offset -> if (offset.x < size.width * 0.3f) prev() else next() }
                    }
                    .semantics(mergeDescendants = true) { },
            )
        }

        // Top chrome: progress segments, period, close.
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clearAndSetSemantics { },
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                pages.indices.forEach { i ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(HrShapes.ButtonCta)
                            .background(if (i <= pagerState.currentPage) HrColors.Accent else HrColors.TextFaint.copy(alpha = 0.35f)),
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = periodLabel(recap.period),
                    style = HrType.labelM,
                    color = if (pages[pagerState.currentPage] == RecapPageKind.PERSONA) HrColors.OnAccent else HrColors.TextMid,
                    modifier = Modifier.weight(1f),
                )
                ChromeButton(
                    icon = FitVietIcons.Close,
                    label = stringResource(R.string.w2c_close),
                    onClick = onClose,
                    onFill = pages[pagerState.currentPage] == RecapPageKind.PERSONA,
                    modifier = Modifier.testTag(RecapTestTags.CLOSE),
                )
            }
        }

        // Bottom chrome: previous, share, next.
        val onFill = pages[pagerState.currentPage] == RecapPageKind.PERSONA
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ChromeButton(
                icon = FitVietIcons.ChevronLeft,
                label = prevLabel,
                onClick = prev,
                onFill = onFill,
                enabled = pagerState.currentPage > 0,
                modifier = Modifier.testTag(RecapTestTags.PREV),
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonCta)
                    .background(if (onFill) HrColors.OnAccent else HrColors.AccentFill)
                    .testTag(RecapTestTags.SHARE)
                    .pressScale(enabled = !sharing) {
                        sharing = true
                        scope.launch {
                            try {
                                val page = pages[pagerState.settledPage]
                                sharer.share(capture.capture(), "recap_${recap.period.key}_${page.name.lowercase()}.png", shareTitle)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Log.w("Recap", "Sharing a recap page failed", e)
                                messenger.showError(R.string.w2c_share_failed)
                            } finally {
                                sharing = false
                            }
                        }
                    }
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = FitVietIcons.Link,
                        contentDescription = null,
                        tint = if (onFill) HrColors.AccentFill else HrColors.OnAccent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.w2c_share_page),
                        style = HrType.button,
                        color = if (onFill) HrColors.AccentFill else HrColors.OnAccent,
                    )
                }
            }
            val isLast = pagerState.currentPage == pages.lastIndex
            ChromeButton(
                icon = if (isLast) FitVietIcons.Repeat else FitVietIcons.ChevronRight,
                label = if (isLast) stringResource(R.string.w2c_replay) else nextLabel,
                onClick = { if (isLast) goTo(0) else next() },
                onFill = onFill,
                modifier = Modifier.testTag(RecapTestTags.NEXT),
            )
        }
    }
}

@Composable
private fun ChromeButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    onFill: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val tint = when {
        onFill -> HrColors.OnAccent
        enabled -> HrColors.TextHi
        else -> HrColors.TextFaint
    }
    Box(
        modifier = modifier
            .size(Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonCta)
            .background(if (onFill) HrColors.OnAccent.copy(alpha = 0.08f) else HrColors.Surface.copy(alpha = 0.7f))
            .border(1.dp, if (onFill) HrColors.OnAccent.copy(alpha = 0.25f) else HrColors.Border, HrShapes.ButtonCta)
            .pressScale(enabled = enabled, onClick = onClick)
            .semantics {
                contentDescription = label
                role = Role.Button
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    }
}
