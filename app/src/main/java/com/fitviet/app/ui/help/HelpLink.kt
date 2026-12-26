package com.fitviet.app.ui.help

import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.fitviet.app.R
import com.fitviet.app.ui.navigation.FitVietDestination
import com.fitviet.app.ui.recap.HighlightsRoutes

/**
 * W3-E — the screens a help article (or a "Có gì mới" highlight) may open. The JSON names them by
 * [key] only, so an asset can never hold a raw route that drifts from the nav graph; every route here
 * is built from the destinations' own constants. [tab] routes are bottom-nav tabs and are opened the
 * way the bottom bar opens them (one saved stack per tab).
 */
enum class HelpLink(val key: String, val route: String, val labelRes: Int, val tab: Boolean = false) {
    HOME("home", FitVietDestination.Home.route, R.string.help_link_home, tab = true),
    WORKOUT_HUB("workout_hub", FitVietDestination.Workout.createRoute(mode = "hub"), R.string.help_link_workout_hub),
    WORKOUT_EMPTY("workout_empty", FitVietDestination.WorkoutEmpty.route, R.string.help_link_workout_empty),
    WORKOUT_BACKDATED("workout_backdated", FitVietDestination.WorkoutBackdated.route, R.string.help_link_workout_backdated),
    PROGRAMS("programs", FitVietDestination.Programs.route, R.string.help_link_programs, tab = true),
    MONTHLY_PLAN("monthly_plan", FitVietDestination.MonthlyPlanDetail.route, R.string.help_link_monthly_plan),
    LIBRARY("library", FitVietDestination.Handbook.route, R.string.help_link_library),
    CUSTOM_EXERCISE("custom_exercise", FitVietDestination.CustomExerciseNew.route, R.string.help_link_custom_exercise),
    NUTRITION("nutrition", FitVietDestination.Nutrition.route, R.string.help_link_nutrition, tab = true),
    PROGRESS("progress", FitVietDestination.Diary.route, R.string.help_link_progress, tab = true),
    CALENDAR("calendar", FitVietDestination.WorkoutCalendar.route, R.string.help_link_calendar),
    PHOTOS("photos", FitVietDestination.ProgressPhotos.route, R.string.help_link_photos),
    MEASURE("measure", FitVietDestination.ProfileMeasure.route, R.string.help_link_measure),
    PROFILE("profile", FitVietDestination.Profile.route, R.string.help_link_profile),
    ACHIEVEMENTS("achievements", HighlightsRoutes.ACHIEVEMENTS, R.string.help_link_achievements),
    RECAPS("recaps", HighlightsRoutes.RECAPS, R.string.help_link_recaps),
    WEEKLY_RECAP("weekly_recap", FitVietDestination.DiaryWeeklyRecap.route, R.string.help_link_weekly_recap),
    SETTINGS("settings", FitVietDestination.Settings.route, R.string.help_link_settings),
    REMINDERS("reminders", FitVietDestination.Reminders.route, R.string.help_link_reminders),
    HEALTH_CONNECT("health_connect", FitVietDestination.HealthConnect.route, R.string.help_link_health_connect),
    IMPORT("import", FitVietDestination.DataImport.route, R.string.help_link_import),
    PRIVACY("privacy", FitVietDestination.PrivacyPolicy.route, R.string.help_link_privacy),
    HEALTH_NOTICE("health_notice", FitVietDestination.MedicalDisclaimer.route, R.string.help_link_health_notice),
    ABOUT("about", FitVietDestination.About.route, R.string.help_link_about),
    CHANGELOG("changelog", HelpRoutes.CHANGELOG, R.string.help_link_changelog),
    ;

    companion object {
        fun fromKey(key: String): HelpLink? = entries.firstOrNull { it.key == key }
    }
}

/** Opens [link]. Returns false (and navigates nowhere) if the route is not in the graph. */
fun NavController.openHelpLink(link: HelpLink): Boolean = try {
    if (link.tab) {
        navigate(link.route) {
            popUpTo(graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    } else {
        navigate(link.route)
    }
    true
} catch (e: IllegalArgumentException) {
    android.util.Log.w("Help", "No destination for ${link.route}", e)
    false
}
