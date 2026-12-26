package com.fitviet.app.ui.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fitviet.app.FitVietApp
import com.fitviet.app.R
import com.fitviet.app.ui.achievements.FinishNewBadges
import com.fitviet.app.ui.common.HrAutoShrinkText
import com.fitviet.app.ui.common.prBadgeLabel
import com.fitviet.app.ui.share.ShareCardModel
import com.fitviet.app.ui.share.ShareCardSheet
import com.fitviet.app.ui.share.ShareCardStyle
import com.fitviet.app.ui.share.ShareTemplate
import com.fitviet.app.ui.theme.HrBody
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDisplay
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.workout.finish.FinishDataSource
import com.fitviet.app.ui.workout.finish.FinishExtras
import com.fitviet.app.ui.workout.finish.FinishViewModel
import com.fitviet.app.ui.workout.finish.SessionFeelPreferences
import com.fitviet.app.ui.workout.finish.SessionFinishedScreen
import com.fitviet.app.ui.workout.finish.toFinishSummary
import com.fitviet.app.util.buildSessionShareText
import com.fitviet.app.util.formatMinutesSeconds
import com.fitviet.app.util.formatVi
import com.fitviet.app.util.sessionLabelText
import kotlinx.coroutines.flow.first

/**
 * The finished-session moment (plan W2-D) and its share card (plan W1-A). Same signature as before
 * those items, so [WorkoutScreen] did not change. Everything shown comes from [uiState] (through
 * [toFinishSummary]) plus [FinishViewModel], a small read-only companion for the week ring, the
 * first-session check and the optional note/feel, so [WorkoutViewModel] needed no change.
 */
@Composable
fun SessionFinishedContent(uiState: WorkoutUiState, onBackToHome: () -> Unit, onSaveTemplate: (String) -> Unit = {}) {
    val summary = remember(uiState) { uiState.toFinishSummary() }
    val finishViewModel = rememberFinishViewModel(uiState)
    val extras by finishViewModel?.extras?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(FinishExtras(loaded = true)) }
    var showSaveTemplate by remember { mutableStateOf(false) }
    var showShare by rememberSaveable { mutableStateOf(false) }
    val highlights = (LocalContext.current.applicationContext as? FitVietApp)?.takeIf { it.isDatabaseUsable }?.container?.highlightsRepository

    SessionFinishedScreen(
        summary = summary,
        extras = extras,
        onShare = { showShare = true },
        onSaveTemplate = { showSaveTemplate = true },
        onBackToHome = onBackToHome,
        onFeelChange = { finishViewModel?.setFeel(it) },
        onNotesChange = { finishViewModel?.updateNotes(it) },
        newBadges = { highlights?.let { FinishNewBadges(it) } },
    )

    if (showShare) {
        val title = sessionLabelText(uiState.dayLabel)
        val weekStreak = extras.week?.streakWeeks ?: summary.streakWeeks
        val model = remember(summary, title, weekStreak) { ShareCardModel.from(summary.toShareInput(title, weekStreak)) }
        ShareCardSheet(
            model = model,
            onDismiss = { showShare = false },
            shareText = sessionShareText(uiState),
            initialStyle = ShareCardStyle(template = if (model.hasPr) ShareTemplate.PR else ShareTemplate.SUMMARY),
        )
    }
    if (showSaveTemplate) {
        SaveTemplateDialog(defaultName = uiState.dayLabel, onSave = onSaveTemplate, onDismiss = { showSaveTemplate = false })
    }
}

/** Null only when the app container is missing (a database from a newer version), where the screen
 * falls back to what the session itself knows. */
@Composable
private fun rememberFinishViewModel(uiState: WorkoutUiState): FinishViewModel? {
    val app = LocalContext.current.applicationContext as? FitVietApp ?: return null
    if (!app.isDatabaseUsable) return null
    val container = app.container
    val dao = container.database.workoutSessionDao()
    val source = remember(container) {
        FinishDataSource(
            weekStreak = { today -> container.weekStreakRepository.current(today) },
            completedSessions = { dao.observeCompleted().first() },
            sessionById = { id -> dao.getById(id) },
            updateSession = { session -> dao.update(session) },
            feelStore = SessionFeelPreferences(app),
        )
    }
    return viewModel(
        key = "finish_${uiState.dayLabel}_${uiState.sessionElapsedSeconds}",
        factory = FinishViewModel.Factory(source, uiState.dayLabel, uiState.sessionElapsedSeconds, uiState.backdatedStartMillis),
    )
}

/** The plain-text share, kept as the sheet's secondary option: day label, the headline stats, the
 * PR line when this session set one, and the app sign-off. */
@Composable
private fun sessionShareText(uiState: WorkoutUiState): String {
    val summary = uiState.toFinishSummary()
    return buildSessionShareText(
        headline = stringResource(R.string.workout_share_text_headline, sessionLabelText(uiState.dayLabel)),
        stats = stringResource(
            R.string.workout_share_text_stats,
            uiState.sessionTotalSets,
            formatVi(uiState.sessionTotalVolumeKg),
            formatMinutesSeconds(uiState.sessionElapsedSeconds),
            summary.kcal,
        ),
        prLine = uiState.sessionPrBadgeText?.let { prBadgeLabel(it) },
        footer = stringResource(R.string.workout_share_text_footer),
    )
}

/** Hr-token stat tile, per the mock's own dims (20sp value/11sp label vs. the legacy `SummaryTile`'s
 * former 22sp/12sp). `internal`, not `private` — `SupersetScreens.kt` (Gate 4c) also uses this for
 * its own done-screen stat tiles, same reasoning as [HrPrimaryActionButton]'s own `internal`
 * scoping; `CommunityScreen`'s `WorkoutSharePostCard` (Gate 6a) moved here too once that legacy
 * composable's last remaining consumer was this one, so `SummaryTile` itself is now deleted. `accent` mirrors
 * that legacy composable's own parameter — the mock gives only the "Set" tile the lime value
 * color, matching `SupersetScreens.kt`'s existing `accent = true` on the same stat. */
@Composable
internal fun HrSummaryTile(value: String, label: String, modifier: Modifier = Modifier, accent: Boolean = false) {
    Column(
        modifier = modifier
            .clip(HrShapes.CardSmall)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardSmall)
            .padding(horizontal = 6.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // One line always: a five-digit volume used to break mid-number onto a second line.
        HrAutoShrinkText(
            text = value,
            maxFontSize = 20.sp,
            minFontSize = 12.sp,
            resizeKey = value.length,
            fontFamily = HrDisplay,
            fontWeight = FontWeight.ExtraBold,
            color = if (accent) HrColors.Accent else HrColors.TextHi,
        )
        Text(
            text = label,
            fontFamily = HrBody,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            color = HrColors.TextLow,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}
