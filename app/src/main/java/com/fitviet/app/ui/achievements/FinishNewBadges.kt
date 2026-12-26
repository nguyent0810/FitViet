package com.fitviet.app.ui.achievements

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fitviet.app.R
import com.fitviet.app.data.highlights.HighlightsRepository
import com.fitviet.app.domain.achievements.AchievementBoard
import com.fitviet.app.domain.achievements.AchievementItem
import com.fitviet.app.ui.common.entranceFade
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.recap.share.rememberShareSheetSharer
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * The badges this screen has revealed: every badge that was new (unlocked, not yet seen) at some point
 * while it was open. They are marked seen as soon as they show, but stay listed here, so a board that
 * catches up a moment after the session was saved still adds its badges instead of losing them.
 */
internal object NewBadgeTracker {
    fun reveal(board: AchievementBoard, alreadyShown: Set<String>): Pair<List<AchievementItem>, Set<String>> {
        val shown = alreadyShown + board.newItems.map { it.achievement.id }
        return board.items.filter { it.achievement.id in shown } to (shown - alreadyShown)
    }
}

class FinishBadgesViewModel(private val repository: HighlightsRepository) : ViewModel() {
    private var shown: Set<String> = emptySet()

    val badges: StateFlow<List<AchievementItem>> = repository.observeBoard()
        .map { board ->
            val (items, fresh) = NewBadgeTracker.reveal(board, shown)
            shown = shown + fresh
            if (fresh.isNotEmpty()) repository.markSeen(fresh)
            items
        }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    class Factory(private val repository: HighlightsRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = FinishBadgesViewModel(repository) as T
    }
}

const val FINISH_BADGES_TAG = "finish_badges"

/**
 * W2-D × W2-B — "Huy hiệu mới" on the finish screen: a compact card with the badges this workout
 * unlocked; tapping one opens its detail sheet (with share). Renders nothing when there are none.
 */
@Composable
fun FinishNewBadges(repository: HighlightsRepository, modifier: Modifier = Modifier) {
    val viewModel: FinishBadgesViewModel = viewModel(factory = FinishBadgesViewModel.Factory(repository))
    val badges by viewModel.badges.collectAsStateWithLifecycle()
    FinishNewBadgesCard(badges = badges, modifier = modifier)
}

@Composable
internal fun FinishNewBadgesCard(badges: List<AchievementItem>, modifier: Modifier = Modifier) {
    if (badges.isEmpty()) return
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .entranceFade()
            .testTag(FINISH_BADGES_TAG)
            .clip(HrShapes.CardRegular)
            .background(HrColors.SurfaceAccent)
            .border(1.dp, HrColors.BorderAccentDim, HrShapes.CardRegular)
            .padding(vertical = 14.dp),
    ) {
        Text(
            text = stringResource(R.string.w2b_home_new_title).uppercase(currentLocale()),
            style = HrType.overline,
            color = HrColors.Accent,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp).semantics { heading() },
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp),
        ) {
            items(badges, key = { it.achievement.id }) { item ->
                val name = stringResource(item.achievement.nameRes())
                Column(
                    modifier = Modifier
                        .width(96.dp)
                        .heightIn(min = 48.dp)
                        .clip(HrShapes.CardSmall)
                        .pressScale(enabled = true, role = Role.Button, onClickLabel = stringResource(R.string.w2b_open_detail)) { openId = item.achievement.id }
                        .semantics(mergeDescendants = true) { contentDescription = name }
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AchievementBadge(
                        achievement = item.achievement,
                        unlocked = true,
                        progress = 1f,
                        size = 60.dp,
                        showRing = false,
                        modifier = Modifier.clearAndSetSemantics { },
                    )
                    Text(
                        text = name,
                        style = HrType.labelS,
                        color = HrColors.TextHi,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clearAndSetSemantics { },
                    )
                }
            }
        }
    }
    val open = openId?.let { id -> badges.firstOrNull { it.achievement.id == id } }
    if (open != null) {
        AchievementDetailSheet(item = open, sharer = rememberShareSheetSharer(), onDismiss = { openId = null })
    }
}
