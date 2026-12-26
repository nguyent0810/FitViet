package com.fitviet.app.ui.help

import android.content.Context
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.fitviet.app.R
import com.fitviet.app.ui.common.HrChevron
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The process already checked the gate; Home re-entering composition does not read the asset again. */
private object WhatsNewSession {
    @Volatile var checked = false
}

/**
 * W3-E — placed on Home (one line in the nav host). After an app update it shows the "Có gì mới"
 * sheet once for the newest release in `assets/help/changelog_<lang>.json`; see [WhatsNewPolicy] for
 * who sees it. Home only exists after onboarding, so the sheet can never cover the setup flow.
 */
@Composable
fun WhatsNewHost(navController: NavController) {
    val context = LocalContext.current
    val language = stringResource(R.string.help_content_language)
    // The release being shown survives rotation; the parsed changelog is re-read if needed.
    var showingId by rememberSaveable { mutableStateOf<Int?>(null) }
    var release by remember { mutableStateOf<Release?>(null) }
    val messenger = LocalHrMessenger.current

    LaunchedEffect(language, showingId) {
        val id = showingId
        if (id != null) {
            if (release?.id != id) release = loadChangelog(context, language)?.releases?.firstOrNull { it.id == id }
            return@LaunchedEffect
        }
        if (WhatsNewSession.checked) return@LaunchedEffect
        WhatsNewSession.checked = true
        val changelog = loadChangelog(context, language) ?: return@LaunchedEffect
        val latest = changelog.latest ?: return@LaunchedEffect
        val prefs = HelpPreferences(context)
        val decision = WhatsNewPolicy.decide(prefs.lastSeenRelease, latest.id, isFreshInstall(context))
        if (decision != WhatsNewDecision.NONE) prefs.markSeen(latest.id)
        if (decision == WhatsNewDecision.SHOW) {
            release = latest
            showingId = latest.id
        }
    }

    val current = release
    if (showingId != null && current != null) {
        WhatsNewSheet(
            release = current,
            onDismiss = { showingId = null },
            onSeeAll = {
                showingId = null
                if (!navController.openHelpLink(HelpLink.CHANGELOG)) messenger.showError(R.string.help_link_failed)
            },
            onOpenLink = { link ->
                showingId = null
                if (!navController.openHelpLink(link)) messenger.showError(R.string.help_link_failed)
            },
        )
    }
}

private suspend fun loadChangelog(context: Context, language: String): Changelog? = try {
    withContext(Dispatchers.IO) {
        Changelog.parse(HelpAssetSource.of(context.assets).read(HelpAssetSource.changelogPath(language)))
    }
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Log.e("Help", "Could not read the changelog", e)
    null
}

private fun isFreshInstall(context: Context): Boolean = runCatching {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    WhatsNewPolicy.isFreshInstall(info.firstInstallTime, info.lastUpdateTime)
}.getOrDefault(true)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WhatsNewSheet(
    release: Release,
    onDismiss: () -> Unit,
    onSeeAll: () -> Unit,
    onOpenLink: (HelpLink) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()
    val highlights = release.highlights.take(WhatsNewPolicy.MAX_HIGHLIGHTS)
    // Highlights arrive one after another, unless the user asked for less motion.
    var revealed by remember { mutableIntStateOf(if (reducedMotion) highlights.size else 0) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        delay(180)
        while (revealed < highlights.size) {
            revealed++
            delay(110)
        }
    }
    fun closeThen(action: () -> Unit) {
        scope.launch { sheetState.hide() }.invokeOnCompletion { action() }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = HrColors.Surface) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = Dimens.ScreenPaddingHorizontal)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(imageVector = FitVietIcons.Spark, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(16.dp))
                    Text(text = stringResource(R.string.help_whats_new_eyebrow, release.label), style = HrType.overline, color = HrColors.Accent)
                }
                Text(text = release.title, style = HrType.headlineM, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })
                if (release.summary.isNotBlank()) Text(text = release.summary, style = HrType.bodyM, color = HrColors.TextMid)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                highlights.forEachIndexed { i, highlight ->
                    AnimatedVisibility(
                        visible = i < revealed,
                        enter = fadeIn(tween(220)) + slideInVertically(tween(260)) { it / 3 },
                    ) {
                        HighlightRow(highlight = highlight, onOpenLink = { link -> closeThen { onOpenLink(link) } }, compact = true)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HelpButton(text = stringResource(R.string.help_whats_new_done), onClick = { closeThen(onDismiss) }, modifier = Modifier.fillMaxWidth())
                HelpButton(text = stringResource(R.string.help_whats_new_see_all), onClick = { closeThen(onSeeAll) }, modifier = Modifier.fillMaxWidth(), filled = false)
            }
        }
    }
}

/** Icon, title and body of one highlight; tappable (with "Thử ngay" in the changelog) when it links to a screen. */
@Composable
internal fun HighlightRow(highlight: Highlight, onOpenLink: (HelpLink) -> Unit, compact: Boolean = false) {
    val link = highlight.link
    val linkLabel = link?.let { stringResource(it.labelRes) }
    val openCd = linkLabel?.let { stringResource(R.string.help_whats_new_open_cd, it) }
    val cd = listOfNotNull(stringResource(R.string.help_whats_new_highlight_cd, highlight.title, highlight.body), openCd).joinToString(". ")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .then(
                if (link != null) {
                    Modifier.clickable(role = Role.Button) { onOpenLink(link) }
                } else {
                    Modifier
                },
            )
            .clearAndSetSemantics { contentDescription = cd }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        HelpIconBadge(icon = helpIcon(highlight.icon), filled = compact)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(text = highlight.title, style = HrType.labelL, color = HrColors.TextHi)
            Text(text = highlight.body, style = HrType.bodyS, color = HrColors.TextMid)
            if (link != null && !compact) {
                Row(modifier = Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(text = stringResource(R.string.help_changelog_try), style = HrType.labelS, color = HrColors.Accent)
                    HrChevron(color = HrColors.Accent, size = 14.dp)
                }
            }
        }
        if (link != null && compact) {
            Icon(imageVector = FitVietIcons.ChevronRight, contentDescription = null, tint = HrColors.TextFaint, modifier = Modifier.size(18.dp).align(Alignment.CenterVertically))
        }
    }
}
