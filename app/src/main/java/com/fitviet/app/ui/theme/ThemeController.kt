package com.fitviet.app.ui.theme

import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.graphics.toArgb
import com.fitviet.app.data.preferences.ThemeMode

/**
 * Applies a [ThemeMode] to the running activity: picks the palette behind [HrColors], styles the
 * system bars to match and repaints the window background (what shows before Compose's first frame).
 *
 * Called from the activity, outside composition, so the palette write is an ordinary snapshot write:
 * every composable or draw lambda that read a token recomposes / redraws on the next frame. "System"
 * mode needs no listener: a system dark-mode change recreates the activity (MainActivity does not
 * handle `uiMode` itself), and `onCreate` calls this again.
 */
object ThemeController {
    fun paletteFor(mode: ThemeMode, systemInDarkMode: Boolean): HrPalette =
        if (mode.isLight(systemInDarkMode)) HrPalettes.Light else HrPalettes.Dark

    fun apply(activity: ComponentActivity, mode: ThemeMode) {
        val systemDark = (activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val palette = paletteFor(mode, systemDark)
        Snapshot.withMutableSnapshot { HrColors.palette = palette }

        val transparent = android.graphics.Color.TRANSPARENT
        // The navigation bar takes BottomNavBar's own background so the two read as one surface.
        val navBar = palette.bgDeep.toArgb()
        if (palette.isLight) {
            activity.enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.light(transparent, transparent),
                navigationBarStyle = SystemBarStyle.light(navBar, navBar),
            )
        } else {
            // Explicit dark styles, not SystemBarStyle.auto(): auto() follows the *system* night mode,
            // which would put dark icons over a dark UI when the system is light but the app is dark.
            activity.enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(transparent),
                navigationBarStyle = SystemBarStyle.dark(navBar),
            )
        }
        activity.window.setBackgroundDrawable(ColorDrawable(palette.bg.toArgb()))
    }
}
