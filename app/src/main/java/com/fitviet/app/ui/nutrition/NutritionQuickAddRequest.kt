package com.fitviet.app.ui.nutrition

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.fitviet.app.ui.navigation.FitVietDestination
import com.fitviet.app.ui.theme.HrColors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * W2-J — "open the Nutrition tab with the quick-add sheet already up", for every entry point outside
 * the tab: Home's "Ghi bữa ăn", the app shortcut (shortcuts/ShortcutLinks) and the widget
 * (widget/WidgetLinks). They all navigate to [ROUTE]; its landing destination shows nothing, sets
 * the one-shot request and switches to the Nutrition tab (same saved-state tab switch as the bottom
 * bar). [NutritionScreen] consumes the request once, so coming back to the tab later never reopens
 * the sheet.
 */
object NutritionQuickAddRequest {
    const val ROUTE = "nutrition/quick-add"

    private val pending = AtomicBoolean(false)

    fun request() = pending.set(true)

    /** True once per [request]. */
    fun consume(): Boolean = pending.getAndSet(false)

    /** Registers [ROUTE] in the nav graph. */
    fun register(builder: NavGraphBuilder, navController: NavHostController) {
        builder.composable(ROUTE) {
            Box(Modifier.fillMaxSize().background(HrColors.Bg))
            LaunchedEffect(Unit) {
                request()
                navController.navigate(FitVietDestination.Nutrition.route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
    }
}
