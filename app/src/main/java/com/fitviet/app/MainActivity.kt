package com.fitviet.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.ui.graphics.toArgb
import com.fitviet.app.data.local.DatabaseCompatibility
import com.fitviet.app.ui.navigation.FitVietNavHost
import com.fitviet.app.ui.startup.DatabaseNewerScreen
import com.fitviet.app.ui.theme.FitVietTheme
import com.fitviet.app.ui.theme.HrColors

// AppCompatActivity (not plain ComponentActivity) — AppCompatDelegate.setApplicationLocales()
// (see util/LocaleController.kt) only re-applies the chosen locale to a running activity via
// AppCompatActivity's attachBaseContext() override on API 26-32; AppLocalesMetadataHolderService
// alone only handles persisting the choice, not applying it to this activity's resources.
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Explicit dark styles, not the default SystemBarStyle.auto(): the app is dark-only, but
        // auto() follows the *system* night mode, so a device in light mode (and every API 26-28
        // device with a 3-button bar) got a light-grey scrim with dark icons over a near-black UI.
        // The navigation bar takes BottomNavBar's own background so the two read as one surface.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(HrColors.BgDeep.toArgb()),
        )
        val app = application as FitVietApp
        val compatibility = app.databaseCompatibility
        if (compatibility is DatabaseCompatibility.NewerThanApp) {
            // The database was written by a newer app version: never open (or wipe) it, ask the
            // user to update instead. See FitVietApp.
            setContent { FitVietTheme { DatabaseNewerScreen(problem = compatibility) } }
            return
        }
        val container = app.container
        setContent {
            FitVietTheme {
                FitVietNavHost(container = container)
            }
        }
    }
}
