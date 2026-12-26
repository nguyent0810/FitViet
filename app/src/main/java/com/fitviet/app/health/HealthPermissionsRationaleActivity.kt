package com.fitviet.app.health

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import com.fitviet.app.FitVietApp
import com.fitviet.app.ui.common.HrFeedbackProvider
import com.fitviet.app.ui.legal.PrivacyPolicyScreen
import com.fitviet.app.ui.theme.FitVietTheme
import com.fitviet.app.ui.theme.ThemeController

/**
 * Required by Health Connect (P1-10): shown when the user taps "privacy policy" in Health Connect's
 * permission screen. Reached through `androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE` (Android 13
 * and lower) and the `VIEW_PERMISSION_USAGE` activity-alias (Android 14+), see AndroidManifest.xml.
 * It only displays the in-app privacy policy, which has a Health Connect section.
 */
class HealthPermissionsRationaleActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeController.apply(this, (application as FitVietApp).themePreferences.mode.value)
        setContent {
            FitVietTheme {
                HrFeedbackProvider {
                    PrivacyPolicyScreen(onBack = ::finish)
                }
            }
        }
    }
}
