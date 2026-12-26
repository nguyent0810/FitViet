package com.fitviet.app.shortcuts

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.net.toUri
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.fitviet.app.MainActivity
import com.fitviet.app.ui.navigation.FitVietDestination
import com.fitviet.app.ui.theme.HrColors

/** Where an app shortcut or a reminder action lands. */
enum class QuickTarget(val key: String, val shortcutId: String?) {
    /** Today's plan session (or the unfinished one): the same no-arg route as the bottom-nav button. */
    TODAY("today", "w3h_today"),

    /** A specific plan day's session, used by a reminder's "Tiếp tục" for an unfinished session. */
    PLAN_DAY("day", null),
    EMPTY_WORKOUT("empty", "w3h_empty"),
    LOG_MEAL("meal", "w3h_meal"),
    LOG_WEIGHT("weight", "w3h_weight"),
    ;

    companion object {
        fun fromKey(key: String?): QuickTarget? = entries.firstOrNull { it.key == key }
    }
}

/**
 * W3-H — app shortcuts and reminder actions reach the app through one deep link,
 * `fitviet://quick/open?target=…&dayId=…`, the same shape as the widgets' link (widget/WidgetLinks).
 * The activity is started with NEW_TASK | CLEAR_TASK, so Navigation builds the back stack from the
 * graph's start destination and Back returns to Home.
 */
object ShortcutLinks {
    const val ROUTE = "quick/open?target={target}&dayId={dayId}"
    private const val ARG_TARGET = "target"
    private const val ARG_DAY_ID = "dayId"
    private const val URI_PATTERN = "fitviet://quick/open?target={target}&dayId={dayId}"

    fun intent(context: Context, target: QuickTarget, dayId: Long = -1L): Intent =
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            .setAction(Intent.ACTION_VIEW)
            .setData("fitviet://quick/open?target=${target.key}&dayId=$dayId".toUri())

    /** The route [target] opens, or null to just show the start destination. Pure, for tests. */
    fun routeFor(target: QuickTarget?, dayId: Long?, onboardingPending: Boolean): String? = when {
        onboardingPending -> null
        target == QuickTarget.TODAY -> FitVietDestination.Workout.createRoute()
        target == QuickTarget.PLAN_DAY && dayId != null -> FitVietDestination.Workout.createRoute(monthlyPlanDayId = dayId)
        target == QuickTarget.EMPTY_WORKOUT -> FitVietDestination.WorkoutEmpty.route
        target == QuickTarget.LOG_MEAL -> com.fitviet.app.ui.nutrition.NutritionQuickAddRequest.ROUTE
        target == QuickTarget.LOG_WEIGHT -> FitVietDestination.ProfileMeasure.route
        else -> null
    }

    /** Registers the landing route. It shows nothing: it forwards at once to the real screen. */
    fun register(builder: NavGraphBuilder, navController: NavHostController) {
        builder.composable(
            route = ROUTE,
            arguments = listOf(
                navArgument(ARG_TARGET) { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument(ARG_DAY_ID) { type = NavType.LongType; defaultValue = -1L },
            ),
            deepLinks = listOf(navDeepLink { uriPattern = URI_PATTERN }),
        ) { entry ->
            val target = QuickTarget.fromKey(entry.arguments?.getString(ARG_TARGET))
            val dayId = entry.arguments?.getLong(ARG_DAY_ID)?.takeIf { it > 0 }
            val context = LocalContext.current
            Box(Modifier.fillMaxSize().background(HrColors.Bg))
            LaunchedEffect(Unit) {
                // Lets the launcher rank the shortcuts the user really uses first.
                target?.shortcutId?.let { runCatching { ShortcutManagerCompat.reportShortcutUsed(context, it) } }
                forward(navController, target, dayId)
            }
        }
    }

    private fun forward(navController: NavHostController, target: QuickTarget?, dayId: Long?) {
        // A shortcut used before onboarding (or after "Reset app data") lands on onboarding.
        val onboardingPending = navController.graph.findStartDestination().route == FitVietDestination.Onboarding.route
        val route = routeFor(target, dayId, onboardingPending)
        if (route == null) {
            navController.popBackStack()
            return
        }
        navController.navigate(route) {
            popUpTo(ROUTE) { inclusive = true }
            launchSingleTop = true
        }
    }
}
