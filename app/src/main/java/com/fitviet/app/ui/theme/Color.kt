package com.fitviet.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

// Backgrounds
val BackgroundPage = Color(0xFF0D100E)
val AppCanvas = Color(0xFF0A0C0B)
val SurfaceCard = Color(0xFF151A17)
val CardBorder = Color(0xFF232A25)
val DeepSurface1 = Color(0xFF0F1310)
val DeepSurface2 = Color(0xFF1B211D)

// Accent
val Accent = Color(0xFF52E077)
val OnAccent = Color(0xFF06170B)
val AccentHover = Color(0xFF6BEA8E)
val AccentSurfaceSelected = Color(0xFF132217)
val AccentBorder = Color(0xFF2E5A3C)
val AccentBorderAlt = Color(0xFF234D31)

// Hero gradient
val HeroGradientStart = Color(0xFF14291B)
val HeroGradientEnd = Color(0xFF101B14)

// Text
val TextPrimary = Color(0xFFEDF2EE)
val TextBody = Color(0xFFC4CEC7)
val TextMuted = Color(0xFF93A097)
val TextFaint = Color(0xFF7D8A80)
val TextFaintAlt = Color(0xFF5C685F)

// Charts
val ChartBarIdle = Color(0xFF243B2C)
val MacroBarProtein = Color(0xFF52E077)
val MacroBarCarb = Color(0xFF8FD9A3)
val MacroBarFat = Color(0xFFC9EDD3)

// Selection dot (unselected)
val DotBorderIdle = Color(0xFF3A443C)

// Destructive actions (Gate 37) — a muted red, the one deliberate exception to this app's
// single-accent-green palette: a destructive/danger signal is expected, established Android
// vocabulary (system dialogs, Material guidelines), not a decorative color choice.
// P1-11: these now follow the active palette (a brighter red on dark, a deeper one on light, so
// both pass WCAG AA as text), so they are getters rather than constants.
val Danger: Color get() = HrColors.Danger
val DangerSurfaceSelected: Color get() = HrColors.DangerSurface
val DangerBorder: Color get() = HrColors.DangerBorder

/**
 * One complete set of "Hit & Run" colours. [HrPalettes.Dark] is the original look; [HrPalettes.Light]
 * is the P1-11 light theme. Screens never read a palette directly: they read [HrColors], which
 * forwards to whichever palette is active.
 *
 * Accent roles (important for the light palette):
 *  - [accent] is the accent used as *content*: text, icons, strokes, progress marks. On dark it is the
 *    brand lime; on light it is a deep olive-lime, because lime text on a near-white page is ≈1.2:1.
 *  - [accentFill] is the accent used as a *filled surface* (primary buttons, selected chips), always
 *    paired with [onAccent] content. It is brand lime in both palettes.
 *  - On dark the two are identical, so older code that still fills with [accent] looks the same; on
 *    light such code shows an olive fill, which is why every fill paired with [onAccent] text should use
 *    [accentFill].
 *
 * Contrast of the key pairs is checked by `HrPaletteContrastTest` (WCAG AA: 4.5:1 body text, 3:1
 * large text / non-text marks).
 */
@Immutable
data class HrPalette(
    val isLight: Boolean,
    val bg: Color,
    val bgDeep: Color,
    val surface: Color,
    val surfaceInput: Color,
    val surfaceAccent: Color,
    val gradientCardStart: Color,
    val gradientCardEnd: Color,
    val border: Color,
    val borderSoft: Color,
    val borderAccentDim: Color,
    val borderGradient: Color,
    val accent: Color,
    val accentHover: Color,
    val accentFill: Color,
    val onAccent: Color,
    val btnCircle: Color,
    val btnCircleHover: Color,
    val barDim: Color,
    val textHi: Color,
    val textMid: Color,
    val textLow: Color,
    val textFaint: Color,
    val glyphFaint: Color,
    val macroCarb: Color,
    val macroFat: Color,
    val danger: Color,
    val dangerSurface: Color,
    val dangerBorder: Color,
    /** Exercise line drawings: the colour their black lines become ([illustrationInk]) and the
     * colour their white paper becomes ([illustrationPaper]); see `ExerciseMedia.kt`. */
    val illustrationInk: Color,
    val illustrationPaper: Color,
    /** Snackbar / transient overlay surface — one step above [surface]. */
    val surfaceRaised: Color,
)

