package com.fitviet.app.ui.common

/**
 * P1-14: stable Compose `testTag`s for the Maestro end-to-end flows in `.maestro/`.
 *
 * The nav host sets `testTagsAsResourceId`, so each tag is visible to UI Automator (and Maestro's
 * `id:` selector) as a resource id. Dialogs and bottom sheets are separate windows and don't inherit
 * that flag; a sheet that needs a tagged control sets it again on its own content root.
 * Tags are test hooks only: renaming one means updating the flows that use it.
 */
object TestTags {
    const val NAV_FAB = "nav_workout_fab"
    fun navTab(route: String) = "nav_$route"

    const val ONBOARDING_PRIMARY = "onboarding_primary"

    const val HOME_RESUME = "home_resume_cta"
    const val HOME_QUICK_EMPTY = "home_quick_empty"
    const val HOME_QUICK_BACKDATED = "home_quick_backdated"
    const val HOME_QUICK_MEAL = "home_quick_meal"
    const val HOME_QUICK_WEIGHT = "home_quick_weight"

    const val WORKOUT_PRIMARY = "workout_primary_cta"
    const val WORKOUT_FINISH = "workout_finish_cta"
    const val WORKOUT_EXIT = "workout_exit"
    const val WORKOUT_EXERCISE_LIST = "workout_exercise_list"
    const val WORKOUT_REST_SKIP = "workout_rest_skip"
    fun doneSetRow(index: Int) = "workout_set_done_$index"
    // W2-G: set types, RPE, notes, drop sets.
    fun setBadge(index: Int) = "workout_set_badge_$index"
    fun setTypeOption(type: String) = "workout_set_type_${type.lowercase()}"
    const val SET_NOTE_FIELD = "workout_set_note"
    const val SET_SHEET_DONE = "workout_set_sheet_done"
    const val RPE_SWITCH = "workout_rpe_switch"
    const val WORKOUT_ADD_DROP = "workout_add_drop"
    const val WORKOUT_REST_DROP = "workout_rest_drop"
    const val PROGRESSION_APPLY = "workout_progression_apply"

    const val NUTRITION_QUICK_ADD = "nutrition_quick_add"

    fun measureField(metricName: String) = "measure_${metricName.lowercase()}"

    const val LIBRARY_SEARCH = "exercise_library_search"
}
