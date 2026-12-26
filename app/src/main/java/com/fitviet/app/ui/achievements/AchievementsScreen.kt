package com.fitviet.app.ui.achievements

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.domain.achievements.AchievementBoard
import com.fitviet.app.domain.achievements.AchievementGroup
import com.fitviet.app.domain.achievements.AchievementItem
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.HrErrorState
import com.fitviet.app.ui.common.HrLoading
import com.fitviet.app.ui.common.entranceFade
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.recap.share.HighlightImageSharer
import com.fitviet.app.ui.recap.share.rememberShareSheetSharer
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.premiumShadow

/**
 * W2-B — the badge screen: a summary card, the badge closest to unlocking, then five shelves of
 * badges. Tapping a badge opens its detail (how to earn it, progress or unlock day, share).
 */
@Composable
fun AchievementsScreen(
    viewModel: AchievementsViewModel,
    onBack: () -> Unit,
    sharer: HighlightImageSharer = rememberShareSheetSharer(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var openId by rememberSaveable { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(HrColors.Bg)) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.ScreenPaddingHorizontal, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HrBackChip(onClick = onBack)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.w2b_title),
                    style = HrType.headlineM,
                    color = HrColors.TextHi,
                    modifier = Modifier.semantics { heading() },
                )
                state.board?.let { board ->
                    Text(
                        text = pluralStringResource(R.plurals.w2b_subtitle, board.total, board.unlockedCount, board.total),
                        style = HrType.bodyXS,
                        color = HrColors.TextLow,
                    )
                }
            }
        }

        val board = state.board
        when {
            !state.isLoaded -> HrLoading(modifier = Modifier.padding(Dimens.ScreenPaddingHorizontal))
            state.loadFailed || board == null -> HrErrorState(onRetry = viewModel::retry, modifier = Modifier.padding(Dimens.ScreenPaddingHorizontal))
            else -> AchievementsGrid(board = board, newOnOpen = state.newOnOpen, onOpen = { openId = it.achievement.id })
        }
    }

    val open = openId?.let { id -> state.board?.items?.firstOrNull { it.achievement.id == id } }
    if (open != null) {
        AchievementDetailSheet(item = open, sharer = sharer, onDismiss = { openId = null })
    }
}

@Composable
internal fun AchievementsGrid(board: AchievementBoard, newOnOpen: Set<String>, onOpen: (AchievementItem) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 96.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Dimens.ScreenPaddingHorizontal, end = Dimens.ScreenPaddingHorizontal, bottom = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        fullWidth("hero") { HeroCard(board = board, onOpen = onOpen) }
        AchievementGroup.entries.forEach { group ->
            val items = board.group(group)
            fullWidth("header_${group.name}") { GroupHeader(group = group, unlocked = items.count { it.isUnlocked }, total = items.size) }
            items(items, key = { it.achievement.id }) { item ->
                BadgeCell(item = item, isNew = item.achievement.id in newOnOpen, onClick = { onOpen(item) })
            }
        }
    }
}

private fun LazyGridScope.fullWidth(key: String, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
}

@Composable
private fun HeroCard(board: AchievementBoard, onOpen: (AchievementItem) -> Unit) {
    val latest = board.items.filter { it.isUnlocked }.maxByOrNull { it.unlockedOn!! }
    val showcase = latest ?: board.items.firstOrNull { it.achievement.id == "sessions_1" } ?: board.items.first()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 10.dp)
            .entranceFade()
            .premiumShadow(radius = 18.dp, accentBloom = latest != null)
            .clip(HrShapes.CardHero)
            .background(Brush.linearGradient(listOf(HrColors.GradientCardStart, HrColors.GradientCardEnd)))
            .border(1.dp, HrColors.BorderGradient, HrShapes.CardHero)
            .padding(Dimens.CardPaddingLarge),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Side by side normally; stacked at large font sizes so the text column keeps a usable width.
        val stacked = LocalDensity.current.fontScale >= 1.5f
        val heroBadge: @Composable () -> Unit = {
            AchievementBadge(
                achievement = showcase.achievement,
                unlocked = latest != null,
                progress = showcase.progress.fraction.toFloat(),
                size = 84.dp,
                showRing = latest == null,
                modifier = Modifier.clearAndSetSemantics { },
            )
        }
        val heroText: @Composable (Modifier) -> Unit = { textModifier ->
            Column(modifier = textModifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (latest != null) {
                        pluralStringResource(R.plurals.w2b_hero_title, board.total, board.unlockedCount, board.total)
                    } else {
                        stringResource(R.string.w2b_hero_empty_title)
                    },
                    style = HrType.titleM,
                    color = HrColors.TextHi,
                )
                Text(
                    text = stringResource(if (latest != null) R.string.w2b_hero_body else R.string.w2b_hero_empty_body),
                    style = HrType.bodyS,
                    color = HrColors.TextMid,
                )
            }
        }
        if (stacked) {
            heroBadge()
            heroText(Modifier.fillMaxWidth())
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                heroBadge()
                heroText(Modifier.weight(1f))
            }
        }
        board.nextUp?.let { next -> NextUpRow(item = next, onClick = { onOpen(next) }) }
    }
}

