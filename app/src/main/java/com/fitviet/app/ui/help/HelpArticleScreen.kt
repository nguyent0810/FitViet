package com.fitviet.app.ui.help

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.HrErrorState
import com.fitviet.app.ui.common.HrLoading
import com.fitviet.app.ui.common.entranceFade
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrType

/** W3-E — one topic: its articles with the first sentence of each. */
@Composable
fun HelpCategoryScreen(
    viewModel: HelpViewModel,
    categoryId: String,
    onBack: () -> Unit,
    onOpenArticle: (String) -> Unit,
) {
    val language = stringResource(R.string.help_content_language)
    LaunchedEffect(language) { viewModel.setLanguage(language) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HelpScreenFrame {
        when (val s = state) {
            HelpUiState.Loading -> {
                item(key = "header") { HelpHeader(title = stringResource(R.string.help_title), subtitle = null, onBack = onBack) }
                item(key = "loading") { HrLoading() }
            }
            HelpUiState.Failed -> {
                item(key = "header") { HelpHeader(title = stringResource(R.string.help_title), subtitle = null, onBack = onBack) }
                item(key = "failed") { HrErrorState(onRetry = viewModel::retry) }
            }
            is HelpUiState.Ready -> {
                val content = s.library.content
                val category = content.category(categoryId)
                item(key = "header") {
                    HelpHeader(title = category?.title ?: stringResource(R.string.help_title), subtitle = category?.summary, onBack = onBack)
                }
                val articles = content.articlesIn(categoryId)
                if (articles.isEmpty()) {
                    item(key = "empty") {
                        HrEmptyState(
                            title = stringResource(R.string.help_article_not_found),
                            actionLabel = stringResource(R.string.help_article_back_to_help),
                            onAction = onBack,
                        )
                    }
                } else {
                    item(key = "list") {
                        HelpRowGroup {
                            articles.forEachIndexed { i, article ->
                                if (i > 0) HelpDivider()
                                HelpRow(
                                    title = article.title,
                                    supporting = firstSentence(article.body),
                                    onClick = { onOpenArticle(article.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * W3-E — one article: title, body, buttons that open the screens it talks about, related articles
 * and the feedback card.
 */
@Composable
fun HelpArticleScreen(
    viewModel: HelpViewModel,
    articleId: String,
    onBack: () -> Unit,
    onOpenArticle: (String) -> Unit,
    onOpenLink: (HelpLink) -> Unit,
) {
    val language = stringResource(R.string.help_content_language)
    LaunchedEffect(language) { viewModel.setLanguage(language) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val feedback = rememberFeedbackLauncher()
    HelpScreenFrame {
        item(key = "header") { HelpHeader(title = stringResource(R.string.help_title), subtitle = null, onBack = onBack) }
        when (val s = state) {
            HelpUiState.Loading -> item(key = "loading") { HrLoading() }
            HelpUiState.Failed -> item(key = "failed") { HrErrorState(onRetry = viewModel::retry) }
            is HelpUiState.Ready -> {
                val content = s.library.content
                val article = content.article(articleId)
                if (article == null) {
                    item(key = "missing") {
                        HrEmptyState(
                            title = stringResource(R.string.help_article_not_found),
                            icon = FitVietIcons.Search,
                            actionLabel = stringResource(R.string.help_article_back_to_help),
                            onAction = onBack,
                        )
                    }
                    return@HelpScreenFrame
                }
                val category = content.category(article.categoryId)
                item(key = "title") {
                    Column(modifier = Modifier.entranceFade(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (category != null) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                HelpIconBadge(icon = helpIcon(category.icon), size = 32)
                                Text(text = category.title.uppercase(), style = HrType.overline, color = HrColors.Accent)
                            }
                        }
                        Text(
                            text = article.title,
                            style = HrType.headlineL,
                            color = HrColors.TextHi,
                            modifier = Modifier.padding(top = 6.dp).semantics { heading() },
                        )
                    }
                }
                item(key = "body") { HelpCard { HelpMarkdownBody(body = article.body) } }
                if (article.links.isNotEmpty()) {
                    item(key = "links") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            article.links.forEachIndexed { i, link ->
                                HelpButton(
                                    text = stringResource(R.string.help_article_open) + ": " + stringResource(link.labelRes),
                                    onClick = { onOpenLink(link) },
                                    filled = i == 0,
                                    icon = FitVietIcons.ChevronRight,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
                val related = content.related(article)
                if (related.isNotEmpty()) {
                    item(key = "related_label") { HelpSectionLabel(stringResource(R.string.help_article_related)) }
                    item(key = "related") {
                        HelpRowGroup {
                            related.forEachIndexed { i, other ->
                                if (i > 0) HelpDivider()
                                HelpRow(title = other.title, supporting = null, onClick = { onOpenArticle(other.id) })
                            }
                        }
                    }
                }
                item(key = "feedback") { FeedbackCard(launcher = feedback, modifier = Modifier.padding(top = 8.dp)) }
            }
        }
    }
}

/** W3-E — every release, newest first: highlights (with a "Thử ngay" link where a screen exists) and
 * the full list of changes. */
@Composable
fun ChangelogScreen(viewModel: HelpViewModel, onBack: () -> Unit, onOpenLink: (HelpLink) -> Unit) {
    val language = stringResource(R.string.help_content_language)
    LaunchedEffect(language) { viewModel.setLanguage(language) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HelpScreenFrame {
        item(key = "header") {
            HelpHeader(title = stringResource(R.string.help_changelog_title), subtitle = stringResource(R.string.help_changelog_subtitle), onBack = onBack)
        }
        when (val s = state) {
            HelpUiState.Loading -> item(key = "loading") { HrLoading() }
            HelpUiState.Failed -> item(key = "failed") { HrErrorState(onRetry = viewModel::retry) }
            is HelpUiState.Ready -> {
                val releases = s.library.changelog.releases
                items(releases, key = { "release_${it.id}" }) { release ->
                    ReleaseCard(release = release, latest = release.id == releases.first().id, onOpenLink = onOpenLink)
                }
            }
        }
    }
}

@Composable
private fun ReleaseCard(release: Release, latest: Boolean, onOpenLink: (HelpLink) -> Unit) {
    HelpCard(accent = latest, modifier = Modifier.entranceFade()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = release.label.uppercase(), style = HrType.overline, color = HrColors.Accent)
            if (latest) Text(text = "· " + stringResource(R.string.help_changelog_latest).uppercase(), style = HrType.overline, color = HrColors.TextLow)
        }
        Text(text = release.title, style = HrType.titleL, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })
        if (release.summary.isNotBlank()) Text(text = release.summary, style = HrType.bodyM, color = HrColors.TextMid)
        if (release.highlights.isNotEmpty()) {
            Text(
                text = stringResource(R.string.help_changelog_highlights),
                style = HrType.labelM,
                color = HrColors.TextHi,
                modifier = Modifier.padding(top = 6.dp).semantics { heading() },
            )
            release.highlights.forEach { highlight -> HighlightRow(highlight = highlight, onOpenLink = onOpenLink) }
        }
        release.groups.forEach { group ->
            Text(
                text = group.title,
                style = HrType.labelM,
                color = HrColors.TextHi,
                modifier = Modifier.padding(top = 8.dp).semantics { heading() },
            )
            HelpMarkdownBody(body = group.items.joinToString("\n") { "- $it" })
        }
    }
}

/** First sentence of an article body, for list rows. */
internal fun firstSentence(body: String): String? {
    val plain = HelpMarkdown.plainText(body).lineSequence().firstOrNull { it.isNotBlank() } ?: return null
    val end = Regex("[.!?](\\s|$)").find(plain)?.range?.first
    val sentence = if (end != null) plain.substring(0, end + 1) else plain
    return if (sentence.length > 120) sentence.take(120).substringBeforeLast(' ') + "…" else sentence
}
