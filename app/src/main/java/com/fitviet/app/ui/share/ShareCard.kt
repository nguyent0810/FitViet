package com.fitviet.app.ui.share

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.ConfigurationCompat
import com.fitviet.app.R
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.HrBody
import com.fitviet.app.ui.theme.HrDisplay
import com.fitviet.app.ui.theme.HrPalette
import com.fitviet.app.ui.theme.HrPalettes
import com.fitviet.app.util.formatOneDecimal
import com.fitviet.app.util.formatVi
import com.fitviet.app.util.labelRes
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Print type scale of the share card. The card is laid out in image pixels ([ShareCardFrame] sets a
 * density of 1, so 1.dp = 1.sp = 1 px of the exported 1080-px-wide PNG) and ignores the system font
 * size, because it is a picture, not UI. That is why it has its own scale instead of [com.fitviet.app
 * .ui.theme.HrType]. Plan W1-A: nothing on the card is smaller than 28 px ([MIN_PX]).
 *
 * Line heights stay at about 1.2× the size or more on lines that can carry Vietnamese capitals with
 * stacked marks ("Ễ", "Ẩ"), and [NoTrim] keeps the room above the first line, so marks are never cut.
 * Lines that only ever hold digits use a tighter line height.
 */
internal object ShareCardType {
    const val MIN_PX = 28

    private val NoTrim = LineHeightStyle(alignment = LineHeightStyle.Alignment.Center, trim = LineHeightStyle.Trim.None)

    private fun display(size: TextUnit, line: TextUnit) =
        TextStyle(fontFamily = HrDisplay, fontWeight = FontWeight.ExtraBold, fontSize = size, lineHeight = line, lineHeightStyle = NoTrim)

    /** Digits only (no diacritics): tight line, trimmed, so the label sits right under the number. */
    private fun digits(size: TextUnit) = TextStyle(
        fontFamily = HrDisplay,
        fontWeight = FontWeight.ExtraBold,
        fontSize = size,
        lineHeight = size,
        lineHeightStyle = LineHeightStyle(alignment = LineHeightStyle.Alignment.Center, trim = LineHeightStyle.Trim.Both),
    )

    private fun body(size: TextUnit, line: TextUnit, weight: FontWeight) =
        TextStyle(fontFamily = HrBody, fontWeight = weight, fontSize = size, lineHeight = line, lineHeightStyle = NoTrim)

    val giant = digits(300.sp)
    val hero = digits(230.sp)
    val heroCompact = digits(176.sp)
    val title = display(92.sp, 116.sp)
    val titleCompact = display(76.sp, 96.sp)
    val unit = display(72.sp, 90.sp)
    val statValue = display(76.sp, 92.sp)
    val prWeight = display(46.sp, 58.sp)
    val brand = display(44.sp, 56.sp)
    val prName = body(40.sp, 52.sp, FontWeight.SemiBold)
    val label = body(34.sp, 44.sp, FontWeight.SemiBold)
    val statLabel = body(30.sp, 40.sp, FontWeight.SemiBold)
    val overline = body(30.sp, 40.sp, FontWeight.Bold).copy(letterSpacing = 3.sp)
    val chip = body(30.sp, 40.sp, FontWeight.SemiBold)
    val pill = body(MIN_PX.sp, 38.sp, FontWeight.Bold).copy(letterSpacing = 2.sp)
}

