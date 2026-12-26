package com.fitviet.app.ui.navigation

import android.util.Log
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.fitviet.app.R
import androidx.compose.ui.res.stringResource
import com.fitviet.app.data.AppContainer
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.ui.calendar.WorkoutCalendarScreen
import com.fitviet.app.ui.calendar.WorkoutCalendarViewModel
import com.fitviet.app.ui.common.HrMessenger
import com.fitviet.app.ui.common.HrSnackbarHost
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.ui.community.CommunityScreen
import com.fitviet.app.ui.community.CommunityViewModel
import com.fitviet.app.ui.credits.CreditsScreen
import com.fitviet.app.ui.dashboard.DashboardScreen
import com.fitviet.app.ui.dashboard.DashboardViewModel
import com.fitviet.app.ui.diary.DiaryScreen
import com.fitviet.app.ui.diary.DiaryViewModel
import com.fitviet.app.ui.diary.ProgressPhotosScreen
import com.fitviet.app.ui.diary.ProgressPhotosViewModel
import com.fitviet.app.ui.health.HealthConnectScreen
import com.fitviet.app.ui.health.HealthConnectViewModel
import com.fitviet.app.ui.exercise.ExerciseDetailScreen
import com.fitviet.app.ui.exercise.ExerciseDetailViewModel
import com.fitviet.app.ui.exercise.CustomExerciseScreen
import com.fitviet.app.ui.exercise.CustomExerciseViewModel
import com.fitviet.app.ui.handbook.HandbookFoodCategoryScreen
import com.fitviet.app.ui.handbook.HandbookFoodCategoryViewModel
import com.fitviet.app.ui.handbook.HandbookMuscleGroupScreen
import com.fitviet.app.ui.handbook.HandbookMuscleGroupViewModel
import com.fitviet.app.ui.handbook.HandbookScreen
import com.fitviet.app.ui.handbook.HandbookViewModel
import com.fitviet.app.ui.monthlyplan.MonthlyPlanDayDetailScreen
import com.fitviet.app.ui.monthlyplan.MonthlyPlanDayDetailViewModel
import com.fitviet.app.ui.monthlyplan.MonthlyPlanDetailScreen
import com.fitviet.app.ui.monthlyplan.MonthlyPlanDetailViewModel
import com.fitviet.app.ui.nutrition.NutritionScreen
import com.fitviet.app.ui.nutrition.NutritionViewModel
import com.fitviet.app.ui.nutrition.calendar.CalendarScreen
import com.fitviet.app.ui.nutrition.calendar.CalendarViewModel
import com.fitviet.app.ui.nutrition.library.NutritionLibraryScreen
import com.fitviet.app.ui.nutrition.library.NutritionLibraryViewModel
import com.fitviet.app.ui.nutrition.plan.PlanScreen
import com.fitviet.app.ui.nutrition.plan.PlanViewModel
import com.fitviet.app.ui.nutrition.recipedetail.RecipeDetailScreen
import com.fitviet.app.ui.nutrition.recipedetail.RecipeDetailViewModel
import com.fitviet.app.ui.legal.AboutScreen
import com.fitviet.app.ui.legal.MedicalDisclaimerDialog
import com.fitviet.app.ui.legal.MedicalDisclaimerScreen
import com.fitviet.app.ui.legal.PrivacyPolicyScreen
import com.fitviet.app.ui.onboarding.OnboardingScreen
import com.fitviet.app.ui.onboarding.OnboardingViewModel
import com.fitviet.app.ui.profile.ProfileEditScreen
import com.fitviet.app.ui.profile.ProfileEditViewModel
import com.fitviet.app.ui.profile.ProfileScreen
import com.fitviet.app.ui.profile.ProfileViewModel
import com.fitviet.app.ui.programs.ProgramFileIntentEffect
import com.fitviet.app.ui.programs.ProgramsListScreen
import com.fitviet.app.ui.programs.openProgramImport
import com.fitviet.app.ui.programs.programRoutes
import com.fitviet.app.ui.programs.ProgramsViewModel
import com.fitviet.app.ui.quickgenerate.QuickGenerateViewModel
import com.fitviet.app.ui.recap.HighlightsRoutes
import com.fitviet.app.ui.recap.HomeHighlightCard
import com.fitviet.app.ui.recap.ProgressHighlightsRow
import com.fitviet.app.ui.recap.WeeklyRecapStory
import com.fitviet.app.ui.recap.highlightsGraph
import com.fitviet.app.ui.skills.ProgressEntryStack
import com.fitviet.app.ui.skills.SkillsEntryCard
import com.fitviet.app.ui.skills.SkillsRoutes
import com.fitviet.app.ui.skills.skillsGraph
import com.fitviet.app.ui.reminders.RemindersScreen
import com.fitviet.app.ui.reminders.RemindersViewModel
import com.fitviet.app.ui.settings.ImportScreen
import com.fitviet.app.ui.settings.ImportViewModel
import com.fitviet.app.ui.settings.SettingsScreen
import com.fitviet.app.ui.settings.SettingsViewModel
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.workout.WorkoutPreviewScreen
import com.fitviet.app.ui.workout.WorkoutPreviewViewModel
import com.fitviet.app.ui.workout.WorkoutScreen
import com.fitviet.app.ui.workout.WorkoutLabels
import com.fitviet.app.ui.workout.WorkoutLaunch
import com.fitviet.app.ui.workout.WorkoutLaunchMode
import com.fitviet.app.ui.workout.WorkoutViewModel
import com.fitviet.app.util.LocaleController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
fun FitVietNavHost(container: AppContainer) {
    // Keeps the real per-app locale (see LocaleController) in sync with the persisted 1i language
    // setting on every launch and every toggle. Idempotent, so re-firing after the locale-change
    // recreation this triggers is harmless. initialValue is null (not false) so a device that has
    // English persisted doesn't flash Vietnamese-then-English (and recreate twice) on cold start —
    // same "unknown yet, don't assume" pattern as onboardingCompleted below.
    val isEnglish by container.languageIsEnglish.collectAsStateWithLifecycle(initialValue = null)
    LaunchedEffect(isEnglish) { isEnglish?.let(LocaleController::apply) }

    // Onboarding completion decides the start destination, so hold off composing the graph
    // until the first read of settings resolves (null = unknown yet, not "not completed").
    val onboardingCompleted by container.onboardingRepository.isOnboardingCompleted()
        .collectAsStateWithLifecycle(initialValue = null)

    when (val completed = onboardingCompleted) {
        null -> Box(modifier = Modifier.fillMaxSize().background(HrColors.Bg))
        else -> FitVietNavGraph(startAtOnboarding = !completed, container = container)
    }
}

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalComposeUiApi::class)
@Composable
private fun FitVietNavGraph(startAtOnboarding: Boolean, container: AppContainer) {
    val navController = rememberNavController()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    val startDestination = if (startAtOnboarding) FitVietDestination.Onboarding.route else FitVietDestination.Home.route
    val messenger = LocalHrMessenger.current
    // W2-I — a program file opened from another app (Zalo, Files) lands on the import preview.
    ProgramFileIntentEffect(onProgramFile = { uri -> navController.openProgramImport(uri) })

    Scaffold(
        // P1-14: expose Compose testTags as resource ids so Maestro (.maestro/) can select them.
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        // P1-11: app-wide messages (LocalHrMessenger) appear above the bottom navigation.
        snackbarHost = { HrSnackbarHost() },
        bottomBar = {
            if (currentRoute in BOTTOM_NAV_ROUTES) {
                BottomNavBar(
                    currentRoute = currentRoute,
                    onNavigate = { destination -> navController.navigateToTab(destination) },
                    onFabClick = { navController.navigate(FitVietDestination.Workout.createRoute()) },
                )
            }
        },
    ) { innerPadding ->
        // Gate D1 — a snappier app-wide screen-to-screen crossfade (220/180ms; nav-compose 2.8.5's
        // own NavHost default is already a 700ms fadeIn/fadeOut, not an abrupt cut, but the brief
        // called for shorter transitions) plus a SharedTransitionLayout scope for the single
        // Library->RecipeDetail card-title shared element below (the source moved from the retired
        // DiscoverScreen to NutritionLibraryScreen's own RecipeRow in Gate 5b-i, same shared-element
        // key); wrapping the whole graph here means every OTHER composable() block in this file
        // needed zero changes.
        SharedTransitionLayout {
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier.padding(innerPadding),
                enterTransition = { fadeIn(animationSpec = tween(220)) },
                exitTransition = { fadeOut(animationSpec = tween(180)) },
                popEnterTransition = { fadeIn(animationSpec = tween(220)) },
                popExitTransition = { fadeOut(animationSpec = tween(180)) },
            ) {
            highlightsGraph(container.highlightsRepository, navController)
            skillsGraph(container.skillsRepository, container.monthlyPlanRepository, navController)
            composable(FitVietDestination.Onboarding.route) {
                val viewModel: OnboardingViewModel = viewModel(
                    factory = OnboardingViewModel.Factory(container.onboardingRepository, container.monthlyPlanRepository, container.profileRepository),
                )
                val coroutineScope = rememberCoroutineScope()
                // P0-8: the health notice must be acknowledged once before the first plan is made.
                val disclaimerAcknowledged by container.legalPreferences.disclaimerAcknowledged.collectAsStateWithLifecycle()
                var showDisclaimer by rememberSaveable { mutableStateOf(false) }
                // W3 — the summary step offers "train now" or "create the plan, train later".
                var startNow by rememberSaveable { mutableStateOf(true) }
                // Await the write+generate before navigating (popUpTo below clears this screen's own
                // ViewModel, which would cancel an in-flight write). "Train now" then lands in the
                // live session for today (the same no-arg entry point the bottom-nav FAB uses);
                // "later" stays on Home, whose Today card has the session ready.
                val submitOnboarding: () -> Unit = {
                    coroutineScope.launchReportingErrors(messenger, "Onboarding", "submit() failed") {
                        if (viewModel.submit()) {
                            navController.navigate(FitVietDestination.Home.route) {
                                popUpTo(FitVietDestination.Onboarding.route) { inclusive = true }
                            }
                            if (startNow) navController.navigate(FitVietDestination.Workout.createRoute())
                        }
                    }
                }
                OnboardingScreen(
                    viewModel = viewModel,
                    onSubmit = { now ->
                        startNow = now
                        if (disclaimerAcknowledged) submitOnboarding() else showDisclaimer = true
                    },
                )
                if (showDisclaimer) {
                    MedicalDisclaimerDialog(
                        onAcknowledge = {
                            container.legalPreferences.acknowledgeDisclaimer()
                            showDisclaimer = false
                            submitOnboarding()
                        },
                        onDismiss = { showDisclaimer = false },
                    )
                }
            }
            composable(FitVietDestination.Home.route) {
                val viewModel: DashboardViewModel = viewModel(
                    factory = DashboardViewModel.Factory(container.dashboardRepository, container.monthlyPlanRepository, container.remindersRepository),
                )
                // Redesign Gate 3c — GenerateSheet's own state holder, scoped to this route (see
                // GenerateSheet.kt's own doc for why it's hosted per-screen rather than behind a
                // shared nav destination the way the retired QuickGenerateScreen was).
                val dashboardQuickGenerateViewModel: QuickGenerateViewModel = viewModel(
                    factory = QuickGenerateViewModel.Factory(container.onboardingRepository, container.monthlyPlanRepository),
                )
                val dashboardCoroutineScope = rememberCoroutineScope()
                DashboardScreen(
                    viewModel = viewModel,
                    onOpenProfile = { navController.navigate(FitVietDestination.Profile.route) },
                    // Diary is the "Tiến độ" bottom-nav tab now, so switch tabs rather than push.
                    onOpenDiary = { navController.navigateToTab(FitVietDestination.Diary) },
                    // "Hit & Run" (Gate 63+) — goes straight to the live session; see
                    // DashboardScreen's own doc comment on this param for why it skips WorkoutPreview
                    // unconditionally.
                    onStartMonthlyPlanDay = { dayId ->
                        navController.navigate(FitVietDestination.Workout.createRoute(monthlyPlanDayId = dayId))
                    },
                    quickGenerateViewModel = dashboardQuickGenerateViewModel,
                    // Same await-the-write-before-navigating reasoning the retired QuickGenerateScreen
                    // call site used — a user-reported "tapping the button does nothing" bug once
                    // traced to this exact call silently swallowing whatever
                    // monthlyPlanRepository.generate() throws, so this logs and shows an error snackbar (with Retry) on failure
                    // rather than leaving the UI looking unresponsive with zero feedback.
                    onGenerateConfirmed = {
                        dashboardCoroutineScope.launchReportingErrors(messenger, "Dashboard", "monthlyPlanRepository.generate() failed") {
                            if (dashboardQuickGenerateViewModel.generate()) {
                                navController.navigate(FitVietDestination.Home.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }
                    },
                    onViewMonthlyPlan = { navController.navigate(FitVietDestination.MonthlyPlanDetail.route) },
                    // Redesign Gate 2c — Today card's "Chi tiết" link reuses the Regenerate UI's
                    // own day-detail screen rather than a new monthly-plan-aware preview.
                    onPreviewToday = { dayId -> navController.navigate(FitVietDestination.MonthlyPlanDayDetail.createRoute(dayId)) },
                    // W3 quick actions.
                    onQuickEmptyWorkout = { navController.navigate(FitVietDestination.WorkoutEmpty.route) },
                    onQuickBackdatedWorkout = { navController.navigate(FitVietDestination.WorkoutBackdated.route) },
                    // TODO(w3): `nutrition/quick-add` — the quick-add meal sheet; until then the Nutrition tab.
                    onQuickLogMeal = {
                        if (navController.hasRoute("nutrition/quick-add")) {
                            navController.navigate("nutrition/quick-add")
                        } else {
                            navController.navigateToTab(FitVietDestination.Nutrition)
                        }
                    },
                    // Weight lives with the body measurements on Profile: open it with the
                    // check-in sheet already up, so logging weight is one tap from Home.
                    onQuickUpdateWeight = { navController.navigate(FitVietDestination.ProfileMeasure.route) },
                    onOpenNutrition = { navController.navigateToTab(FitVietDestination.Nutrition) },
                    onOpenReminders = { navController.navigate(FitVietDestination.Reminders.route) },
                    onOpenExercise = { id -> navController.navigate(FitVietDestination.ExerciseDetail.createRoute(id)) },
                    onOpenMuscleGroup = { code -> navController.navigate(FitVietDestination.HandbookMuscleGroup.createRoute(code)) },
                    highlightCard = {
                        HomeHighlightCard(
                            repository = container.highlightsRepository,
                            onOpenRecap = { period -> navController.navigate(HighlightsRoutes.story(period)) },
                            onOpenAchievements = { navController.navigate(HighlightsRoutes.ACHIEVEMENTS) },
                        )
                    },
                )
                // W3-E: the one-time "Có gì mới" sheet after an app update.
                com.fitviet.app.ui.help.WhatsNewHost(navController)
            }
            composable(FitVietDestination.MonthlyPlanDetail.route) {
                val viewModel: MonthlyPlanDetailViewModel = viewModel(
                    factory = MonthlyPlanDetailViewModel.Factory(container.monthlyPlanRepository),
                )
                MonthlyPlanDetailScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onDayClick = { dayId -> navController.navigate(FitVietDestination.MonthlyPlanDayDetail.createRoute(dayId)) },
                )
            }
            composable(
                route = FitVietDestination.MonthlyPlanDayDetail.route,
                arguments = listOf(navArgument(FitVietDestination.MonthlyPlanDayDetail.ARG_DAY_ID) { type = NavType.LongType }),
            ) { backStackEntry ->
                val dayId = backStackEntry.arguments?.getLong(FitVietDestination.MonthlyPlanDayDetail.ARG_DAY_ID) ?: 0L
                val viewModel: MonthlyPlanDayDetailViewModel = viewModel(
                    factory = MonthlyPlanDayDetailViewModel.Factory(dayId, container.monthlyPlanRepository, container.exerciseRepository),
                )
                MonthlyPlanDayDetailScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(FitVietDestination.Programs.route) {
                val programsCoroutineScope = rememberCoroutineScope()
                val viewModel: ProgramsViewModel = viewModel(
                    factory = ProgramsViewModel.Factory(
                        container.programRepository,
                        container.monthlyPlanRepository,
                        container.exerciseRepository,
                        container.programPreferences,
                        container.databaseReady,
                    ),
                )
                // Redesign Gate 3c — GenerateSheet's own state holder, scoped to this route — a
                // separate instance from Dashboard's own, per-screen hosting (see GenerateSheet.kt's
                // own doc).
                val programsQuickGenerateViewModel: QuickGenerateViewModel = viewModel(
                    factory = QuickGenerateViewModel.Factory(container.onboardingRepository, container.monthlyPlanRepository),
                )
                ProgramsListScreen(
                    viewModel = viewModel,
                    // W2-I — a card opens the program's detail; starting happens there.
                    onOpenProgram = { id -> navController.navigate(FitVietDestination.ProgramDetail.createRoute(id)) },
                    onImportFile = { uri -> navController.openProgramImport(uri) },
                    onExerciseClick = { exercise ->
                        navController.navigate(FitVietDestination.ExerciseDetail.createRoute(exercise.id))
                    },
                    quickGenerateViewModel = programsQuickGenerateViewModel,
                    // Same await-the-write-before-navigating/error-snackbar pattern as Dashboard's
                    // own onGenerateConfirmed.
                    onGenerateConfirmed = {
                        programsCoroutineScope.launchReportingErrors(messenger, "Programs", "monthlyPlanRepository.generate() failed") {
                            if (programsQuickGenerateViewModel.generate()) {
                                navController.navigate(FitVietDestination.Home.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }
                    },
                    // Redesign Phase 3a — the plan progress/today card cluster's own nav targets.
                    onStartMonthlyPlanDay = { dayId ->
                        navController.navigate(FitVietDestination.Workout.createRoute(monthlyPlanDayId = dayId))
                    },
                    onOpenMonthlyPlanDay = { dayId ->
                        navController.navigate(FitVietDestination.MonthlyPlanDayDetail.createRoute(dayId))
                    },
                    onViewFullMonth = { navController.navigate(FitVietDestination.MonthlyPlanDetail.route) },
                    // Redesign Phase 3b — now the sole entry point: Handbook's own bottom-nav tab
                    // is gone (see BottomNavBar's own doc), so this is the only way in.
                    onOpenExerciseLibrary = { navController.navigate(FitVietDestination.Handbook.route) },
                )
            }
            // W2-I — program detail and program-file import preview.
            programRoutes(container, navController)
            composable(FitVietDestination.Diary.route) {
                val viewModel: DiaryViewModel = viewModel(
                    factory = DiaryViewModel.Factory(container.progressRepository, container.profileRepository),
                )
                DiaryScreen(
                    viewModel = viewModel,
                    onOpenCalendar = { navController.navigate(FitVietDestination.WorkoutCalendar.route) },
                    onOpenWeeklyRecap = { navController.navigate(FitVietDestination.DiaryWeeklyRecap.route) },
                    onOpenExercise = { id -> navController.navigate(FitVietDestination.ExerciseDetail.createRoute(id)) },
                    onOpenPhotos = { navController.navigate(FitVietDestination.ProgressPhotos.route) },
                    loadThumbnail = container.progressPhotoStore::loadThumbnail,
                    onStartWorkout = { navController.navigate(FitVietDestination.Workout.createRoute()) },
                    highlights = {
                        ProgressEntryStack {
                        ProgressHighlightsRow(
                            repository = container.highlightsRepository,
                            onOpenAchievements = { navController.navigate(HighlightsRoutes.ACHIEVEMENTS) },
                            onOpenRecaps = { navController.navigate(HighlightsRoutes.RECAPS) },
                        )
                        SkillsEntryCard(container.skillsRepository, onOpen = { navController.navigate(SkillsRoutes.SKILLS) })
                        }
                    },
                )
            }
            composable(FitVietDestination.ProgressPhotos.route) {
                val viewModel: ProgressPhotosViewModel = viewModel(
                    factory = ProgressPhotosViewModel.Factory(container.progressPhotoRepository, container.progressPhotoStore),
                )
                ProgressPhotosScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable(FitVietDestination.WorkoutCalendar.route) {
                val viewModel: WorkoutCalendarViewModel = viewModel(factory = WorkoutCalendarViewModel.Factory(container.diaryRepository))
                WorkoutCalendarScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable(FitVietDestination.DiaryWeeklyRecap.route) {
                // W2-C — the weekly recap is the same story as the monthly/yearly ones, for this week.
                WeeklyRecapStory(repository = container.highlightsRepository, onClose = { navController.popBackStack() })
            }
            composable(FitVietDestination.Profile.route) {
                val viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory(container.profileRepository))
                ProfileScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onEditProfile = { navController.navigate(FitVietDestination.ProfileEdit.route) },
                    onOpenSettings = { navController.navigate(FitVietDestination.Settings.route) },
                    onOpenHelp = { navController.navigate(com.fitviet.app.ui.help.HelpRoutes.CENTER) },
                )
            }
            composable(FitVietDestination.ProfileMeasure.route) {
                val viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory(container.profileRepository))
                // Once per visit (survives rotation): closing the sheet leaves the user on Profile.
                var sheetOpened by rememberSaveable { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    if (!sheetOpened) {
                        sheetOpened = true
                        viewModel.openUpdateSheet()
                    }
                }
                ProfileScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onEditProfile = { navController.navigate(FitVietDestination.ProfileEdit.route) },
                    onOpenSettings = { navController.navigate(FitVietDestination.Settings.route) },
                    onOpenHelp = { navController.navigate(com.fitviet.app.ui.help.HelpRoutes.CENTER) },
                )
            }
            composable(FitVietDestination.ProfileEdit.route) {
                val viewModel: ProfileEditViewModel = viewModel(factory = ProfileEditViewModel.Factory(container.profileRepository))
                ProfileEditScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable(FitVietDestination.Settings.route) {
                val viewModel: SettingsViewModel = viewModel(
                    factory = SettingsViewModel.Factory(
                        container.profileRepository,
                        container.settingsRepository,
                        container.remindersRepository,
                        container.backupManager,
                        container.dataExportManager,
                    ),
                )
                SettingsScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenProfileEdit = { navController.navigate(FitVietDestination.ProfileEdit.route) },
                    onResetComplete = {
                        // Explicit imperative nav back to onboarding — see SettingsViewModel's
                        // class doc for why the reactive onboardingCompleted check alone can't
                        // move an already-live NavController sitting deep in this back stack.
                        navController.navigate(FitVietDestination.Onboarding.route) {
                            popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onOpenReminders = { navController.navigate(FitVietDestination.Reminders.route) },
                    onOpenLegalPage = { route -> navController.navigate(route) },
                    healthConnectEnabled = container.healthConnectManager.enabled.collectAsStateWithLifecycle().value,
                    onOpenHealthConnect = { navController.navigate(FitVietDestination.HealthConnect.route) },
                    onOpenImport = { navController.navigate(FitVietDestination.DataImport.route) },
                    themeMode = container.themePreferences.mode.collectAsStateWithLifecycle().value,
                    onThemeModeChange = container.themePreferences::setMode,
                    crashReportsEnabled = container.crashReportPreferences.mode.collectAsStateWithLifecycle().value.catchesCrashes,
                    onCrashReportsChange = container.crashReportPreferences::setEnabled,
                )
            }
            composable(FitVietDestination.DataImport.route) {
                val viewModel: ImportViewModel = viewModel(factory = ImportViewModel.Factory(container.workoutImporter))
                ImportScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable(FitVietDestination.HealthConnect.route) {
                val context = LocalContext.current
                val viewModel: HealthConnectViewModel = viewModel(
                    factory = HealthConnectViewModel.Factory(
                        container.healthConnectManager,
                        context.packageName,
                        onWeightsImported = container.profileRepository::refreshNutritionTargets,
                    ),
                )
                HealthConnectScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenPrivacy = { navController.navigate(FitVietDestination.PrivacyPolicy.route) },
                )
            }
            composable(FitVietDestination.PrivacyPolicy.route) {
                PrivacyPolicyScreen(onBack = { navController.popBackStack() })
            }
            composable(FitVietDestination.About.route) {
                AboutScreen(onBack = { navController.popBackStack() })
            }
            composable(FitVietDestination.MedicalDisclaimer.route) {
                val acknowledged by container.legalPreferences.disclaimerAcknowledged.collectAsStateWithLifecycle()
                MedicalDisclaimerScreen(acknowledged = acknowledged, onBack = { navController.popBackStack() })
            }
            composable(FitVietDestination.Credits.route) {
                CreditsScreen(onBack = { navController.popBackStack() })
            }
            composable(FitVietDestination.Reminders.route) {
                val viewModel: RemindersViewModel = viewModel(factory = RemindersViewModel.Factory(container.remindersRepository))
                RemindersScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable(
                route = FitVietDestination.ExerciseDetail.route,
                arguments = listOf(navArgument(FitVietDestination.ExerciseDetail.ARG_EXERCISE_ID) { type = NavType.LongType }),
            ) { backStackEntry ->
                val exerciseId = backStackEntry.arguments?.getLong(FitVietDestination.ExerciseDetail.ARG_EXERCISE_ID) ?: 0L
                val viewModel: ExerciseDetailViewModel = viewModel(
                    factory = ExerciseDetailViewModel.Factory(
                        exerciseId,
                        container.exerciseRepository,
                        container.workoutRepository,
                        container.monthlyPlanRepository,
                    ),
                )
                ExerciseDetailScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    // W3 — "Bài thay thế": open the swap's own detail on top of this one.
                    onOpenExercise = { id -> navController.navigate(FitVietDestination.ExerciseDetail.createRoute(id)) },
                )
            }
            composable(
                route = FitVietDestination.WorkoutPreview.route,
                arguments = listOf(
                    navArgument(FitVietDestination.WorkoutPreview.ARG_PROGRAM_ID) { type = NavType.LongType },
                ),
            ) { backStackEntry ->
                val programId = backStackEntry.arguments?.getLong(FitVietDestination.WorkoutPreview.ARG_PROGRAM_ID) ?: 0L
                val viewModel: WorkoutPreviewViewModel = viewModel(
                    factory = WorkoutPreviewViewModel.Factory(
                        programId,
                        container.programRepository,
                        container.exerciseRepository,
                        container.workoutRepository,
                        container.databaseReady,
                    ),
                )
                WorkoutPreviewScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    // Gate E4 — lets a user tap into an exercise's "cách tập" (how-to) detail
                    // straight from the preview, instead of it being a dead-end.
                    onExerciseClick = { exerciseId -> navController.navigate(FitVietDestination.ExerciseDetail.createRoute(exerciseId)) },
                )
            }
            composable(
                route = FitVietDestination.Workout.route,
                arguments = listOf(
                    navArgument(FitVietDestination.Workout.ARG_MONTHLY_PLAN_DAY_ID) { type = NavType.LongType; defaultValue = -1L },
                    navArgument(FitVietDestination.Workout.ARG_MODE) { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument(FitVietDestination.Workout.ARG_TEMPLATE_ID) { type = NavType.LongType; defaultValue = -1L },
                ),
            ) { backStackEntry ->
                val monthlyPlanDayId = backStackEntry.arguments?.getLong(FitVietDestination.Workout.ARG_MONTHLY_PLAN_DAY_ID)?.takeIf { it != -1L }
                val workoutLaunch = WorkoutLaunch(
                    mode = WorkoutLaunchMode.fromRouteArg(backStackEntry.arguments?.getString(FitVietDestination.Workout.ARG_MODE)),
                    templateId = backStackEntry.arguments?.getLong(FitVietDestination.Workout.ARG_TEMPLATE_ID)?.takeIf { it != -1L },
                )
                WorkoutDestination(container, navController, monthlyPlanDayId, workoutLaunch)
            }
            // W3 quick actions from Home (P1-3).
            composable(FitVietDestination.WorkoutEmpty.route) {
                WorkoutDestination(container, navController, null, WorkoutLaunch(WorkoutLaunchMode.FREE))
            }
            composable(FitVietDestination.WorkoutBackdated.route) {
                WorkoutDestination(container, navController, null, WorkoutLaunch(WorkoutLaunchMode.BACKDATED))
            }
            composable(FitVietDestination.Nutrition.route) {
                val viewModel: NutritionViewModel = viewModel(
                    factory = NutritionViewModel.Factory(container.nutritionRepository, container.profileRepository),
                )
                NutritionScreen(
                    viewModel = viewModel,
                    onOpenLibrary = { navController.navigate(FitVietDestination.NutritionLibrary.route) },
                )
            }
            composable(FitVietDestination.NutritionLibrary.route) {
                val viewModel: NutritionLibraryViewModel = viewModel(
                    factory = NutritionLibraryViewModel.Factory(
                        container.recipeRepository,
                        container.mealPlanRepository,
                        container.database.settingsDao(),
                        container.nutritionRepository,
                        container.database.measurementDao(),
                    ),
                )
                NutritionLibraryScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenRecipe = { recipeId -> navController.navigate(FitVietDestination.NutritionRecipeDetail.createRoute(recipeId)) },
                    onOpenPlan = { navController.navigate(FitVietDestination.NutritionPlan.route) },
                    onPlanGenerated = {
                        navController.navigate(FitVietDestination.NutritionPlan.route) {
                            popUpTo(FitVietDestination.Nutrition.route)
                        }
                    },
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@composable,
                )
            }
            composable(
                route = FitVietDestination.NutritionRecipeDetail.route,
                arguments = listOf(navArgument(FitVietDestination.NutritionRecipeDetail.ARG_RECIPE_ID) { type = NavType.LongType }),
            ) { backStackEntry ->
                val recipeId = backStackEntry.arguments?.getLong(FitVietDestination.NutritionRecipeDetail.ARG_RECIPE_ID) ?: 0L
                val viewModel: RecipeDetailViewModel = viewModel(
                    factory = RecipeDetailViewModel.Factory(recipeId, container.recipeRepository, container.nutritionRepository),
                )
                RecipeDetailScreen(
                    viewModel = viewModel,
                    recipeId = recipeId,
                    onBack = { navController.popBackStack() },
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@composable,
                )
            }
            composable(FitVietDestination.NutritionPlan.route) {
                val viewModel: PlanViewModel = viewModel(
                    factory = PlanViewModel.Factory(container.mealPlanRepository, container.recipeRepository),
                )
                PlanScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenCalendar = { navController.navigate(FitVietDestination.NutritionPlanCalendar.route) },
                )
            }
            composable(FitVietDestination.NutritionPlanCalendar.route) {
                val viewModel: CalendarViewModel = viewModel(factory = CalendarViewModel.Factory(container.mealPlanRepository))
                CalendarScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            // Hidden: nothing in the UI navigates here (the feed is local-only with no real backend).
            // Kept registered so the feature can return without re-plumbing.
            composable(FitVietDestination.Community.route) {
                val viewModel: CommunityViewModel = viewModel(factory = CommunityViewModel.Factory(container.communityRepository))
                CommunityScreen(viewModel = viewModel)
            }
            composable(FitVietDestination.Handbook.route) {
                val viewModel: HandbookViewModel = viewModel(factory = HandbookViewModel.Factory(container.handbookRepository))
                HandbookScreen(
                    viewModel = viewModel,
                    // Redesign Phase 3b — Handbook is now a drill-in (see HandbookScreen's own
                    // `onBack` doc), reached only via the Kế hoạch tab, so there's always a real
                    // back-stack entry to pop.
                    onBack = { navController.popBackStack() },
                    onMuscleGroupClick = { group ->
                        navController.navigate(FitVietDestination.HandbookMuscleGroup.createRoute(group.name))
                    },
                    onFoodCategoryClick = { category ->
                        navController.navigate(FitVietDestination.HandbookFoodCategory.createRoute(category))
                    },
                    onExerciseClick = { exercise ->
                        navController.navigate(FitVietDestination.ExerciseDetail.createRoute(exercise.id))
                    },
                    onCreateCustomExercise = { navController.navigate(FitVietDestination.CustomExerciseNew.route) },
                )
            }
            composable(FitVietDestination.CustomExerciseNew.route) {
                val viewModel: CustomExerciseViewModel = viewModel(factory = CustomExerciseViewModel.Factory(container.exerciseRepository))
                CustomExerciseScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    // Replace the form with the new exercise's detail, so Back returns to the library.
                    onSaved = { exerciseId ->
                        navController.navigate(FitVietDestination.ExerciseDetail.createRoute(exerciseId)) {
                            popUpTo(FitVietDestination.CustomExerciseNew.route) { inclusive = true }
                        }
                    },
                )
            }
            composable(
                route = FitVietDestination.HandbookMuscleGroup.route,
                arguments = listOf(navArgument(FitVietDestination.HandbookMuscleGroup.ARG_MUSCLE_GROUP_CODE) { type = NavType.StringType }),
            ) { backStackEntry ->
                val code = backStackEntry.arguments?.getString(FitVietDestination.HandbookMuscleGroup.ARG_MUSCLE_GROUP_CODE).orEmpty()
                val group = MuscleGroup.entries.find { it.name == code } ?: MuscleGroup.CHEST
                val viewModel: HandbookMuscleGroupViewModel = viewModel(
                    factory = HandbookMuscleGroupViewModel.Factory(group, container.handbookRepository),
                )
                HandbookMuscleGroupScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onExerciseClick = { exercise ->
                        navController.navigate(FitVietDestination.ExerciseDetail.createRoute(exercise.id))
                    },
                )
            }
            composable(
                route = FitVietDestination.HandbookFoodCategory.route,
                arguments = listOf(navArgument(FitVietDestination.HandbookFoodCategory.ARG_CATEGORY) { type = NavType.StringType }),
            ) { backStackEntry ->
                // createRoute() Uri.encode()s the category (it's a free-text string that can contain
                // spaces/diacritics, e.g. "Cá & hải sản") — Navigation Compose's own route-matching
                // already applies Uri.decode() to path arguments before they reach this Bundle, so
                // no further decoding is needed here.
                val category = backStackEntry.arguments?.getString(FitVietDestination.HandbookFoodCategory.ARG_CATEGORY).orEmpty()
                val viewModel: HandbookFoodCategoryViewModel = viewModel(
                    factory = HandbookFoodCategoryViewModel.Factory(category, container.handbookRepository),
                )
                HandbookFoodCategoryScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                )
            }
            // W2-A: landing route for home-screen widget taps (deep link fitviet://widget/open).
            com.fitviet.app.widget.WidgetLinks.register(this, navController)
            // W3-H: landing route for app shortcuts and reminder actions (deep link fitviet://quick/open).
            com.fitviet.app.shortcuts.ShortcutLinks.register(this, navController)
            // W3-E: help center, article, topic and changelog screens.
            com.fitviet.app.ui.help.HelpGraph.register(this, navController)
            }
        }
    }
}

