package com.fitviet.app.ui.navigation

sealed class FitVietDestination(val route: String) {
    /** Redesign Gate 2a — the old 2-step OnboardingGoal/OnboardingSplit pair collapsed to this one
     * screen (see [com.fitviet.app.ui.onboarding.OnboardingScreen]). */
    data object Onboarding : FitVietDestination("onboarding/main")
    data object Home : FitVietDestination("home")
    data object Programs : FitVietDestination("programs")
    data object Nutrition : FitVietDestination("nutrition")
    /** Hidden: no UI navigates here while the community feed has no real backend. The route is
     * kept registered so the feature can come back without re-plumbing. */
    data object Community : FitVietDestination("community")

    /** [monthlyPlanDayId] is optional — absent for the free-standing entry points (bottom-nav FAB,
     * the no-arg "resolve today" path), present when started from a specific monthly-plan day
     * (the Today card, a regenerate/preview flow). Redesign Gate 2b removed this route's other
     * former optional arg (`programId`) — every program-triggered session now goes through
     * `MonthlyPlanRepository.generate()` instead (see `ProgramsViewModel.generateFromProgram`),
     * so there's no longer a program-day session this route can be asked to start directly. */
    data object Workout : FitVietDestination("workout?monthlyPlanDayId={monthlyPlanDayId}&mode={mode}&templateId={templateId}") {
        const val ARG_MONTHLY_PLAN_DAY_ID = "monthlyPlanDayId"
        /** P1-3 — a [com.fitviet.app.ui.workout.WorkoutLaunchMode] name: "free" (empty session),
         * "template" (with [ARG_TEMPLATE_ID]), "backdated" (log a past workout) or "hub". */
        const val ARG_MODE = "mode"
        const val ARG_TEMPLATE_ID = "templateId"
        fun createRoute(monthlyPlanDayId: Long? = null, mode: String? = null, templateId: Long? = null): String {
            val args = buildList {
                if (monthlyPlanDayId != null) add("monthlyPlanDayId=$monthlyPlanDayId")
                if (mode != null) add("mode=$mode")
                if (templateId != null) add("templateId=$templateId")
            }
            return if (args.isEmpty()) "workout" else "workout?" + args.joinToString("&")
        }
    }

    /** P1-3 — Home quick actions: an empty free session / the "log a past workout" picker. */
    data object WorkoutEmpty : FitVietDestination("workout/empty")
    data object WorkoutBackdated : FitVietDestination("workout/backdated")

    /** The "Xem trước" (preview) screen for a sample program (Gate 24; redesign Gate 2b demoted
     * it to this one optional, read-only link — the Weekly Schedule screen it used to also be
     * reachable from, with a per-day tap, is retired). Always resolves the program's own nearest
     * upcoming training day — see `WorkoutPreviewViewModel`'s own doc for why a specific
     * `dayOfWeek` arg is no longer meaningful once there's no day-list left to tap into one from. */
    data object WorkoutPreview : FitVietDestination("workout_preview/{programId}") {
        const val ARG_PROGRAM_ID = "programId"
        fun createRoute(programId: Long) = "workout_preview/$programId"
    }

    data object ExerciseDetail : FitVietDestination("exercises/{exerciseId}") {
        const val ARG_EXERCISE_ID = "exerciseId"
        fun createRoute(exerciseId: Long) = "exercises/$exerciseId"
    }

    /** The "Tiến độ" (progress) bottom-nav tab: training diary, weekly recap, calendar. */
    data object Diary : FitVietDestination("diary")

    data object WorkoutCalendar : FitVietDestination("diary/calendar")

    /** Gate D3 — a shareable weekly summary card, reusing Diary's own already-loaded stats. */
    data object DiaryWeeklyRecap : FitVietDestination("diary/weekly-recap")

    /** P1-9 — progress photos: capture/pick, before/after compare, delete. */
    data object ProgressPhotos : FitVietDestination("diary/photos")

    data object Profile : FitVietDestination("profile")

    /** Profile with the measurement check-in sheet opened on arrival (Home's "Cập nhật cân nặng"). */
    data object ProfileMeasure : FitVietDestination("profile/measure")

    /** Feature #1 (Gate 35) — reached from Profile's header avatar tap or its "Chỉnh sửa hồ sơ ›" row. */
    data object ProfileEdit : FitVietDestination("profile/edit")

    /** Feature #6 (Gate 37) — reached from Profile's "Cài đặt ›" row. */
    data object Settings : FitVietDestination("settings")

    /** Feature #5 (Gate 38) — reached from Settings' "Nhắc nhở tập luyện" row. */
    data object Reminders : FitVietDestination("settings/reminders")

    /** Settings › Legal & About pages (P0-8). */
    data object PrivacyPolicy : FitVietDestination("settings/privacy")
    data object About : FitVietDestination("settings/about")
    data object MedicalDisclaimer : FitVietDestination("settings/health-notice")

    /** P1-10 — Settings › Kết nối Health Connect. */
    data object HealthConnect : FitVietDestination("settings/health-connect")

    /** W3-G — Settings › Dữ liệu › Nhập từ Hevy hoặc Strong. */
    data object DataImport : FitVietDestination("settings/import")


    /** "Ghi công nội dung / Content credits": licences and authors of the bundled exercise illustrations
     * and fonts (see `ui/credits/CreditsScreen.kt`). */
    data object Credits : FitVietDestination("credits")

