package com.fitviet.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color

// P1-11: dark (default) and light palettes, see HrPalettes; the active one is chosen by ThemeController.
//
// Phase 8 checkpoint (Gates 8a-8e): every live screen in the app now styles itself explicitly via
// HrColors/HrShapes/HrDisplay/HrBody rather than reading MaterialTheme.colorScheme/.shapes/.typography
// — confirmed by an app-wide sweep (the two dead files that still read them, LockedListItem.kt and
// OnboardingComponents.kt, have since been deleted). Despite
// that, FitVietTheme below is NOT dead code and must not be removed or simplified: it wraps the whole
// app (see MainActivity) in a real MaterialTheme, which every *unstyled* Material3 component — AlertDialog
// and ModalBottomSheet's own default container color, Text's default LocalTextStyle, etc. — still reads
// from ambiently, with no explicit call site to grep for. So the legacy Color.kt/Shape.kt/Type.kt tokens
// this scheme is built from stay defined permanently, not as leftover cleanup debt.
/** Material colour roles derived from the active [HrPalette]. */
internal fun hrColorScheme(p: HrPalette): ColorScheme {
    val base = if (p.isLight) lightColorScheme() else darkColorScheme()
    return base.copy(
        // primary is used by unstyled Material widgets as a *fill* (buttons, switches) and as text
        // (TextButton). The light palette's olive accent works for both; lime would not as text.
        primary = p.accent,
        onPrimary = if (p.isLight) p.surface else p.onAccent,
        primaryContainer = p.surfaceAccent,
        onPrimaryContainer = p.textHi,
        secondary = p.accent,
        onSecondary = if (p.isLight) p.surface else p.onAccent,
        // HrColors.Bg: `background` is what the root Scaffold paints behind the status bar, so it must
        // be the exact colour every Hr-token screen draws itself with.
        background = p.bg,
        onBackground = p.textHi,
        surface = p.surface,
        onSurface = p.textHi,
        surfaceVariant = p.surfaceInput,
        onSurfaceVariant = p.textMid,
        // AlertDialog, ModalBottomSheet, menus and pickers take their container from the
        // surfaceContainer* roles, which the baseline schemes leave at Material's purple-grey.
        surfaceContainerLowest = p.bgDeep,
        surfaceContainerLow = p.surface,
        surfaceContainer = p.surface,
        surfaceContainerHigh = if (p.isLight) p.surface else p.btnCircle,
        surfaceContainerHighest = p.btnCircleHover,
        outline = p.borderAccentDim,
        outlineVariant = p.borderSoft,
        inverseSurface = p.surfaceRaised,
        inverseOnSurface = HrPalettes.Dark.textHi,
        inversePrimary = HrPalettes.Dark.accent,
        error = if (p.isLight) p.danger else Color(0xFFFFB4AB),
        onError = if (p.isLight) p.surface else Color(0xFF690005),
    )
}

@Composable
fun FitVietTheme(content: @Composable () -> Unit) {
    // Reading HrColors.palette (snapshot state) here re-derives the Material scheme on a theme switch.
    val palette = HrColors.palette
    val colorScheme = remember(palette) { hrColorScheme(palette) }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = FitVietTypography,
        shapes = FitVietShapes,
        content = content,
    )
}
