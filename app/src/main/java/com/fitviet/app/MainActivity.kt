package com.fitviet.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.fitviet.app.data.local.DatabaseCompatibility
import com.fitviet.app.ui.common.HrFeedbackProvider
import com.fitviet.app.ui.navigation.FitVietNavHost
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
        super.onCreate(savedInstanceState)
        val app = application as FitVietApp
        // P1-11: apply the saved theme before the first frame, then follow changes from Settings.
        val themePreferences = app.themePreferences
        ThemeController.apply(this, themePreferences.mode.value)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.CREATED) {
                themePreferences.mode.collect { mode -> ThemeController.apply(this@MainActivity, mode) }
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
                    FitVietNavHost(container = container)
                }
            }
        }
    }
}