    /** Exercise library grouped by muscle group + a static food reference grouped by ingredient
     * category (Gate 25, restructured Gate E5/E7). */
    data object Handbook : FitVietDestination("handbook")

    /** P1-7 — "Tạo bài tập riêng" form, reached from the Handbook's Exercises tab. */
    data object CustomExerciseNew : FitVietDestination("handbook/custom-exercise/new")

    /** W3-A — "Sửa bài tập riêng": the same form, prefilled, with delete. Reached from the custom
     * exercise's detail screen. */
    data object CustomExerciseEdit : FitVietDestination("handbook/custom-exercise/{exerciseId}/edit") {
        const val ARG_EXERCISE_ID = "exerciseId"
        fun createRoute(exerciseId: Long) = "handbook/custom-exercise/$exerciseId/edit"
    }

    /** Gate E5 — exercises within one muscle group, reached by tapping a group card on the
     * Handbook's Exercises tab. */
    data object HandbookMuscleGroup : FitVietDestination("handbook/muscle-group/{muscleGroupCode}") {
        const val ARG_MUSCLE_GROUP_CODE = "muscleGroupCode"
        fun createRoute(muscleGroupCode: String) = "handbook/muscle-group/$muscleGroupCode"
    }

    /** Gate E7 — foods within one ingredient category, reached by tapping a category card on the
     * Handbook's Foods tab. [category] is the raw display string (Vietnamese, e.g. "Thịt"), used
     * as-is since food categories aren't a stable enum ([com.fitviet.app.data.local.entity
     * .FoodEntity.category] is free text) — matches how [MonthlyPlanDayDetail]/[NutritionRecipeDetail]
     * pass a raw id/string segment, just a string instead of a numeric id here. Uses
     * [android.net.Uri.encode]/[android.net.Uri.decode], not `java.net.URLEncoder`/`URLDecoder` —
     * Navigation Compose's own path-argument decoding is `Uri.decode` (percent-decoding only, no
     * `+`-to-space form-decoding step), so pairing it with `URLEncoder` (which escapes a space as
     * `+`) would round-trip correctly today only by accident and break on a future category
     * containing a literal `+` or `%`. */
    data object HandbookFoodCategory : FitVietDestination("handbook/food-category/{category}") {
        const val ARG_CATEGORY = "category"
        fun createRoute(category: String) = "handbook/food-category/${android.net.Uri.encode(category)}"
    }

    /** "Hit & Run" (Gate 63+) Regenerate UI — the plan's simple day list (see the plan's scope
     * note: not a full calendar). No arg — always shows the one active plan. */
    data object MonthlyPlanDetail : FitVietDestination("monthly_plan")

    /** "Hit & Run" (Gate 63+) Regenerate UI — one day's exercises + swap/regenerate actions. */
    data object MonthlyPlanDayDetail : FitVietDestination("monthly_plan/day/{dayId}") {
        const val ARG_DAY_ID = "dayId"
        fun createRoute(dayId: Long) = "monthly_plan/day/$dayId"
    }

    // ---- Nutrition module (real backend, Part C) — Nutrition (above) is the module's Home. ----

    /** Redesign Gate 5b-i/5b-ii — "Món & thực đơn", merging what used to be `NutritionDiscover`/
     * `NutritionFoods`/`NutritionTemplates`/`NutritionCreatePlan` (all four retired, routes and
     * composables all) into one tabbed screen. No arg — always the one library, matching
     * [NutritionPlan]'s own "one active thing, no id" convention. */
    data object NutritionLibrary : FitVietDestination("nutrition/library")

    data object NutritionRecipeDetail : FitVietDestination("nutrition/recipe/{recipeId}") {
        const val ARG_RECIPE_ID = "recipeId"
        fun createRoute(recipeId: Long) = "nutrition/recipe/$recipeId"
    }

    /** The active plan's generated week — no arg, always shows the one active
     * [com.fitviet.app.data.local.entity.UserMealPlanEntity], same "one active plan" convention as
     * [MonthlyPlanDetail]. */
    data object NutritionPlan : FitVietDestination("nutrition/plan")

    data object NutritionPlanCalendar : FitVietDestination("nutrition/plan/calendar")

    /** W2-I — a program's detail: why/who, body map, 4-week preview, start or switch. */
    data object ProgramDetail : FitVietDestination("programs/detail/{programId}") {
        const val ARG_PROGRAM_ID = "programId"
        fun createRoute(programId: Long) = "programs/detail/$programId"
    }

    /** W2-I — preview of a program file before importing it ([uri] is the file's content URI,
     * from "Nhập tệp" or from another app via the manifest's intent filters). */
    data object ProgramImport : FitVietDestination("programs/import?uri={uri}") {
        const val ARG_URI = "uri"
        fun createRoute(uri: android.net.Uri) = "programs/import?uri=${android.net.Uri.encode(uri.toString())}"
    }
}

// Destinations that show the persistent bottom nav bar (matches 1b/1c/1g/1h in the design spec).
// Redesign Phase 3b — Handbook dropped: it's no longer a top-level tab (see BottomNavBar's own
// NAV_ITEMS_RIGHT doc), reached instead via the Kế hoạch tab's "Thư viện bài tập" row, same
// drill-in treatment MonthlyPlanDetail/ExerciseDetail already get (neither shows the bottom bar).
val BOTTOM_NAV_ROUTES = setOf(
    FitVietDestination.Home.route,
    FitVietDestination.Programs.route,
    FitVietDestination.Nutrition.route,
    FitVietDestination.Diary.route,
)
