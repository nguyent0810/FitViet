package com.fitviet.app.data

import android.content.Context
import android.util.Log
import com.fitviet.app.data.backup.BackupManager
import com.fitviet.app.data.legal.LegalPreferences
import com.fitviet.app.data.local.FitVietDatabase
import com.fitviet.app.data.local.seed.BundledFood
import com.fitviet.app.data.local.seed.DatabaseSeeder
import com.fitviet.app.data.preferences.ThemePreferences
import com.fitviet.app.data.repository.CommunityRepository
import com.fitviet.app.data.repository.DashboardRepository
import com.fitviet.app.data.repository.DiaryRepository
import com.fitviet.app.data.repository.HandbookRepository
import com.fitviet.app.data.repository.NutritionRepository
import com.fitviet.app.data.repository.RoomMealPlanRepository
import com.fitviet.app.data.repository.RoomMonthlyPlanRepository
import com.fitviet.app.data.repository.RoomRecipeRepository
import com.fitviet.app.data.repository.OnboardingRepository
import com.fitviet.app.data.repository.ProfileRepository
import com.fitviet.app.data.repository.RemindersRepository
import com.fitviet.app.data.repository.RoomExerciseRepository
import com.fitviet.app.data.repository.RoomProgramRepository
import com.fitviet.app.data.repository.RoomWorkoutRepository
import com.fitviet.app.data.repository.SettingsRepository
import com.fitviet.app.reminders.AlarmReminderScheduler
import com.fitviet.app.reminders.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Simple manual DI container — no framework is used, this app has few enough dependencies to wire by hand. */
class AppContainer(
    context: Context,
    /** Settings › Display › Theme (SharedPreferences, not Room). Owned by FitVietApp so MainActivity can
     * read it even when the database cannot be opened. */
    val themePreferences: ThemePreferences = ThemePreferences(context),
) {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: FitVietDatabase = FitVietDatabase.getInstance(context)
    val onboardingRepository = OnboardingRepository(database.settingsDao())
    val programRepository = RoomProgramRepository(
        database = database,
        programDao = database.programDao(),
        programDayDao = database.programDayDao(),
        programExerciseDao = database.programExerciseDao(),
        exerciseDao = database.exerciseDao(),
        settingsDao = database.settingsDao(),
    )
    val exerciseRepository = RoomExerciseRepository(database.exerciseDao())
    val workoutRepository = RoomWorkoutRepository(database.workoutSessionDao(), database.setLogDao(), database.exerciseDao(), database.workoutTemplateDao())
    /** P1-4 bar weight for the plate calculator and warm-up ramp. */
    val workoutPreferences = com.fitviet.app.data.preferences.WorkoutPreferences(context)
    /** P1-2 background "rest is over" alarm. */
    val restTimerAlarm: com.fitviet.app.reminders.RestTimerAlarm = com.fitviet.app.reminders.AlarmRestTimerAlarm(context)
    // Declared before dashboardRepository, which now takes it as a constructor dependency
    // (Gate 1c — DashboardRepository's Today-card resolution moved to MonthlyPlanRepository
    // .observeTodaySession, shared with WorkoutViewModel's single session entry point, so it no
    // longer needs monthlyPlanDayDao/monthlyPlanExerciseDao directly).
    val monthlyPlanRepository = RoomMonthlyPlanRepository(
        database = database,
        monthlyPlanDao = database.monthlyPlanDao(),
        monthlyPlanWeekDao = database.monthlyPlanWeekDao(),
        monthlyPlanDayDao = database.monthlyPlanDayDao(),
        monthlyPlanExerciseDao = database.monthlyPlanExerciseDao(),
        splitTemplateDao = database.splitTemplateDao(),
        exerciseDao = database.exerciseDao(),
        setLogDao = database.setLogDao(),
        workoutSessionDao = database.workoutSessionDao(),
        settingsDao = database.settingsDao(),
    )
    val dashboardRepository = DashboardRepository(
        workoutSessionDao = database.workoutSessionDao(),
        mealDao = database.mealDao(),
        measurementDao = database.measurementDao(),
        settingsDao = database.settingsDao(),
        setLogDao = database.setLogDao(),
        monthlyPlanRepository = monthlyPlanRepository,
    )
    val diaryRepository = DiaryRepository(
        workoutSessionDao = database.workoutSessionDao(),
        setLogDao = database.setLogDao(),
    )
    val nutritionRepository = NutritionRepository(database.mealDao(), database.settingsDao(), database.foodDao())
    val profileRepository = ProfileRepository(
        settingsDao = database.settingsDao(),
        measurementDao = database.measurementDao(),
    )
    val communityRepository = CommunityRepository(database.communityPostDao(), database.settingsDao())
    val handbookRepository = HandbookRepository(database.exerciseDao(), database.foodDao())
    val settingsRepository = SettingsRepository(
        database = database,
        workoutSessionDao = database.workoutSessionDao(),
        mealDao = database.mealDao(),
        measurementDao = database.measurementDao(),
        settingsDao = database.settingsDao(),
        communityPostDao = database.communityPostDao(),
    )
    /** Health-notice acknowledgement (SharedPreferences, not Room; survives "Reset app"). */
    val legalPreferences = LegalPreferences(context)
    /** Whole-database backup/restore to a user-picked file (Settings › Dữ liệu). */
    val backupManager = BackupManager(context.applicationContext, database)
    /** Arms/cancels the real `AlarmManager` alarms behind workout reminders. Exposed only for
     * wiring — go through [remindersRepository], which serialises scheduling with its own writes. */
    val reminderScheduler: ReminderScheduler = AlarmReminderScheduler(context, database.reminderDao())
    val remindersRepository = RemindersRepository(database.reminderDao(), reminderScheduler)
    val recipeRepository = RoomRecipeRepository(
        recipeDao = database.recipeDao(),
        recipeIngredientDao = database.recipeIngredientDao(),
        recipeVariantDao = database.recipeVariantDao(),
        foodDao = database.foodDao(),
        favoriteRecipeDao = database.favoriteRecipeDao(),
    )
    val mealPlanRepository = RoomMealPlanRepository(
        database = database,
        userMealPlanDao = database.userMealPlanDao(),
        mealPlanDayDao = database.mealPlanDayDao(),
        mealPlanMealDao = database.mealPlanMealDao(),
        mealPlanTemplateDao = database.mealPlanTemplateDao(),
        recipeDao = database.recipeDao(),
        recipeIngredientDao = database.recipeIngredientDao(),
        recipeVariantDao = database.recipeVariantDao(),
        foodDao = database.foodDao(),
    )

    /** Drives [com.fitviet.app.util.LocaleController] from the persisted 1i language setting — a
     * cross-cutting app-level concern, not Profile-feature business logic, so it lives here rather
     * than on [ProfileRepository]. */
    val languageIsEnglish: Flow<Boolean> = database.settingsDao().observe().map { it?.languageIsEnglish ?: false }

    /** Seeding runs once on first launch; callers that read seed content (e.g. the workout flow's
     * exercise catalog) must await this first so they don't race an empty, not-yet-seeded table.
     *
     * P0-2 — also closes workout sessions abandoned for more than 12 hours (as ended early) and
     * deletes empty open sessions, before any screen can start or resume one. */
    val databaseReady: Deferred<Unit> = applicationScope.async {
        DatabaseSeeder(database) {
            context.applicationContext.assets.open(BundledFood.ASSET_PATH).bufferedReader().use { it.readText() }
        }.seedIfEmpty()
        // Housekeeping only: a failure here must not block every screen that awaits this.
        runCatching { workoutRepository.closeStaleSessions(System.currentTimeMillis()) }
            .onFailure { Log.w("AppContainer", "Closing stale workout sessions failed", it) }
    }

    // Workout reminders: re-arm every alarm once per process start. The system drops alarms on
    // force-stop (and some OEM task killers do the same) without any broadcast the app could react
    // to, so app start is the one dependable moment to restore them. Must stay below
    // [databaseReady] — property initialisers and init blocks run in declaration order.
    init {
        applicationScope.launch {
            runCatching { databaseReady.await() }
            runCatching { remindersRepository.rescheduleAll() }
        }
    }
}
