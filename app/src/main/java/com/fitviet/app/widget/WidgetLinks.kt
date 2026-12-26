package com.fitviet.app.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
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

/** Where a widget tap lands. */
sealed interface WidgetLink {
    /** Just open the app (its start destination: Home, or onboarding on a fresh install). */
    data object OpenApp : WidgetLink

    /** Start (or resume) the session of a plan day, the same route Home's Today card uses. */
    data class Workout(val monthlyPlanDayId: Long) : WidgetLink

    /** A plan day's detail (a day left without exercises). */
    data class PlanDay(val monthlyPlanDayId: Long) : WidgetLink

    data object Nutrition : WidgetLink
}

/**
 * W2-A — widget taps reach the app through one deep link, `fitviet://widget/open?target=…&dayId=…`,
 * handled by [widgetEntryDestination]. The activity is started with NEW_TASK | CLEAR_TASK, so
 * Navigation builds the back stack from the graph's start destination: Back from the workout returns
 * to Home, as it does when the session is started from Home.
 */
internal object WidgetLinks {
    const val ROUTE = "widget/open?target={target}&dayId={dayId}"
    private const val ARG_TARGET = "target"
    private const val ARG_DAY_ID = "dayId"
    private const val URI_PATTERN = "fitviet://widget/open?target={target}&dayId={dayId}"

    private const val TARGET_WORKOUT = "workout"
    private const val TARGET_PLAN_DAY = "plan-day"
    private const val TARGET_NUTRITION = "nutrition"

    fun intent(context: Context, link: WidgetLink): Intent {
        val base = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val (target, dayId) = when (link) {
            WidgetLink.OpenApp -> return base.setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            is WidgetLink.Workout -> TARGET_WORKOUT to link.monthlyPlanDayId
            is WidgetLink.PlanDay -> TARGET_PLAN_DAY to link.monthlyPlanDayId
            WidgetLink.Nutrition -> TARGET_NUTRITION to -1L
        }
        return base.setAction(Intent.ACTION_VIEW).setData(Uri.parse("fitviet://widget/open?target=$target&dayId=$dayId"))
    }

    /** Registers the deep-link landing route. It shows nothing: it forwards at once to the real screen. */
    fun register(builder: NavGraphBuilder, navController: NavHostController) {
        builder.composable(
            route = ROUTE,
            arguments = listOf(
                navArgument(ARG_TARGET) { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument(ARG_DAY_ID) { type = NavType.LongType; defaultValue = -1L },
            ),
            deepLinks = listOf(navDeepLink { uriPattern = URI_PATTERN }),
        ) { entry ->
            val target = entry.arguments?.getString(ARG_TARGET)
            val dayId = entry.arguments?.getLong(ARG_DAY_ID)?.takeIf { it > 0 }
            Box(Modifier.fillMaxSize().background(HrColors.Bg))
            LaunchedEffect(Unit) { forward(navController, target, dayId) }
        }
    }

    private fun forward(navController: NavHostController, target: String?, dayId: Long?) {
        // A widget drawn before "Reset app data" may still link into a session: onboarding first.
        val startRoute = navController.graph.findStartDestination().route
        val route = when {
            startRoute == FitVietDestination.Onboarding.route -> null
            target == TARGET_WORKOUT && dayId != null -> FitVietDestination.Workout.createRoute(monthlyPlanDayId = dayId)
            target == TARGET_PLAN_DAY && dayId != null -> FitVietDestination.MonthlyPlanDayDetail.createRoute(dayId)
            target == TARGET_NUTRITION -> com.fitviet.app.ui.nutrition.NutritionQuickAddRequest.ROUTE
            else -> null
        }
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