object HrPalettes {
    /** The original near-black + lime look. Values are unchanged from the pre-P1-11 `HrColors`. */
    val Dark = HrPalette(
        isLight = false,
        bg = Color(0xFF0C0E08),
        bgDeep = Color(0xFF0A0C06),
        surface = Color(0xFF12150C),
        surfaceInput = Color(0xFF0F120A),
        surfaceAccent = Color(0xFF161B08),
        // Today card / hero card gradient — 150deg linear; the Brush is built at the call site.
        gradientCardStart = Color(0xFF1B2408),
        gradientCardEnd = Color(0xFF10140A),
        border = Color(0xFF202616),
        borderSoft = Color(0xFF2A3020),
        borderAccentDim = Color(0xFF4A5A28),
        borderGradient = Color(0xFF2E3813),
        accent = Color(0xFFB7F542),
        accentHover = Color(0xFFCDFF6B),
        accentFill = Color(0xFFB7F542),
        onAccent = Color(0xFF141A05),
        btnCircle = Color(0xFF1B2110),
        btnCircleHover = Color(0xFF242C14),
        barDim = Color(0xFF242C14),
        textHi = Color(0xFFF1F4E8),
        textMid = Color(0xFFC6CCB8),
        textLow = Color(0xFF8F977F),
        // Raised from the mock's #5F6650 (≈3.2:1 on bg); W1-E raised it again from #7A8268 so it
        // also clears 4.5:1 on the lightest text surface (gradientCardStart, now ≈4.6:1).
        textFaint = Color(0xFF848C72),
        // The pre-contrast-fix textFaint value, for decorative NON-text marks only.
        glyphFaint = Color(0xFF5F6650),
        // Nutrition macro bars: progressively lighter tints of the lime (protein uses accent).
        macroCarb = Color(0xFFD3F58E),
        macroFat = Color(0xFFEDFBCF),
        // W1-E: brightened from #E5484D (4.1:1 on gradientCardStart) to clear 4.5:1 on every surface.
        danger = Color(0xFFEC5A5E),
        // Darkened from the mock's #2A1613, where danger text measured 4.39:1 (below WCAG AA).
        dangerSurface = Color(0xFF221110),
        dangerBorder = Color(0xFF4A2A2C),
        illustrationInk = Color(0xFFE4EAD6),
        illustrationPaper = Color(0xFF161B0E),
        surfaceRaised = Color(0xFF20271A),
    )

    /**
     * Light palette: ivory page, white cards, olive-lime for accent content, brand lime kept for filled
     * surfaces (with dark text on top). Every text token clears 4.5:1 on [HrPalette.bg],
     * [HrPalette.surface] and [HrPalette.surfaceAccent].
     */
    val Light = HrPalette(
        isLight = true,
        bg = Color(0xFFF6F7F0),
        bgDeep = Color(0xFFEDEFE5),
        surface = Color(0xFFFFFFFF),
        surfaceInput = Color(0xFFF0F2E8),
        surfaceAccent = Color(0xFFEEF5D9),
        gradientCardStart = Color(0xFFE3F2BE),
        gradientCardEnd = Color(0xFFF7FAEC),
        border = Color(0xFFE0E4D5),
        borderSoft = Color(0xFFD3D9C4),
        borderAccentDim = Color(0xFFA8BE72),
        borderGradient = Color(0xFFCFE29A),
        accent = Color(0xFF4A6A00),
        accentHover = Color(0xFF3B5500),
        accentFill = Color(0xFFB7F542),
        onAccent = Color(0xFF141A05),
        btnCircle = Color(0xFFEBEEE2),
        btnCircleHover = Color(0xFFE1E6D3),
        barDim = Color(0xFFE1E6D3),
        textHi = Color(0xFF151A0C),
        textMid = Color(0xFF394130),
        textLow = Color(0xFF545C46),
        textFaint = Color(0xFF646C55),
        glyphFaint = Color(0xFFA3AA94),
        // On white the lime tints would vanish. W1-E: the earlier light tints (#7FA82A, #B4CF6A) were
        // 2.2:1 and 1.4:1 against the bar track, so carb is now a mid green and fat a warm olive,
        // both ≥3:1 against the track and the card (WCAG 1.4.11 for meaningful graphics).
        macroCarb = Color(0xFF5F8C10),
        macroFat = Color(0xFF8A7420),
        danger = Color(0xFFC62828),
        dangerSurface = Color(0xFFFDEDEC),
        dangerBorder = Color(0xFFF0B9B7),
        illustrationInk = Color(0xFF1B2110),
        illustrationPaper = Color(0xFFFFFFFF),
        surfaceRaised = Color(0xFF1E2416),
    )
}