/** W3 — true when [route] is registered in the graph (lets Home's quick actions adopt a route the
 * moment another workstream adds it, without a code change here). */
private fun NavHostController.hasRoute(route: String): Boolean =
    graph.findNode(route) != null

/** Bottom-nav tab switch: one saved back stack per tab, rooted at the graph's start destination. */
private fun NavHostController.navigateToTab(destination: FitVietDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * Launches [block]; if it throws, logs the exception under [tag] and shows a friendly, localized
 * error snackbar with a Retry that runs [block] again. The raw exception message is never shown to
 * the user (P1-11).
 */
private fun CoroutineScope.launchReportingErrors(
    messenger: HrMessenger,
    tag: String,
    logMessage: String,
    block: suspend () -> Unit,
) {
    launch {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(tag, logMessage, e)
            messenger.showError(R.string.quick_generate_error, onRetry = { launchReportingErrors(messenger, tag, logMessage, block) })
        }
    }
}

/** The live workout screen, shared by the `workout?…` route and the W3 quick-action routes
 * (`workout/empty`, `workout/backdated`). */
@Composable
private fun WorkoutDestination(
    container: AppContainer,
    navController: NavHostController,
    monthlyPlanDayId: Long?,
    workoutLaunch: WorkoutLaunch,
) {
    val workoutLabels = WorkoutLabels(
        freeSession = stringResource(R.string.wp_free_session_label),
        backdatedSession = stringResource(R.string.wp_backdated_session_label),
    )
    val viewModel: WorkoutViewModel = viewModel(
        factory = WorkoutViewModel.Factory(
            exerciseRepository = container.exerciseRepository,
            workoutRepository = container.workoutRepository,
            communityRepository = container.communityRepository,
            monthlyPlanRepository = container.monthlyPlanRepository,
            databaseReady = container.databaseReady,
            monthlyPlanDayId = monthlyPlanDayId,
            defaultRestSeconds = { container.profileRepository.getSettings().restSeconds },
            useAscendingSets = { container.profileRepository.getSettings().ascendingSets },
            restTimerAlarm = container.restTimerAlarm,
            launch = workoutLaunch,
            labels = workoutLabels,
            liveSink = container.workoutLiveSink,
        ),
    )
    WorkoutScreen(
        viewModel = viewModel,
        workoutPreferences = container.workoutPreferences,
        // A plain popBackStack(Home.route) rather than the navigate()+popUpTo+
        // launchSingleTop+restoreState dance used by BottomNavBar's tab switches:
        // Home is always already sitting lower in the back stack by the time a
        // session reaches SessionFinished (reached either directly from the FAB, or
        // via Programs' onGenerateFromProgram, which explicitly navigates through
        // Home on its way here — see that call site above), so this only needs to pop
        // back down to it, not re-navigate to a possibly-saved instance of it.
        // Confirmed via manual testing that the popUpTo/restoreState combo
        // silently failed to navigate here even though the identical pattern works
        // for BottomNavBar; a direct popBackStack is what the system Back button
        // already does successfully from this same screen.
        onFinishToHome = {
            val popped = navController.popBackStack(FitVietDestination.Home.route, inclusive = false)
            if (!popped) {
                // Home wasn't found in the back stack (shouldn't happen — it's the
                // graph's own start destination — but fall back rather than strand
                // the user on this screen).
                navController.navigate(FitVietDestination.Home.route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        },
        // Redesign Gate 1c — the no-arg entry point's "no active plan" outcome. Pops
        // this dead-end Workout screen off the back stack (there's no session to return
        // to), landing on Home. Redesign Gate 3c — used to push the (now-retired)
        // full-screen Quick Generate on top of Home automatically; the generate flow is
        // a per-screen sheet now (see GenerateSheet.kt's own doc on why there's no single
        // shared host to push into from here), so this deliberately stops at Home and
        // lets its own empty-state CTA be the affordance — one extra tap on a dead-end
        // error path, not a stranded user (Home's EmptyPlanCard is always right there).
        onNoPlan = {
            navController.popBackStack(FitVietDestination.Home.route, inclusive = false)
        },
    )
}
