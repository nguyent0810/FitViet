package com.fitviet.app.ui.common

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * A single-line title that steps its font size down (2sp at a time, from [maxFontSize] to
 * [minFontSize]) until it fits the width it's given, and only then falls back to an ellipsis.
 *
 * Exists for the big 30sp screen titles that share a row with a fixed-size trailing element (the
 * Home greeting + avatar, the Plan tab title + "Nhập" button): at 360dp, or with a long display
 * name, or at a 1.3× font scale, the full-size title otherwise either collides with that element or
 * gets cut mid-word. Compose 1.7 has no built-in text auto-size, hence this measure-and-retry.
 *
 * Nothing is drawn until the size has settled, so the intermediate too-big passes are never
 * visible (they'd otherwise flash for a frame each).
 *
 * [resizeKey] restarts the sizing from [maxFontSize] when it changes. It defaults to the text; pass
 * something steadier (e.g. the text's length) for a value that changes every frame, such as a
 * count-up, or a too-wide value would restart, and so stay hidden, for the whole animation.
 */
@Composable
fun HrAutoShrinkText(
    text: String,
    maxFontSize: TextUnit,
    minFontSize: TextUnit,
    color: Color,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily? = null,
    fontWeight: FontWeight? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    resizeKey: Any = text,
    /** Optional base style (an [com.fitviet.app.ui.theme.HrType] tier): its line height shrinks with the
     * size, so a display tier keeps its room for Vietnamese stacked marks at every step. */
    style: TextStyle? = null,
) {
    var fontSize by remember(resizeKey, maxFontSize) { mutableStateOf(maxFontSize) }
    var settled by remember(resizeKey, maxFontSize) { mutableStateOf(false) }
    val scaled = style?.let { base ->
        val ratio = fontSize.value / maxFontSize.value
        base.copy(fontSize = fontSize, lineHeight = if (base.lineHeight.isSp) (base.lineHeight.value * ratio).sp else base.lineHeight)
    }
    Text(
        text = text,
        color = color,
        style = scaled ?: LocalTextStyle.current,
        fontSize = fontSize,
        fontFamily = fontFamily,
        fontWeight = fontWeight,
        letterSpacing = letterSpacing,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { result ->
            if (result.hasVisualOverflow && fontSize.value > minFontSize.value) {
                fontSize = (fontSize.value - 2f).coerceAtLeast(minFontSize.value).sp
            } else {
                settled = true
            }
        },
        modifier = modifier.drawWithContent { if (settled) drawContent() },
    )
}
