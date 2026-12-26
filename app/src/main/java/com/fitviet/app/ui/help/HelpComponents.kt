package com.fitviet.app.ui.help

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType

/** Glyph for a category or highlight [key] written in the help assets. Unknown keys get a neutral one. */
internal fun helpIcon(key: String): ImageVector = when (key) {
    "play" -> FitVietIcons.Play
    "barbell" -> FitVietIcons.Barbell
    "plan" -> FitVietIcons.Plan
    "muscle" -> FitVietIcons.Muscle
    "nutrition" -> FitVietIcons.Nutrition
    "progress" -> FitVietIcons.Progress
    "flame" -> FitVietIcons.Flame
    "shield" -> FitVietIcons.Shield
    "trophy" -> FitVietIcons.Trophy
    "bell" -> FitVietIcons.Bell
    "timer" -> FitVietIcons.Timer
    "calendar" -> FitVietIcons.Calendar
    "spark" -> FitVietIcons.Spark
    "camera" -> FitVietIcons.Camera
    "heart" -> FitVietIcons.Heart
    "scale" -> FitVietIcons.Scale
    "template" -> FitVietIcons.Template
    "repeat" -> FitVietIcons.Repeat
    "bolt" -> FitVietIcons.Bolt
    "comment" -> FitVietIcons.Comment
    else -> FitVietIcons.Note
}

/** Back chip + title (+ subtitle), as on the other drill-in screens. */
@Composable
internal fun HelpHeader(title: String, subtitle: String?, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HrBackChip(onClick = onBack)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = HrType.headlineM, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })
            if (subtitle != null) Text(text = subtitle, style = HrType.bodyXS, color = HrColors.TextLow)
        }
    }
}

/** Full-screen scrolling frame shared by the help screens. */
@Composable
internal fun HelpScreenFrame(
    state: LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit,
) {
    LazyColumn(
        state = state,
        modifier = Modifier.fillMaxSize().background(HrColors.Bg),
        contentPadding = PaddingValues(start = Dimens.ScreenPaddingHorizontal, end = Dimens.ScreenPaddingHorizontal, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(Dimens.ListGapLarge),
        content = content,
    )
}

@Composable
internal fun HelpCard(
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(if (accent) 1.5.dp else 1.dp, if (accent) HrColors.BorderAccentDim else HrColors.Border, HrShapes.CardRegular)
            .padding(Dimens.CardPaddingLarge),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
internal fun HelpSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = HrType.overline,
        color = HrColors.TextLow,
        modifier = modifier.padding(top = 10.dp).semantics { heading() },
    )
}

/** Round icon badge used by categories and highlights. */
@Composable
internal fun HelpIconBadge(icon: ImageVector, filled: Boolean = false, size: Int = 40) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(HrShapes.ButtonSmall)
            .background(if (filled) HrColors.AccentFill else HrColors.SurfaceAccent),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (filled) HrColors.OnAccent else HrColors.Accent,
            modifier = Modifier.size((size * 0.5f).dp),
        )
    }
}

/** A tappable list row: title, optional supporting line, chevron. Announced as one button. */
@Composable
internal fun HelpRow(
    title: String,
    supporting: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    leading: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .clickable(role = Role.Button, onClick = onClick)
            .then(if (contentDescription != null) Modifier.clearAndSetSemantics { this.contentDescription = contentDescription } else Modifier)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        leading?.invoke(this)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(text = title, style = HrType.labelL, color = HrColors.TextHi)
            if (!supporting.isNullOrBlank()) Text(text = supporting, style = HrType.bodyS, color = HrColors.TextLow, maxLines = 2)
        }
        Icon(imageVector = FitVietIcons.ChevronRight, contentDescription = null, tint = HrColors.TextFaint, modifier = Modifier.size(18.dp))
    }
}

/** Rows inside one bordered card with hairline dividers. */
@Composable
internal fun HelpRowGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular),
        content = content,
    )
}

@Composable
internal fun HelpDivider() {
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(min = 1.dp, max = 1.dp).background(HrColors.Border))
}

/** Renders an article body ([HelpMarkdown]). */
@Composable
internal fun HelpMarkdownBody(body: String, modifier: Modifier = Modifier, compact: Boolean = false) {
    val blocks = remember(body) { HelpMarkdown.blocks(body) }
    val textStyle = if (compact) HrType.bodyM else HrType.bodyL
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)) {
        blocks.forEach { block ->
            when (block) {
                is HelpBlock.Heading -> Text(
                    text = block.text,
                    style = HrType.titleS,
                    color = HrColors.TextHi,
                    modifier = Modifier.padding(top = 6.dp).semantics { heading() },
                )
                is HelpBlock.Paragraph -> Text(text = styled(block.text), style = textStyle, color = HrColors.TextMid)
                is HelpBlock.Bullets -> Column(verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
                    block.items.forEach { item -> ListItemRow(marker = "•", text = item, markerColor = HrColors.Accent, style = textStyle) }
                }
                is HelpBlock.Steps -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    block.items.forEachIndexed { i, item -> StepRow(number = i + 1, text = item, style = textStyle) }
                }
            }
        }
    }
}

