package com.fitviet.app.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * P1-11 — the "Hit & Run" type scale. Use `Text(style = HrType.bodyM, color = …)` instead of
 * literal `fontFamily`/`fontSize` pairs. Every size is in `sp`, so it follows the system font-size
 * setting; check new layouts at font scale 1.3.
 *
 * Display, headline and title tiers are Bricolage Grotesque 800 ([HrDisplay]); body, label and caption
 * tiers are Archivo ([HrBody]). A call site may still override `fontWeight` (e.g. a bold body line) —
 * that keeps the size/line-height rhythm while changing emphasis.
 *
 * | Token        | Font             | Size / line (sp) | Use for                                         |
 * |--------------|------------------|------------------|-------------------------------------------------|
 * | displayXL    | Bricolage 800    | 56 / 73          | Biggest display words (use numericXL for digits) |
 * | displayL     | Bricolage 800    | 48 / 62          | Celebration headlines (streak milestone)         |
 * | displayM     | Bricolage 800    | 36 / 47          | Hero titles (Today card, recap persona)          |
 * | displayS     | Bricolage 800    | 30 / 39          | Secondary hero titles                            |
 * | headlineL    | Bricolage 800    | 26 / 32          | Screen titles on top-level tabs                  |
 * | headlineM    | Bricolage 800    | 22 / 28          | Screen titles on drill-in screens, profile name  |
 * | titleL       | Bricolage 800    | 20 / 26          | Card titles                                      |
 * | titleM       | Bricolage 800    | 18 / 24          | Section / sheet titles, CTA labels               |
 * | titleS       | Bricolage 800    | 16 / 22          | Small display labels, stat values in rows        |
 * | button       | Archivo 700      | 16 / 22          | Primary button text                              |
 * | labelL       | Archivo 600      | 15 / 20          | List-row labels                                  |
 * | labelM       | Archivo 600      | 14 / 18          | Secondary buttons, emphasised short text         |
 * | labelS       | Archivo 600      | 13 / 18          | Chips, pills                                     |
 * | labelXS      | Archivo 600      | 12 / 16          | Small chips, tags                                |
 * | bodyL        | Archivo 400      | 16 / 24          | Main reading text                                |
 * | bodyM        | Archivo 400      | 14 / 20          | Secondary text, row values                       |
 * | bodyS        | Archivo 400      | 13 / 18          | Supporting text under titles                     |
 * | bodyXS       | Archivo 400      | 12 / 17          | Hints, footnotes                                 |
 * | caption      | Archivo 400      | 12 / 16          | Captions — the smallest size allowed             |
 * | overline     | Archivo 700      | 12 / 16, +1sp    | Upper-case section labels                        |
 *
 * Numeric variants ([numericXL] … [numericS]) are the display tiers with tabular figures, so digits do
 * not jitter while a timer or counter changes. They keep the tight display line box (56/60, 36/40):
 * digits never carry diacritics, so big numbers stay compact.
 *
 * **Vietnamese in display tiers (r2-craft-rest).** Bricolage's capitals with stacked marks reach 1.054 em
 * above the baseline ("Ẩ"), while its ascent is 0.93 em. The old 1.07× display line boxes let "Ễ", "Ẩ",
 * "Ỗ" poke ~10sp above the box at 56sp and collide with the overline above. Display text tiers now use a
 * 1.3× line height with [LineHeightStyle.Alignment.Bottom], so all of the extra room sits above the
 * baseline (ascent + 0.37 em ≈ 1.03 em; the tallest mark overhangs by < 0.03 em), the descent is
 * unchanged, and the space between a title and the text below it does not grow.
 *
 * Nothing goes below 12sp ([MinTextSize], raised from 11sp in W1-E so captions stay legible outdoors).
 * `FontSizeDebtTest` fails the build on a new literal `fontSize` under 12sp outside `ui/theme`. Line heights are generous enough for stacked Vietnamese diacritics
 * ("Ễ", "Ẩ"), and [LineHeightStyle.Trim.None] keeps the extra room above the first line so marks are
 * never clipped.
 */
object HrType {
    private val NoTrim = LineHeightStyle(alignment = LineHeightStyle.Alignment.Center, trim = LineHeightStyle.Trim.None)

    /** Extra room goes above the baseline: that is where Vietnamese stacked marks live. */
    private val RoomAbove = LineHeightStyle(alignment = LineHeightStyle.Alignment.Bottom, trim = LineHeightStyle.Trim.None)

    private fun display(size: TextUnit, line: TextUnit, style: LineHeightStyle = NoTrim) = TextStyle(
        fontFamily = HrDisplay,
        fontWeight = FontWeight.ExtraBold,
        fontSize = size,
        lineHeight = line,
        lineHeightStyle = style,
    )

    private fun body(size: TextUnit, line: TextUnit, weight: FontWeight = FontWeight.Normal) = TextStyle(
        fontFamily = HrBody,
        fontWeight = weight,
        fontSize = size,
        lineHeight = line,
        lineHeightStyle = NoTrim,
    )

    val displayXL = display(56.sp, 73.sp, RoomAbove)
    val displayL = display(48.sp, 62.sp, RoomAbove)
    val displayM = display(36.sp, 47.sp, RoomAbove)
    val displayS = display(30.sp, 39.sp, RoomAbove)

    // Digits only: the original tight boxes (no marks to make room for).
    private val numberXL = display(56.sp, 60.sp)
    private val numberM = display(36.sp, 40.sp)

    val headlineL = display(26.sp, 32.sp)
    val headlineM = display(22.sp, 28.sp)

    val titleL = display(20.sp, 26.sp)
    val titleM = display(18.sp, 24.sp)
    val titleS = display(16.sp, 22.sp)

    val button = body(16.sp, 22.sp, FontWeight.Bold)
    val labelL = body(15.sp, 20.sp, FontWeight.SemiBold)
    val labelM = body(14.sp, 18.sp, FontWeight.SemiBold)
    val labelS = body(13.sp, 18.sp, FontWeight.SemiBold)
    val labelXS = body(12.sp, 16.sp, FontWeight.SemiBold)

    val bodyL = body(16.sp, 24.sp)
    val bodyM = body(14.sp, 20.sp)
    val bodyS = body(13.sp, 18.sp)
    val bodyXS = body(12.sp, 17.sp)

    val caption = body(12.sp, 16.sp)
    val overline = body(12.sp, 16.sp, FontWeight.Bold).copy(letterSpacing = 1.sp)

    val numericXL = numberXL.tabular()
    val numericL = numberM.tabular()
    val numericM = headlineL.tabular()
    val numericS = titleS.tabular()

    /** Smallest size any text in the app may use. */
    val MinTextSize = 12.sp
}

/** Tabular (fixed-width) figures, for numbers that change in place. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")
