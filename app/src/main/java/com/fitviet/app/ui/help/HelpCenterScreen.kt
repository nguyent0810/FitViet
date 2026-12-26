package com.fitviet.app.ui.help

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.ui.common.overlineCase
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.HrErrorState
import com.fitviet.app.ui.common.HrLoading
import com.fitviet.app.ui.common.entranceFade
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType

/**
 * W3-E — the help center: search, topics, frequently asked questions, what's new and feedback.
 * Everything is bundled (assets/help), so it works offline like the rest of the app.
 */
@Composable
fun HelpCenterScreen(
    viewModel: HelpViewModel,
    onBack: () -> Unit,
    onOpenArticle: (String) -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenChangelog: () -> Unit,
) {
    val language = stringResource(R.string.help_content_language)
    LaunchedEffect(language) { viewModel.setLanguage(language) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val feedback = rememberFeedbackLauncher()
    var text by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(Unit) { if (text.isNotEmpty()) viewModel.setQuery(text) }

    HelpScreenFrame {
        item(key = "header") {
            HelpHeader(title = stringResource(R.string.help_title), subtitle = stringResource(R.string.help_subtitle), onBack = onBack)
        }
        item(key = "search") {
            HelpSearchField(text = text, onTextChange = {
                text = it
                viewModel.setQuery(it)
            })
        }
        when (val s = state) {
            HelpUiState.Loading -> item(key = "loading") { HrLoading() }
            HelpUiState.Failed -> item(key = "failed") {
                HrErrorState(
                    onRetry = viewModel::retry,
                    title = stringResource(R.string.help_load_failed_title),
                    body = stringResource(R.string.help_load_failed_body),
                )
            }
            is HelpUiState.Ready -> if (s.query.isBlank()) {
                homeItems(s.library, onOpenArticle, onOpenCategory, onOpenChangelog)
                item(key = "feedback") { FeedbackCard(launcher = feedback, modifier = Modifier.padding(top = 8.dp)) }
                item(key = "footer") { VersionFooter() }
            } else {
                resultItems(s, onOpenArticle, onAsk = { feedback.question(s.query) })
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.homeItems(
    library: HelpLibrary,
    onOpenArticle: (String) -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenChangelog: () -> Unit,
) {
    library.changelog.latest?.let { release ->
        item(key = "whats_new") { WhatsNewCard(release = release, onClick = onOpenChangelog) }
    }
    item(key = "topics_label") { HelpSectionLabel(stringResource(R.string.help_categories)) }
    val content = library.content
    val rows = content.categories.chunked(2)
    items(rows, key = { row -> "cat_" + row.joinToString { it.id } }) { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.ListGapLarge), modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            row.forEach { category ->
                CategoryTile(
                    category = category,
                    count = content.articlesIn(category.id).size,
                    onClick = { onOpenCategory(category.id) },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
            if (row.size == 1) Box(modifier = Modifier.weight(1f))
        }
    }
    if (content.popular.isNotEmpty()) {
        item(key = "popular_label") { HelpSectionLabel(stringResource(R.string.help_popular)) }
        item(key = "popular") {
            HelpRowGroup {
                content.popular.forEachIndexed { i, article ->
                    if (i > 0) HelpDivider()
                    HelpRow(title = article.title, supporting = null, onClick = { onOpenArticle(article.id) })
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.resultItems(
    state: HelpUiState.Ready,
    onOpenArticle: (String) -> Unit,
    onAsk: () -> Unit,
) {
    if (state.hits.isEmpty()) {
        item(key = "no_results") {
            HrEmptyState(
                title = stringResource(R.string.help_no_results_title, state.query.trim()),
                body = stringResource(R.string.help_no_results_body),
                icon = FitVietIcons.Search,
                actionLabel = stringResource(R.string.help_no_results_action),
                onAction = onAsk,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(HrShapes.CardRegular)
                    .background(HrColors.Surface)
                    .border(1.dp, HrColors.Border, HrShapes.CardRegular),
            )
        }
        return
    }
    item(key = "results_count") {
        Text(
            text = pluralStringResource(R.plurals.help_results_count, state.hits.size, state.hits.size).overlineCase(),
            style = HrType.overline,
            color = HrColors.TextLow,
            modifier = Modifier.padding(top = 4.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    items(state.hits, key = { "hit_" + it.article.id }) { hit ->
        val category = state.library.content.category(hit.article.categoryId)
        ResultCard(
            hit = hit,
            categoryTitle = category?.title.orEmpty(),
            icon = helpIcon(category?.icon.orEmpty()),
            onClick = { onOpenArticle(hit.article.id) },
        )
    }
}

@Composable
private fun HelpSearchField(text: String, onTextChange: (String) -> Unit) {
    val focusManager = LocalFocusManager.current
    val searchLabel = stringResource(R.string.help_search_cd)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonSmall)
            .background(HrColors.SurfaceInput)
            .border(1.dp, if (text.isNotEmpty()) HrColors.BorderAccentDim else HrColors.BorderSoft, HrShapes.ButtonSmall)
            .padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = FitVietIcons.Search, contentDescription = null, tint = HrColors.TextLow, modifier = Modifier.size(20.dp))
        Box(modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 14.dp), contentAlignment = Alignment.CenterStart) {
            if (text.isEmpty()) {
                Text(text = stringResource(R.string.help_search_hint), style = HrType.bodyM, color = HrColors.TextFaint, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            BasicTextField(
                value = text,
                onValueChange = { onTextChange(it.replace('\n', ' ')) },
                singleLine = true,
                textStyle = HrType.bodyM.copy(color = HrColors.TextHi),
                cursorBrush = SolidColor(HrColors.Accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = searchLabel },
            )
        }
        if (text.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(Dimens.MinTouchTarget)
                    .clickable(role = Role.Button) { onTextChange("") },
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = FitVietIcons.Close, contentDescription = stringResource(R.string.help_search_clear_cd), tint = HrColors.TextLow, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun WhatsNewCard(release: Release, onClick: () -> Unit) {
    val eyebrow = stringResource(R.string.help_whats_new_card_eyebrow, release.label)
    val action = stringResource(R.string.help_whats_new_card_action)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .entranceFade()
            .clip(HrShapes.CardHero)
            .background(Brush.linearGradient(listOf(HrColors.GradientCardStart, HrColors.GradientCardEnd)))
            .border(1.dp, HrColors.BorderGradient, HrShapes.CardHero)
            .pressScale(enabled = true, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = "$eyebrow. ${release.title}. ${release.summary}. $action" }
            .padding(Dimens.CardPaddingLarge),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(imageVector = FitVietIcons.Spark, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(16.dp))
            Text(text = eyebrow.overlineCase(), style = HrType.overline, color = HrColors.Accent)
        }
        Text(text = release.title, style = HrType.titleL, color = HrColors.TextHi)
        if (release.summary.isNotBlank()) Text(text = release.summary, style = HrType.bodyM, color = HrColors.TextMid)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 2.dp)) {
            Text(text = action, style = HrType.labelM, color = HrColors.Accent)
            Icon(imageVector = FitVietIcons.ChevronRight, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun CategoryTile(category: HelpCategory, count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val countLabel = pluralStringResource(R.plurals.help_category_count, count, count)
    Column(
        modifier = modifier
            .heightIn(min = 112.dp)
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .pressScale(enabled = true, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = "${category.title}, $countLabel. ${category.summary}" }
            .padding(Dimens.CardPaddingSmall),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            HelpIconBadge(icon = helpIcon(category.icon), size = 36)
            Box(modifier = Modifier.weight(1f))
            Text(text = countLabel, style = HrType.caption, color = HrColors.TextLow)
        }
        Text(text = category.title, style = HrType.labelL, color = HrColors.TextHi)
        if (category.summary.isNotBlank()) {
            Text(text = category.summary, style = HrType.bodyXS, color = HrColors.TextMid, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ResultCard(hit: HelpHit, categoryTitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    val cd = stringResource(R.string.help_article_cd, hit.article.title, categoryTitle)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = listOfNotNull(cd, hit.snippet).joinToString(". ") }
            .padding(Dimens.CardPaddingSmall),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HelpIconBadge(icon = icon, size = 34)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = categoryTitle.overlineCase(), style = HrType.overline, color = HrColors.TextLow)
            Text(text = hit.article.title, style = HrType.labelL, color = HrColors.TextHi)
            hit.snippet?.let { Text(text = it, style = HrType.bodyS, color = HrColors.TextMid, maxLines = 3, overflow = TextOverflow.Ellipsis) }
        }
    }
}

@Composable
internal fun VersionFooter() {
    val context = LocalContext.current
    val version = remember(context) { versionName(context) }
    Text(
        text = stringResource(R.string.help_version_footer, version),
        style = HrType.caption,
        color = HrColors.TextFaint,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    )
}

private fun versionName(context: Context): String =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }.getOrDefault("")
