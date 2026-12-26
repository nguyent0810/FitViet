package com.fitviet.app

import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.fitviet.app.data.local.DatabaseCompatibility
import com.fitviet.app.data.preferences.ThemeMode
import com.fitviet.app.ui.common.HrFeedbackProvider
import com.fitviet.app.ui.navigation.FitVietNavHost
import com.fitviet.app.ui.navigation.LocalWindowLayout
import com.fitviet.app.ui.navigation.WindowLayout
import com.fitviet.app.ui.startup.DatabaseNewerScreen
import com.fitviet.app.ui.theme.FitVietTheme
import com.fitviet.app.ui.theme.ThemeController
import kotlinx.coroutines.launch

// AppCompatActivity (not plain ComponentActivity) — AppCompatDelegate.setApplicationLocales()
// (see util/LocaleController.kt) only re-applies the chosen locale to a running activity via
// AppCompatActivity's attachBaseContext() override on API 26-32; AppLocalesMetadataHolderService
// alone only handles persisting the choice, not applying it to this activity's resources.
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // P1-13: the splash (Theme.FitViet.Starting.*) must be installed before super.onCreate.
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        val app = application as FitVietApp
        // Hold the splash while the database is getting ready, but never longer than
        // SPLASH_MAX_HOLD_MS: on an already seeded install that is a few ms; a first launch (full
        // seed) moves on to the app's own loading state instead of a long blank splash.
        val splashStart = SystemClock.uptimeMillis()
        val databaseReady = if (app.isDatabaseUsable) app.container.databaseReady else null
        splash.setKeepOnScreenCondition {
            databaseReady != null && !databaseReady.isCompleted &&
                SystemClock.uptimeMillis() - splashStart < SPLASH_MAX_HOLD_MS
        }
        // P1-11: apply the saved theme before the first frame, then follow changes from Settings.
        val themePreferences = app.themePreferences
        ThemeController.apply(this, themePreferences.mode.value)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.CREATED) {
                themePreferences.mode.collect { mode ->
                    ThemeController.apply(this@MainActivity, mode)
                    rememberSplashTheme(mode)
                }
            }
        }
        val compatibility = app.databaseCompatibility
        if (compatibility is DatabaseCompatibility.NewerThanApp) {
            // The database was written by a newer app version: never open (or wipe) it, ask the
            // user to update instead. See FitVietApp.
            setContent { FitVietTheme { HrFeedbackProvider { DatabaseNewerScreen(problem = compatibility) } } }
            return
        }
        val container = app.container
        setContent {
            FitVietTheme {
                HrFeedbackProvider {
                    // W3-I — window size class decisions (bottom bar vs rail, content width, two panes),
                    // recomputed whenever the window is resized, rotated or unfolded.
                    val windowSize = LocalWindowInfo.current.containerSize
                    val density = LocalDensity.current
                    val windowLayout = remember(windowSize, density) {
                        with(density) { WindowLayout.from(windowSize.width.toDp().value.toInt(), windowSize.height.toDp().value.toInt()) }
                    }
                    CompositionLocalProvider(LocalWindowLayout provides windowLayout) {
                        FitVietNavHost(container = container)
                    }
                }
            }
        }
    }

    /** Android 13+ lets the app pick the splash style the system shows on the *next* launch, so the
     * splash matches the theme chosen in Settings instead of always being dark. */
    private fun rememberSplashTheme(mode: ThemeMode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        splashScreen.setSplashScreenTheme(
            when (mode) {
                ThemeMode.Dark -> R.style.Theme_FitViet_Starting_Dark
                ThemeMode.Light -> R.style.Theme_FitViet_Starting_Light
                ThemeMode.System -> R.style.Theme_FitViet_Starting_System
            },
        )
    }

    private companion object {
        const val SPLASH_MAX_HOLD_MS = 500L
    }
}