/** Card colours. Dark and light reuse the app's two palettes; the minimal light card is brand lime. */
@Immutable
internal data class ShareCardColors(
    val bg: Color,
    val glow: Color,
    val surface: Color,
    val border: Color,
    val text: Color,
    val textMid: Color,
    val textLow: Color,
    val accent: Color,
    val accentFill: Color,
    val onAccent: Color,
) {
    companion object {
        private fun of(p: HrPalette, glowAlpha: Float) = ShareCardColors(
            bg = p.bg,
            glow = p.accentFill.copy(alpha = glowAlpha),
            surface = p.surface,
            border = p.border,
            text = p.textHi,
            textMid = p.textMid,
            textLow = p.textLow,
            accent = p.accent,
            accentFill = p.accentFill,
            onAccent = p.onAccent,
        )

        fun forStyle(style: ShareCardStyle): ShareCardColors = when {
            style.theme == ShareTheme.DARK -> of(HrPalettes.Dark, glowAlpha = 0.20f)
            style.template == ShareTemplate.MINIMAL -> {
                val lime = HrPalettes.Light.accentFill
                val ink = HrPalettes.Light.onAccent
                ShareCardColors(
                    bg = lime,
                    glow = Color.White.copy(alpha = 0.35f),
                    surface = ink.copy(alpha = 0.08f),
                    border = ink.copy(alpha = 0.18f),
                    text = ink,
                    textMid = ink.copy(alpha = 0.82f),
                    textLow = ink.copy(alpha = 0.72f),
                    accent = ink,
                    accentFill = ink,
                    onAccent = lime,
                )
            }
            else -> of(HrPalettes.Light, glowAlpha = 0.45f)
        }
    }
}

/**
 * Lays a card out at its real pixel size ([ShareRatio.widthPx] × [ShareRatio.heightPx]) whatever the
 * screen density, so the preview and the exported PNG are the same drawing. Place it inside a
 * scaled container for the preview (see [ShareCardPreview]).
 */
@Composable
fun ShareCardFrame(model: ShareCardModel, style: ShareCardStyle, modifier: Modifier = Modifier) {
    CompositionLocalProvider(LocalDensity provides Density(1f, 1f)) {
        // requiredSize first: modifiers passed in (a scale, a capture) see the full card size.
        Box(modifier = Modifier.requiredSize(style.ratio.widthPx.dp, style.ratio.heightPx.dp).then(modifier)) {
            ShareCard(model = model, style = style)
        }
    }
}

@Composable
private fun ShareCard(model: ShareCardModel, style: ShareCardStyle) {
    val colors = ShareCardColors.forStyle(style)
    val compact = style.ratio == ShareRatio.POST
    Box(modifier = Modifier.fillMaxSize().background(colors.bg)) {
        CardBackdrop(style = style, colors = colors)
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 88.dp, vertical = if (compact) 80.dp else 112.dp)) {
            when (style.template) {
                ShareTemplate.SUMMARY -> SummaryCard(model, colors, compact)
                ShareTemplate.PR -> PrCard(model, colors, compact)
                ShareTemplate.MINIMAL -> MinimalCard(model, colors, compact)
            }
            Spacer(Modifier.height(if (compact) 40.dp else 64.dp))
            BrandFooter(colors = colors)
        }
    }
}

@Composable
private fun BoxScope.CardBackdrop(style: ShareCardStyle, colors: ShareCardColors) {
    Canvas(modifier = Modifier.matchParentSize()) {
        when (style.template) {
            ShareTemplate.SUMMARY -> {
                drawCircle(Brush.radialGradient(listOf(colors.glow, Color.Transparent), center = Offset(size.width * 0.95f, size.height * 0.08f), radius = size.width * 0.95f), radius = size.width * 0.95f, center = Offset(size.width * 0.95f, size.height * 0.08f))
                drawCircle(Brush.radialGradient(listOf(colors.glow.copy(alpha = colors.glow.alpha * 0.6f), Color.Transparent), center = Offset(0f, size.height), radius = size.width * 0.8f), radius = size.width * 0.8f, center = Offset(0f, size.height))
            }
            ShareTemplate.PR -> {
                val center = Offset(size.width * 0.86f, size.height * 0.30f)
                drawCircle(Brush.radialGradient(listOf(colors.glow, Color.Transparent), center = center, radius = size.width * 0.8f), radius = size.width * 0.8f, center = center)
                listOf(0.34f, 0.50f, 0.66f).forEachIndexed { i, r ->
                    drawCircle(colors.accent.copy(alpha = 0.16f - i * 0.04f), radius = size.width * r, center = center, style = Stroke(width = 6f))
                }
            }
            ShareTemplate.MINIMAL -> Unit
        }
    }
}