@Composable
private fun NextUpRow(item: AchievementItem, onClick: () -> Unit) {
    val name = stringResource(item.achievement.nameRes())
    val progress = progressText(item.progress)
    val label = stringResource(R.string.w2b_next_up)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardSmall)
            .background(HrColors.Surface.copy(alpha = 0.7f))
            .pressScale(enabled = true, onClickLabel = stringResource(R.string.w2b_open_detail), onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = "$label: $name, $progress" }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AchievementBadge(
            achievement = item.achievement,
            unlocked = false,
            progress = item.progress.fraction.toFloat(),
            size = 48.dp,
            modifier = Modifier.clearAndSetSemantics { },
        )
        Column(modifier = Modifier.weight(1f).clearAndSetSemantics { }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = label.uppercase(currentLocale()), style = HrType.overline, color = HrColors.Accent)
            Text(text = name, style = HrType.labelL, color = HrColors.TextHi, maxLines = 2, overflow = TextOverflow.Ellipsis)
            ProgressBar(fraction = item.progress.fraction.toFloat())
            Text(text = progress, style = HrType.caption, color = HrColors.TextLow)
        }
    }
}

@Composable
internal fun ProgressBar(fraction: Float, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(HrShapes.ButtonCta)
            .background(HrColors.BarDim),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(6.dp)
                .clip(HrShapes.ButtonCta)
                .background(HrColors.Accent),
        )
    }
}

@Composable
private fun GroupHeader(group: AchievementGroup, unlocked: Int, total: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(group.labelRes()),
            style = HrType.titleS,
            color = HrColors.TextHi,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        Text(text = stringResource(R.string.w2b_group_progress, unlocked, total), style = HrType.labelS, color = HrColors.TextLow)
    }
}

@Composable
private fun BadgeCell(item: AchievementItem, isNew: Boolean, onClick: () -> Unit) {
    val locale = currentLocale()
    val name = stringResource(item.achievement.nameRes())
    val sub = item.unlockedOn?.let { formatBadgeDate(it, locale) } ?: progressText(item.progress)
    val newLabel = stringResource(R.string.w2b_badge_a11y_new)
    val description = if (item.isUnlocked) {
        stringResource(R.string.w2b_badge_a11y_unlocked, name, sub)
    } else {
        stringResource(R.string.w2b_badge_a11y_locked, name, sub)
    } + if (isNew) ", $newLabel" else ""
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.CardSmall)
            .pressScale(enabled = true, onClickLabel = stringResource(R.string.w2b_open_detail), onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                role = Role.Button
            }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            AchievementBadge(
                achievement = item.achievement,
                unlocked = item.isUnlocked,
                progress = item.progress.fraction.toFloat(),
                size = 68.dp,
                modifier = Modifier.clearAndSetSemantics { },
            )
            if (isNew) {
                Text(
                    text = stringResource(R.string.w2b_new),
                    style = HrType.labelXS,
                    color = HrColors.OnAccent,
                    modifier = Modifier
                        .clip(HrShapes.ButtonSmall)
                        .background(HrColors.AccentFill)
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                        .clearAndSetSemantics { },
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = name,
            style = HrType.labelS,
            color = if (item.isUnlocked) HrColors.TextHi else HrColors.TextMid,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clearAndSetSemantics { },
        )
        Text(
            text = sub,
            style = HrType.caption,
            color = HrColors.TextLow,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics { },
        )
    }
}
