package com.fitviet.app.data

import android.content.Context
import android.os.SystemClock
import android.util.Log
import com.fitviet.app.crash.CrashReportPreferences
import com.fitviet.app.data.backup.BackupManager
import com.fitviet.app.data.export.DataExportManager
import com.fitviet.app.data.export.DataPreferences
import com.fitviet.app.data.importer.WorkoutImporter
import com.fitviet.app.data.legal.LegalPreferences
import com.fitviet.app.data.local.FitVietDatabase
import com.fitviet.app.data.local.seed.BundledFood
import com.fitviet.app.data.local.seed.DatabaseSeeder
import com.fitviet.app.data.local.seed.ExerciseCatalog
import com.fitviet.app.data.local.seed.SeedGate
import com.fitviet.app.data.local.seed.SeedGateInput
import com.fitviet.app.data.local.seed.SharedPreferencesSeedStampStore
import com.fitviet.app.data.photos.ProgressPhotoStore
import com.fitviet.app.data.preferences.ThemePreferences
import com.fitviet.app.data.repository.DashboardRepository
import com.fitviet.app.data.repository.DiaryRepository
import com.fitviet.app.data.repository.HandbookRepository
import com.fitviet.app.data.repository.NutritionRepository
import com.fitviet.app.data.repository.RoomMealPlanRepository
import com.fitviet.app.data.repository.RoomMonthlyPlanRepository
import com.fitviet.app.data.repository.RoomRecipeRepository
import com.fitviet.app.data.repository.OnboardingRepository
import com.fitviet.app.data.repository.ProfileRepository
import com.fitviet.app.data.repository.ProgressPhotoRepository
import com.fitviet.app.data.repository.ProgressRepository
import com.fitviet.app.data.repository.RemindersRepository
import com.fitviet.app.data.repository.RoomExerciseRepository
import com.fitviet.app.data.repository.RoomProgramRepository
import com.fitviet.app.data.repository.RoomWorkoutRepository
import com.fitviet.app.data.repository.SettingsRepository
import com.fitviet.app.health.AndroidHealthConnectGateway
import com.fitviet.app.health.HealthConnectManager
import com.fitviet.app.health.HealthConnectPreferences
import com.fitviet.app.health.HealthConnectSync
import com.fitviet.app.health.HealthSync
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
    /** P1-15 Settings › Quyền riêng tư › Gửi báo cáo lỗi (SharedPreferences, read by ACRA too). */
    val crashReportPreferences: CrashReportPreferences = CrashReportPreferences(context),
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
    /** W1-C week streak: goal history, "Tạm nghỉ" pauses, celebrated milestone (SharedPreferences). */
    val streakPreferences = com.fitviet.app.data.preferences.StreakPreferences(context)
    /** W1-C — the one week-streak source shared by Home, Progress and the finish screen. */
    val weekStreakRepository = com.fitviet.app.data.repository.WeekStreakRepository(
        workoutSessionDao = database.workoutSessionDao(),
        settingsDao = database.settingsDao(),
        monthlyPlanDao = database.monthlyPlanDao(),
        preferences = streakPreferences,
    )
    val workoutRepository = RoomWorkoutRepository(
        database.workoutSessionDao(),
        database.setLogDao(),
        database.exerciseDao(),
        database.workoutTemplateDao(),
        weekStreak = { today -> weekStreakRepository.current(today).weeks },
    )
    /** P1-4 bar weight for the plate calculator and warm-up ramp. */
    val workoutPreferences = com.fitviet.app.data.preferences.WorkoutPreferences(context)
    /** P1-2 background "rest is over" alarm. */
    val restTimerAlarm: com.fitviet.app.reminders.RestTimerAlarm = com.fitviet.app.reminders.AlarmRestTimerAlarm(context)
    /** W1-B ongoing "buổi tập đang diễn ra" notification. */
    val workoutLiveSink: com.fitviet.app.workoutlive.WorkoutLiveSink = com.fitviet.app.workoutlive.WorkoutLiveNotifier.get(context)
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
        settingsDao = database.settingsDao(),
        setLogDao = database.setLogDao(),
        monthlyPlanRepository = monthlyPlanRepository,
        weekStreakRepository = weekStreakRepository,
        exerciseDao = database.exerciseDao(),
    )
    val diaryRepository = DiaryRepository(
        workoutSessionDao = database.workoutSessionDao(),
        setLogDao = database.setLogDao(),
    )
    val nutritionRepository = NutritionRepository(database.mealDao(), database.settingsDao(), database.foodDao())
    /** P1-10 Health Connect: optional, off by default (SharedPreferences `health_connect.xml`). */
    val healthConnectPreferences = HealthConnectPreferences(context)
    private val healthConnectGateway = AndroidHealthConnectGateway(context)
    val healthSync: HealthSync = HealthConnectSync(healthConnectGateway, healthConnectPreferences)
    val healthConnectManager = HealthConnectManager(
        gateway = healthConnectGateway,
        state = healthConnectPreferences,
        sync = healthSync,
        workoutSessionDao = database.workoutSessionDao(),
        measurementDao = database.measurementDao(),
    )
    /** W1-F — the "Tăng cân" flag (a larger surplus on top of the stored BULK goal). */
    val goalPreferences = com.fitviet.app.data.preferences.GoalPreferences(context)
    /** W2-I — which program the active monthly plan was started from (SharedPreferences). */
    val programPreferences = com.fitviet.app.data.preferences.ProgramPreferences(context)
    val profileRepository = ProfileRepository(
        settingsDao = database.settingsDao(),
        measurementDao = database.measurementDao(),
        healthSync = healthSync,
        weightGainStore = goalPreferences,
    )
    /** P1-9 progress photos: files in filesDir/progress_photos/, rows in `progress_photos`. */
    val progressPhotoStore = ProgressPhotoStore(context)
    val progressPhotoRepository = ProgressPhotoRepository(database.progressPhotoDao(), progressPhotoStore)
    /** The "Tiến độ" tab (W3 Progress hub). */
    val progressRepository = ProgressRepository(
        workoutSessionDao = database.workoutSessionDao(),
        setLogDao = database.setLogDao(),
        measurementDao = database.measurementDao(),
        progressPhotoDao = database.progressPhotoDao(),
        weekStreakRepository = weekStreakRepository,
        exerciseDao = database.exerciseDao(),
    )
    val handbookRepository = HandbookRepository(database.exerciseDao(), database.foodDao())
    val settingsRepository = SettingsRepository(
        database = database,
        workoutSessionDao = database.workoutSessionDao(),
        mealDao = database.mealDao(),
        measurementDao = database.measurementDao(),
        settingsDao = database.settingsDao(),
        communityPostDao = database.communityPostDao(),
        progressPhotoDao = database.progressPhotoDao(),
        photoFiles = progressPhotoStore,
        healthSyncState = healthConnectPreferences,
        preferenceResets = listOf(
            { streakPreferences.reset() },
            { goalPreferences.weightGain = false },
            { highlightsPreferences.reset() },
            { skillsPreferences.reset() },
            // r2-craft-rest: smart-reminder state (daily cap, "Để sau" suggestion) is user state too.
            { com.fitviet.app.reminders.ReminderPreferences.get(context).reset() },
        ),
    )
    /** Health-notice acknowledgement (SharedPreferences, not Room; survives "Reset app"). */
    val legalPreferences = LegalPreferences(context)
    /** Whole-database backup/restore to a user-picked file (Settings › Dữ liệu). */
    val backupManager = BackupManager(context.applicationContext, database, applicationScope)

    /** W1-D — CSV export and the backup reminder (Settings › Dữ liệu). */
    val dataExportManager = DataExportManager(context.applicationContext, database, DataPreferences.create(context))

    /** W3-G — import workout history from Hevy / Strong CSV (Settings › Dữ liệu). */
    val workoutImporter = WorkoutImporter(context.applicationContext, database)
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

    /** W2-B/W2-C — badge unlock days, seen badges and opened recaps (SharedPreferences `highlights.xml`). */
    val highlightsPreferences = com.fitviet.app.data.highlights.HighlightsPreferences(context)
    /** W2-B/W2-C — badges and monthly/yearly recaps, derived from the training log. */
    val highlightsRepository = com.fitviet.app.data.highlights.HighlightsRepository(
        workoutSessionDao = database.workoutSessionDao(),
        setLogDao = database.setLogDao(),
        exerciseDao = database.exerciseDao(),
        mealDao = database.mealDao(),
        measurementDao = database.measurementDao(),
        weekStreakRepository = weekStreakRepository,
        preferences = highlightsPreferences,
    )

    /** W3-F — which mastered skill-tree steps were already celebrated (SharedPreferences `skills.xml`). */
    val skillsPreferences by lazy { com.fitviet.app.data.skills.SkillsPreferences(context) }
    /** W3-F — calisthenics skill-tree progress, derived from the training log. */
    val skillsRepository by lazy {
        com.fitviet.app.data.skills.SkillsRepository(database.setLogDao(), database.exerciseDao(), skillsPreferences)
    }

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
        val assets = context.applicationContext.assets
        val seedStart = SystemClock.elapsedRealtime()
        val outcome = DatabaseSeeder(
            database = database,
            bundledFoodsJson = { assets.open(BundledFood.ASSET_PATH).bufferedReader().use { it.readText() } },
            // P1-13: skip the whole catalog diff (and the 277 KB JSON parse) while nothing changed.
            gate = SeedGateInput(
                store = SharedPreferencesSeedStampStore(context),
                datasetHeader = {
                    assets.open(BundledFood.ASSET_PATH).bufferedReader().use { reader ->
                        val buffer = CharArray(SeedGate.DATASET_HEADER_CHARS)
                        String(buffer, 0, reader.read(buffer).coerceAtLeast(0))
                    }
                },
                appUpdateTime = appUpdateTime(context),
            ),
            exerciseCatalogJson = { assets.open(ExerciseCatalog.ASSET_PATH).bufferedReader().use { it.readText() } },
        ).seedIfNeeded()
        Log.i("AppContainer", "Catalog seed ${outcome.name.lowercase()} in ${SystemClock.elapsedRealtime() - seedStart} ms")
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
            // P1-9: drop photo files left without a row (crash mid-save, restored backup).
            runCatching { progressPhotoRepository.sweepOrphans() }
                .onFailure { Log.w("AppContainer", "Progress photo sweep failed", it) }
            // P1-10: mirror finished workouts and weights while the Health Connect switch is on.
            healthConnectManager.start(applicationScope)
            // W2-A: keep placed home-screen widgets current (no-op while none is placed).
            com.fitviet.app.widget.WidgetSync.start(context, this@AppContainer, applicationScope)
            // W3-H: launcher long-press shortcuts, kept in the in-app language and current state.
            com.fitviet.app.shortcuts.AppShortcuts.start(context, this@AppContainer, applicationScope)
        }
    }
}

/** When this package was last installed or updated; part of the seed stamp (see SeedGate). */
private fun appUpdateTime(context: Context): Long =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime }.getOrDefault(0L)