/**
 * "Hit & Run" colour tokens, read as `HrColors.X` all over the app.
 *
 * P1-11: this used to be a plain object of constants. It now forwards every token to [palette], which
 * is snapshot state, so switching between [HrPalettes.Dark] and [HrPalettes.Light] recomposes (or
 * redraws) everything that read a token, with no change at the ~950 call sites. Reads inside
 * `drawBehind`/`Canvas` lambdas are tracked too, so they redraw.
 *
 * Only [com.fitviet.app.MainActivity] (via [com.fitviet.app.ui.theme.ThemeController]) should write
 * [palette], and never from inside a composition.
 *
 * Caveat for new code: a token captured into a long-lived value outside composition (a top-level
 * `val`, a `remember {}` without the palette as key) will not follow a theme switch.
 */
object HrColors {
    var palette: HrPalette by mutableStateOf(HrPalettes.Dark)

    val isLight: Boolean get() = palette.isLight

    val Bg: Color get() = palette.bg
    val BgDeep: Color get() = palette.bgDeep
    val Surface: Color get() = palette.surface
    val SurfaceInput: Color get() = palette.surfaceInput
    val SurfaceAccent: Color get() = palette.surfaceAccent
    val SurfaceRaised: Color get() = palette.surfaceRaised

    val GradientCardStart: Color get() = palette.gradientCardStart
    val GradientCardEnd: Color get() = palette.gradientCardEnd

    val Border: Color get() = palette.border
    val BorderSoft: Color get() = palette.borderSoft
    val BorderAccentDim: Color get() = palette.borderAccentDim
    val BorderGradient: Color get() = palette.borderGradient

    /** Accent as content (text, icons, strokes). See [HrPalette] for accent roles. */
    val Accent: Color get() = palette.accent
    val AccentHover: Color get() = palette.accentHover
    /** Accent as a filled surface; put [OnAccent] content on it. */
    val AccentFill: Color get() = palette.accentFill
    val OnAccent: Color get() = palette.onAccent

    val BtnCircle: Color get() = palette.btnCircle
    val BtnCircleHover: Color get() = palette.btnCircleHover
    val BarDim: Color get() = palette.barDim

    val TextHi: Color get() = palette.textHi
    val TextMid: Color get() = palette.textMid
    val TextLow: Color get() = palette.textLow
    val TextFaint: Color get() = palette.textFaint
    /** Decorative non-text marks only (placeholder bars, inert dividers/dots). */
    val GlyphFaint: Color get() = palette.glyphFaint

    val MacroCarb: Color get() = palette.macroCarb
    val MacroFat: Color get() = palette.macroFat

    val Danger: Color get() = palette.danger
    val DangerSurface: Color get() = palette.dangerSurface
    val DangerBorder: Color get() = palette.dangerBorder

    val IllustrationInk: Color get() = palette.illustrationInk
    val IllustrationPaper: Color get() = palette.illustrationPaper
}