// ------------------------------------------------------------------------------------- templates

@Composable
private fun ColumnScope.SummaryCard(model: ShareCardModel, colors: ShareCardColors, compact: Boolean) {
    Text(cardDate(model).uppercase(cardLocale()), style = ShareCardType.overline, color = colors.textLow, maxLines = 1)
    Spacer(Modifier.height(20.dp))
    Text(
        model.title,
        style = if (compact) ShareCardType.titleCompact else ShareCardType.title,
        color = colors.text,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
    Spacer(Modifier.height(28.dp))
    DonePill(colors = colors)
    Spacer(Modifier.weight(1f))
    HeadlineNumber(model = model, colors = colors, compact = compact)
    Spacer(Modifier.height(if (compact) 36.dp else 56.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp), modifier = Modifier.fillMaxWidth()) {
        StatTile(FitVietIcons.Timer, formatVi(model.durationMinutes.coerceAtLeast(1)), stringResource(R.string.share_card_minutes), colors, Modifier.weight(1f))
        StatTile(FitVietIcons.Barbell, formatVi(model.workingSets), stringResource(R.string.share_card_sets), colors, Modifier.weight(1f))
        val streak = model.weekStreak
        if (streak != null) {
            StatTile(FitVietIcons.Flame, formatVi(streak), stringResource(R.string.share_card_streak_weeks), colors, Modifier.weight(1f))
        } else if (model.headline == HeadlineStat.VOLUME) {
            StatTile(FitVietIcons.Repeat, formatVi(model.totalReps), stringResource(R.string.share_card_reps), colors, Modifier.weight(1f))
        }
    }
    if (model.hasPr) {
        Spacer(Modifier.height(if (compact) 36.dp else 56.dp))
        PrList(model = model, colors = colors, max = if (compact) 2 else ShareCardModel.MAX_PRS)
    }
    if (!compact && model.muscles.isNotEmpty() && model.prs.size < ShareCardModel.MAX_PRS) {
        Spacer(Modifier.height(44.dp))
        MuscleChips(model = model, colors = colors)
    }
    Spacer(Modifier.weight(1f))
}

@Composable
private fun ColumnScope.PrCard(model: ShareCardModel, colors: ShareCardColors, compact: Boolean) {
    val top = model.topPr ?: return SummaryCard(model, colors, compact)
    Row(
        modifier = Modifier.clip(CircleShape).background(colors.accentFill).padding(horizontal = 32.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(FitVietIcons.Trophy, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(40.dp))
        Spacer(Modifier.width(14.dp))
        Text(stringResource(R.string.share_card_pr_heading), style = ShareCardType.pill, color = colors.onAccent)
    }
    Spacer(Modifier.weight(1f))
    Text(top.exerciseName, style = ShareCardType.titleCompact, color = colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
    Spacer(Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.Bottom) {
        val (value, unit) = prValueParts(top)
        FitText(value, style = if (compact) ShareCardType.hero else ShareCardType.giant, color = colors.accent, reserveWidth = 200, modifier = Modifier.alignByBaseline())
        Spacer(Modifier.width(16.dp))
        Text(unit, style = ShareCardType.unit, color = colors.accent, modifier = Modifier.alignByBaseline())
    }
    Spacer(Modifier.height(16.dp))
    val context = if (model.durationMinutes > 0 && model.title != top.exerciseName) "${model.title} · ${cardDate(model)}" else cardDate(model)
    Text(context, style = ShareCardType.label, color = colors.textMid, maxLines = 2, overflow = TextOverflow.Ellipsis)
    val others = model.prs.drop(1)
    if (others.isNotEmpty()) {
        Spacer(Modifier.height(if (compact) 32.dp else 48.dp))
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            others.take(if (compact) 1 else 2).forEach { PrRow(it, colors) }
            val more = model.morePrs + (others.size - if (compact) 1 else 2).coerceAtLeast(0)
            if (more > 0) Text(pluralStringResource(R.plurals.share_card_pr_more, more, more), style = ShareCardType.statLabel, color = colors.textLow)
        }
    }
    Spacer(Modifier.weight(1f))
    if (model.durationMinutes > 0) StatLine(model, colors)
}

@Composable
private fun ColumnScope.MinimalCard(model: ShareCardModel, colors: ShareCardColors, compact: Boolean) {
    Spacer(Modifier.height(if (compact) 24.dp else 48.dp))
    Text(cardDate(model), style = ShareCardType.label, color = colors.textMid, maxLines = 1)
    Spacer(Modifier.weight(1f))
    val (value, unit) = headlineParts(model)
    FitText(value, style = if (compact) ShareCardType.hero else ShareCardType.giant, color = colors.text)
    Spacer(Modifier.height(6.dp))
    Text(unit, style = ShareCardType.label, color = colors.textMid, maxLines = 1)
    Spacer(Modifier.height(if (compact) 40.dp else 64.dp))
    Box(Modifier.width(96.dp).height(10.dp).background(colors.accentFill))
    Spacer(Modifier.height(if (compact) 32.dp else 48.dp))
    Text(model.title, style = ShareCardType.titleCompact, color = colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
    Spacer(Modifier.height(16.dp))
    StatLine(model, colors, includeVolume = false)
    model.topPr?.let { pr ->
        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(FitVietIcons.Trophy, contentDescription = null, tint = colors.accent, modifier = Modifier.size(40.dp))
            Spacer(Modifier.width(14.dp))
            Text(
                stringResource(R.string.share_card_pr_inline, pr.exerciseName, prValueText(pr)),
                style = ShareCardType.label,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    Spacer(Modifier.weight(1f))
}

// ------------------------------------------------------------------------------------- pieces

@Composable
private fun DonePill(colors: ShareCardColors) {
    Row(
        modifier = Modifier.clip(CircleShape).background(colors.accentFill).padding(horizontal = 28.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(FitVietIcons.Check, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(36.dp))
        Spacer(Modifier.width(12.dp))
        Text(stringResource(R.string.share_card_done), style = ShareCardType.pill, color = colors.onAccent)
    }
}

@Composable
private fun HeadlineNumber(model: ShareCardModel, colors: ShareCardColors, compact: Boolean) {
    val (value, unit) = headlineParts(model)
    FitText(value, style = if (compact) ShareCardType.heroCompact else ShareCardType.hero, color = colors.accent)
    Spacer(Modifier.height(6.dp))
    Text(unit, style = ShareCardType.label, color = colors.textMid, maxLines = 1)
}

@Composable
private fun StatTile(icon: ImageVector, value: String, label: String, colors: ShareCardColors, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(36.dp))
            .background(colors.surface)
            .border(3.dp, colors.border, RoundedCornerShape(36.dp))
            .padding(horizontal = 28.dp, vertical = 28.dp),
    ) {
        Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(44.dp))
        Spacer(Modifier.height(12.dp))
        Text(value, style = ShareCardType.statValue, color = colors.text, maxLines = 1)
        Text(label, style = ShareCardType.statLabel, color = colors.textLow, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PrList(model: ShareCardModel, colors: ShareCardColors, max: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text(stringResource(R.string.share_card_pr_heading), style = ShareCardType.overline, color = colors.accent)
        model.prs.take(max).forEach { PrRow(it, colors) }
        val more = model.morePrs + (model.prs.size - max).coerceAtLeast(0)
        if (more > 0) Text(pluralStringResource(R.plurals.share_card_pr_more, more, more), style = ShareCardType.statLabel, color = colors.textLow)
    }
}

@Composable
private fun PrRow(pr: SharePr, colors: ShareCardColors) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier.size(64.dp).clip(CircleShape).background(colors.surface).border(3.dp, colors.border, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(FitVietIcons.Trophy, contentDescription = null, tint = colors.accent, modifier = Modifier.size(36.dp))
        }
        Spacer(Modifier.width(24.dp))
        Text(pr.exerciseName, style = ShareCardType.prName, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(20.dp))
        Text(prValueText(pr), style = ShareCardType.prWeight, color = colors.accent, maxLines = 1)
    }
}

@Composable
private fun MuscleChips(model: ShareCardModel, colors: ShareCardColors) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        model.muscles.forEach { muscle ->
            Text(
                stringResource(muscle.labelRes()),
                style = ShareCardType.chip,
                color = colors.textMid,
                maxLines = 1,
                modifier = Modifier
                    .clip(CircleShape)
                    .border(3.dp, colors.border, CircleShape)
                    .padding(horizontal = 26.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun StatLine(model: ShareCardModel, colors: ShareCardColors, includeVolume: Boolean = true) {
    val parts = buildList {
        add(stringResource(R.string.share_card_minutes_value, model.durationMinutes.coerceAtLeast(1)))
        if (includeVolume && model.headline == HeadlineStat.VOLUME) add(stringResource(R.string.share_card_kg_value, formatVi(model.totalVolumeKg)))
        add(pluralStringResource(R.plurals.share_card_sets_value, model.workingSets, model.workingSets))
        model.weekStreak?.let { add(stringResource(R.string.share_card_streak_value, it)) }
    }
    Text(parts.joinToString(" · "), style = ShareCardType.label, color = colors.textMid, maxLines = 2, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun BrandFooter(colors: ShareCardColors) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(colors.accentFill),
            contentAlignment = Alignment.Center,
        ) {
            Icon(FitVietIcons.Bolt, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(38.dp))
        }
        Spacer(Modifier.width(18.dp))
        Text(stringResource(R.string.share_card_brand), style = ShareCardType.brand, color = colors.text)
        Spacer(Modifier.weight(1f))
        Text(stringResource(R.string.share_card_tagline), style = ShareCardType.statLabel, color = colors.textLow, maxLines = 1)
    }
}

/**
 * One line of [text] at [style]'s size, or smaller if it would not fit the width left after
 * [reserveWidth] px (a big "12.450" or "1.234.567" never gets cut).
 */
@Composable
private fun FitText(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier, reserveWidth: Int = 0) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier = modifier) {
        val available = (constraints.maxWidth - reserveWidth).coerceAtLeast(1)
        val natural = remember(text, style) { measurer.measure(text, style, maxLines = 1, softWrap = false).size.width }
        val fitted = if (natural <= available) style else {
            val size = style.fontSize * (available.toFloat() / natural) * 0.98f
            style.copy(fontSize = size, lineHeight = size)
        }
        Text(text, style = fitted, color = color, maxLines = 1, softWrap = false)
    }
}

// ------------------------------------------------------------------------------------- text

@Composable
private fun headlineParts(model: ShareCardModel): Pair<String, String> = when (model.headline) {
    HeadlineStat.VOLUME -> formatVi(model.totalVolumeKg) to stringResource(R.string.share_card_kg_total)
    HeadlineStat.REPS -> formatVi(model.totalReps) to stringResource(R.string.share_card_reps_total)
}

@Composable
private fun prValueParts(pr: SharePr): Pair<String, String> =
    if (pr.isBodyweight) formatVi(pr.reps ?: 0) to stringResource(R.string.share_card_reps_unit) else formatOneDecimal(pr.weightKg) to stringResource(R.string.share_card_kg_unit)

@Composable
private fun prValueText(pr: SharePr): String =
    if (pr.isBodyweight) pluralStringResource(R.plurals.share_card_reps_value, pr.reps ?: 0, pr.reps ?: 0) else stringResource(R.string.share_card_kg_value, formatOneDecimal(pr.weightKg))

@Composable
private fun cardLocale(): Locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.ROOT

@Composable
private fun cardDate(model: ShareCardModel): String {
    val locale = cardLocale()
    val pattern = stringResource(R.string.share_card_date_pattern)
    return model.date.format(DateTimeFormatter.ofPattern(pattern, locale)).replaceFirstChar { it.titlecase(locale) }
}