@Composable
private fun ListItemRow(marker: String, text: String, markerColor: Color, style: androidx.compose.ui.text.TextStyle) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(text = marker, style = style, color = markerColor, modifier = Modifier.clearAndSetSemantics { })
        Text(text = styled(text), style = style, color = HrColors.TextMid, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun StepRow(number: Int, text: String, style: androidx.compose.ui.text.TextStyle) {
    val plain = remember(text) { text.replace("**", "") }
    val cd = stringResource(R.string.help_step_cd, number, plain)
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.clearAndSetSemantics { contentDescription = cd },
    ) {
        Box(
            modifier = Modifier.size(26.dp).clip(HrShapes.ButtonSmall).background(HrColors.SurfaceAccent),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = number.toString(), style = HrType.labelS, color = HrColors.Accent)
        }
        Text(text = styled(text), style = style, color = HrColors.TextMid, modifier = Modifier.weight(1f).padding(top = 1.dp))
    }
}

/** `**bold**` runs in the high-contrast text colour. */
@Composable
private fun styled(line: String): AnnotatedString {
    val hi = HrColors.TextHi
    return remember(line, hi) {
        buildAnnotatedString {
            HelpMarkdown.spans(line).forEach { span ->
                if (span.bold) withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = hi)) { append(span.text) } else append(span.text)
            }
        }
    }
}

/** Filled or outlined button at least 48dp tall. */
@Composable
internal fun HelpButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    icon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
) {
    Row(
        modifier = modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonCta)
            .background(if (filled) HrColors.AccentFill else Color.Transparent)
            .then(if (filled) Modifier else Modifier.border(1.dp, HrColors.BorderAccentDim, HrShapes.ButtonCta))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(imageVector = icon, contentDescription = null, tint = if (filled) HrColors.OnAccent else HrColors.Accent, modifier = Modifier.size(18.dp))
        Text(text = text, style = HrType.button, color = if (filled) HrColors.OnAccent else HrColors.Accent)
        if (trailingIcon != null) Icon(imageVector = trailingIcon, contentDescription = null, tint = if (filled) HrColors.OnAccent else HrColors.Accent, modifier = Modifier.size(18.dp))
    }
}

/** Builds and opens the prefilled GitHub issue. [question] is the search text for the "no results" case. */
class FeedbackLauncher internal constructor(private val open: (FeedbackKind?, String?) -> Unit) {
    fun bug() = open(FeedbackKind.BUG, null)
    fun idea() = open(FeedbackKind.IDEA, null)
    fun question(query: String) = open(null, query)
}

@Composable
internal fun rememberFeedbackLauncher(): FeedbackLauncher {
    val context = LocalContext.current
    val messenger = LocalHrMessenger.current
    val haptics = LocalHapticFeedback.current
    val language = stringResource(R.string.help_content_language)
    val bugTitle = stringResource(R.string.help_feedback_bug_title)
    val ideaTitle = stringResource(R.string.help_feedback_idea_title)
    val bugBody = stringResource(R.string.help_feedback_bug_body)
    val ideaBody = stringResource(R.string.help_feedback_idea_body)
    val questionTitle = stringResource(R.string.help_feedback_question_title, "%s")
    val questionBody = stringResource(R.string.help_feedback_question_body, "%s")
    val envHeading = stringResource(R.string.help_feedback_env_heading)
    val labels = FeedbackLink.EnvironmentLabels(
        app = stringResource(R.string.help_feedback_env_app),
        android = stringResource(R.string.help_feedback_env_android),
        language = stringResource(R.string.help_feedback_env_language),
    )
    return remember(context, language) {
        FeedbackLauncher { kind, query ->
            haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
            val env = FeedbackLink.environment(context, language)
            val (title, body) = when {
                query != null -> questionTitle.replace("%s", query.trim()) to questionBody.replace("%s", query.trim())
                kind == FeedbackKind.IDEA -> "$ideaTitle " to ideaBody
                else -> "$bugTitle " to bugBody
            }
            val fullBody = body + envHeading + "\n" + FeedbackLink.environmentLines(env, labels)
            if (!FeedbackLink.open(context, FeedbackLink.newIssueUrl(title, fullBody))) {
                messenger.showError(R.string.help_feedback_no_browser)
            }
        }
    }
}

/** "Chưa tìm được câu trả lời?" card with the two GitHub buttons and the privacy note. */
@Composable
internal fun FeedbackCard(launcher: FeedbackLauncher, modifier: Modifier = Modifier) {
    HelpCard(modifier = modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            HelpIconBadge(icon = FitVietIcons.Comment)
            Text(
                text = stringResource(R.string.help_feedback_title),
                style = HrType.titleS,
                color = HrColors.TextHi,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
        }
        Text(text = stringResource(R.string.help_feedback_body), style = HrType.bodyM, color = HrColors.TextMid)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            HelpButton(text = stringResource(R.string.help_feedback_bug), onClick = launcher::bug, modifier = Modifier.fillMaxWidth(), icon = FitVietIcons.Alert)
            HelpButton(text = stringResource(R.string.help_feedback_idea), onClick = launcher::idea, modifier = Modifier.fillMaxWidth(), filled = false, icon = FitVietIcons.Spark)
        }
        Text(text = stringResource(R.string.help_feedback_privacy), style = HrType.caption, color = HrColors.TextLow)
    }
}
