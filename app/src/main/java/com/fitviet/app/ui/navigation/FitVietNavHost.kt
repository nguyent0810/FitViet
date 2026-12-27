package com.fitviet.app.ui.navigation

import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.LocalHrSharedTransitionScope
import com.fitviet.app.ui.common.ProvideNavAnimatedScope
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.theme.Motion
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.fitviet.app.ui.nutrition.foods.FoodGroupScreen
import com.fitviet.app.ui.nutrition.foods.FoodGroupViewModel
import com.fitviet.app.ui.nutrition.foods.FoodLibraryScreen
import com.fitviet.app.ui.nutrition.foods.FoodLibraryViewModel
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
import kotlinx.coroutines.flow.first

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
    // W3-A — the live workout notification reopens the workout screen, also after process death
    // (the interrupted plan session resumes from Room, exactly like Home's "Tiếp tục buổi tập").
    val liveWorkoutScope = androidx.compose.runtime.rememberCoroutineScope()
    com.fitviet.app.ui.workout.LiveWorkoutIntentEffect(onOpenRequest = {
        liveWorkoutScope.launch {
            val resumable = container.workoutRepository.observeResumableSession(System.currentTimeMillis()).first()
            val route = navController.currentDestination?.route
            com.fitviet.app.ui.workout.LiveWorkoutIntent.planDayToOpen(
                currentRoute = route,
                isOnboarding = route == FitVietDestination.Onboarding.route,
                resumablePlanDayId = resumable?.monthlyPlanDayId,
            )?.let { dayId -> navController.navigate(FitVietDestination.Workout.createRoute(monthlyPlanDayId = dayId)) }
        }
    })

    val windowLayout = LocalWindowLayout.current
    // W3-I — the rail stays put while drilling into a screen (moving content sideways on every push
    // would be jarring); only full-screen tasks (live workout, recap stories) and onboarding hide it.
    val showRail = windowLayout.navStyle == NavStyle.Rail && currentRoute != null &&
        !NavMotion.isModal(currentRoute) && currentRoute != FitVietDestination.Onboarding.route
    val showBottomBar = windowLayout.navStyle == NavStyle.BottomBar && currentRoute in BOTTOM_NAV_ROUTES
    // Two panes need the full width; every other screen is capped and centred (W3-I).
    val contentMaxWidth = if (windowLayout.listDetail && currentRoute == FitVietDestination.Handbook.route) {
        Dp.Unspecified
    } else {
        windowLayout.contentMaxWidth
    }
    val reducedMotion = rememberReducedMotion()

    Scaffold(
        // P1-14: expose Compose testTags as resource ids so Maestro (.maestro/) can select them.
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        // P1-11: app-wide messages (LocalHrMessenger) appear above the bottom navigation.
        snackbarHost = { HrSnackbarHost() },
        bottomBar = {
            if (showBottomBar) {
                BottomNavBar(
                    currentRoute = currentRoute,
                    onNavigate = { destination -> navController.navigateToTab(destination) },
                    onFabClick = { navController.navigate(FitVietDestination.Workout.createRoute()) },
                )
            }
        },
    ) { innerPadding ->
        Row(modifier = Modifier.padding(innerPadding).fillMaxSize().background(HrColors.Bg)) {
        if (showRail) {
            NavRail(
                currentRoute = currentRoute,
                onNavigate = { destination -> navController.navigateToTab(destination) },
                onFabClick = { navController.navigate(FitVietDestination.Workout.createRoute()) },
            )
        }
        Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
        // W2-E — every transition says where it comes from and goes to (NavMotion): tabs fade
        // through, drilling in/out slides on the X axis (the predictive-back gesture scrubs the pop
        // half), full-screen tasks rise from the bottom; all of it is a cut under reduced motion.
        // The SharedTransitionLayout serves the recipe title and exercise media shared elements
        // (LocalHrSharedTransitionScope lets a screen opt in with one modifier).
        SharedTransitionLayout {
            CompositionLocalProvider(LocalHrSharedTransitionScope provides this) {
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier.widthIn(max = contentMaxWidth).fillMaxSize(),
                enterTransition = { navEnter(reducedMotion, pop = false) },
                exitTransition = { navExit(reducedMotion, pop = false) },
                popEnterTransition = { navEnter(reducedMotion, pop = true) },
                popExitTransition = { navExit(reducedMotion, pop = true) },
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
                    // W2-J: the Nutrition tab opens with the quick-add sheet already up (one-shot request).
                    onQuickLogMeal = { navController.navigate(com.fitviet.app.ui.nutrition.NutritionQuickAddRequest.ROUTE) },
                    // r2-craft-rest: the weight check-in sheet opens on Home and saving stays on Home
                    // (snackbar with "Xem" to Profile) instead of landing on Profile.
                    onQuickUpdateWeight = com.fitviet.app.ui.dashboard.homeWeightCheckIn(
                        repository = container.profileRepository,
                        onOpenProfile = { navController.navigate(FitVietDestination.Profile.route) },
                    ),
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
                // r2-craft-rest: program card → detail hero container transform.
                ProvideNavAnimatedScope(this) {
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
                ProvideNavAnimatedScope(this) {
                    ExerciseDetailScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        // W3 — "Bài thay thế": open the swap's own detail on top of this one.
                        onOpenExercise = { id -> navController.navigate(FitVietDestination.ExerciseDetail.createRoute(id)) },
                        // W3-A — custom exercises can be edited (and deleted from the edit form).
                        onEditCustom = { id -> navController.navigate(FitVietDestination.CustomExerciseEdit.createRoute(id)) },
                        // R2 — a variant chip replaces this detail instead of stacking another one.
                        onSwitchVariant = { id ->
                            navController.navigate(FitVietDestination.ExerciseDetail.createRoute(id)) {
                                popUpTo(FitVietDestination.ExerciseDetail.route) { inclusive = true }
                            }
                        },
                    )
                }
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
                    onOpenFoods = { navController.navigate(FitVietDestination.NutritionFoodLibrary.route) },
                )
            }
            // r2-browse-groups — the food library by group, and one group.
            composable(FitVietDestination.NutritionFoodLibrary.route) {
                val viewModel: FoodLibraryViewModel = viewModel(factory = FoodLibraryViewModel.Factory(container.nutritionRepository))
                ProvideNavAnimatedScope(this) {
                    FoodLibraryScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenGroup = { category -> navController.navigate(FitVietDestination.NutritionFoodGroup.createRoute(category)) },
                    )
                }
            }
            composable(
                route = FitVietDestination.NutritionFoodGroup.route,
                arguments = listOf(navArgument(FitVietDestination.NutritionFoodGroup.ARG_CATEGORY) { type = NavType.StringType }),
            ) { backStackEntry ->
                // Navigation has already Uri.decode()d the path argument.
                val category = backStackEntry.arguments?.getString(FitVietDestination.NutritionFoodGroup.ARG_CATEGORY).orEmpty()
                val viewModel: FoodGroupViewModel = viewModel(factory = FoodGroupViewModel.Factory(category, container.nutritionRepository))
                ProvideNavAnimatedScope(this) {
                    FoodGroupScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                }
            }
            composable(FitVietDestination.NutritionLibrary.route) {
                val viewModel: NutritionLibraryViewModel = viewModel(
                    factory = NutritionLibraryViewModel.Factory(
                        container.recipeRepository,
                        container.mealPlanRepository,
                        container.database.settingsDao(),
                        container.nutritionRepository,
                        container.database.measurementDao(),
                        container.profileRepository::isWeightGainGoal,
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
            composable(FitVietDestination.Handbook.route) { handbookEntry ->
                val viewModel: HandbookViewModel = viewModel(factory = HandbookViewModel.Factory(container.handbookRepository))
                // W3-I — on wide windows the library shows the picked exercise beside the list.
                var selectedExerciseId by rememberSaveable { mutableStateOf<Long?>(null) }
                val twoPane = windowLayout.listDetail
                // W3-D — "Sửa" on a custom exercise in the detail pane opens the edit form; it reports
                // back here (CustomExerciseEditResult) so the pane re-reads the edited exercise, or
                // closes when the exercise was deleted.
                var paneVersion by rememberSaveable { mutableIntStateOf(0) }
                val editResults = handbookEntry.savedStateHandle
                val savedId by editResults.getStateFlow<Long?>(CustomExerciseEditResult.SAVED, null).collectAsStateWithLifecycle()
                val deletedId by editResults.getStateFlow<Long?>(CustomExerciseEditResult.DELETED, null).collectAsStateWithLifecycle()
                LaunchedEffect(savedId) {
                    val id = savedId ?: return@LaunchedEffect
                    selectedExerciseId = id
                    paneVersion++
                    editResults[CustomExerciseEditResult.SAVED] = null
                }
                LaunchedEffect(deletedId) {
                    val id = deletedId ?: return@LaunchedEffect
                    if (selectedExerciseId == id) selectedExerciseId = null
                    editResults[CustomExerciseEditResult.DELETED] = null
                }
                // Window got narrow (rotation, fold closed) with an exercise open: keep showing it,
                // as a normal detail screen.
                LaunchedEffect(twoPane) {
                    val openId = selectedExerciseId
                    if (!twoPane && openId != null) {
                        selectedExerciseId = null
                        navController.navigate(FitVietDestination.ExerciseDetail.createRoute(openId))
                    }
                }
                val list: @Composable () -> Unit = {
                    HandbookScreen(
                        viewModel = viewModel,
                        // Redesign Phase 3b — Handbook is now a drill-in (see HandbookScreen's own
                        // `onBack` doc), reached only via the Kế hoạch tab, so there's always a real
                        // back-stack entry to pop.
                        onBack = { navController.popBackStack() },
                        onMuscleGroupClick = { group ->
                            navController.navigate(FitVietDestination.HandbookMuscleGroup.createRoute(group.name))
                        },
                        onExerciseClick = { exercise ->
                            if (twoPane) {
                                selectedExerciseId = exercise.id
                            } else {
                                navController.navigate(FitVietDestination.ExerciseDetail.createRoute(exercise.id))
                            }
                        },
                        onCreateCustomExercise = { navController.navigate(FitVietDestination.CustomExerciseNew.route) },
                    )
                }
                if (twoPane) {
                    ListDetailPanes(
                        list = list,
                        selectedId = selectedExerciseId,
                        detail = { id ->
                            ExerciseDetailPane(
                                container = container,
                                exerciseId = id,
                                version = paneVersion,
                                onClose = { selectedExerciseId = null },
                                onOpenExercise = { other -> selectedExerciseId = other },
                                onEditCustom = { other -> navController.navigate(FitVietDestination.CustomExerciseEdit.createRoute(other)) },
                            )
                        },
                        emptyDetailText = stringResource(R.string.two_pane_pick_exercise),
                    )
                } else {
                    ProvideNavAnimatedScope(this) { list() }
                }
            }
            composable(FitVietDestination.CustomExerciseNew.route) {
                val viewModel: CustomExerciseViewModel = viewModel(factory = CustomExerciseViewModel.Factory(container.exerciseRepository))
                CustomExerciseScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    // Replace the form with the new exercise's detail, so Back returns to the library.
                    // W3-D — the two-pane library shows it in its detail pane instead.
                    onSaved = { exerciseId ->
                        if (windowLayout.listDetail && navController.previousBackStackEntry?.destination?.route == FitVietDestination.Handbook.route) {
                            navController.previousBackStackEntry?.savedStateHandle?.set(CustomExerciseEditResult.SAVED, exerciseId)
                            navController.popBackStack()
                        } else {
                            navController.navigate(FitVietDestination.ExerciseDetail.createRoute(exerciseId)) {
                                popUpTo(FitVietDestination.CustomExerciseNew.route) { inclusive = true }
                            }
                        }
                    },
                )
            }
            // W3-A — edit/delete a custom exercise. Saving reopens a fresh detail (its ViewModel reads the
            // exercise once); deleting leaves the detail too, back to wherever it was opened from.
            composable(
                route = FitVietDestination.CustomExerciseEdit.route,
                arguments = listOf(navArgument(FitVietDestination.CustomExerciseEdit.ARG_EXERCISE_ID) { type = NavType.LongType }),
            ) { backStackEntry ->
                val exerciseId = backStackEntry.arguments?.getLong(FitVietDestination.CustomExerciseEdit.ARG_EXERCISE_ID) ?: 0L
                val viewModel: CustomExerciseViewModel = viewModel(
                    factory = CustomExerciseViewModel.Factory(container.exerciseRepository, exerciseId) { id -> container.exerciseRepository.getById(id) },
                )
                // W3-D — opened from the two-pane library: report back to it instead of stacking a
                // detail screen on top (the pane shows the detail).
                val fromLibraryPane = windowLayout.listDetail && navController.previousBackStackEntry?.destination?.route == FitVietDestination.Handbook.route
                CustomExerciseScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onSaved = { id ->
                        if (fromLibraryPane) {
                            navController.previousBackStackEntry?.savedStateHandle?.set(CustomExerciseEditResult.SAVED, id)
                            navController.popBackStack()
                        } else {
                            navController.navigate(FitVietDestination.ExerciseDetail.createRoute(id)) {
                                popUpTo(FitVietDestination.ExerciseDetail.route) { inclusive = true }
                            }
                        }
                    },
                    onDeleted = {
                        if (fromLibraryPane) {
                            navController.previousBackStackEntry?.savedStateHandle?.set(CustomExerciseEditResult.DELETED, exerciseId)
                            navController.popBackStack()
                        } else if (!navController.popBackStack(FitVietDestination.ExerciseDetail.route, inclusive = true)) {
                            navController.popBackStack()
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
                ProvideNavAnimatedScope(this) {
                    HandbookMuscleGroupScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onExerciseClick = { exercise ->
                            navController.navigate(FitVietDestination.ExerciseDetail.createRoute(exercise.id))
                        },
                    )
                }
            }
            // W2-A: landing route for home-screen widget taps (deep link fitviet://widget/open).
            com.fitviet.app.widget.WidgetLinks.register(this, navController)
            // W3-H: landing route for app shortcuts and reminder actions (deep link fitviet://quick/open).
            com.fitviet.app.shortcuts.ShortcutLinks.register(this, navController)
            // W2-J: "Ghi bữa ăn" from Home, shortcuts and widgets opens Nutrition with quick-add up.
            com.fitviet.app.ui.nutrition.NutritionQuickAddRequest.register(this, navController)
            // W3-E: help center, article, topic and changelog screens.
            com.fitviet.app.ui.help.HelpGraph.register(this, navController)
            }
            }
        }
        }
        }
    }
}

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

/**
 * W3-I — list and detail side by side (exercise library on wide windows). The list keeps a readable
 * width; the detail takes the rest, capped like any single-column screen. With nothing picked yet the
 * detail pane says what to do instead of sitting blank.
 */
@Composable
private fun ListDetailPanes(
    list: @Composable () -> Unit,
    selectedId: Long?,
    detail: @Composable (Long) -> Unit,
    emptyDetailText: String,
) {
    Row(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(0.42f).fillMaxHeight()) { list() }
        Box(modifier = Modifier.fillMaxHeight().width(1.dp).background(HrColors.Border))
        Box(modifier = Modifier.weight(0.58f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
            Box(modifier = Modifier.widthIn(max = WindowLayout.ContentMaxWidth).fillMaxSize()) {
                // No animated scope here: both panes are on screen at once, so a shared element
                // would have two live copies. A plain crossfade between picks instead.
                ProvideNavAnimatedScope(null) {
                    AnimatedContent(
                        targetState = selectedId,
                        transitionSpec = {
                            fadeIn(Motion.tweenOrSnap(Motion.Duration.Medium1, Motion.Easing.EmphasizedDecelerate)) togetherWith
                                fadeOut(Motion.tweenOrSnap(Motion.Duration.Short2))
                        },
                        label = "listDetail",
                    ) { id ->
                        if (id != null) {
                            detail(id)
                        } else {
                            HrEmptyState(title = emptyDetailText, modifier = Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
    }
}

/** The exercise detail inside the library's detail pane; one ViewModel per exercise id. */
@Composable
private fun ExerciseDetailPane(
    container: AppContainer,
    exerciseId: Long,
    /** Bumped after the exercise was edited, so a fresh ViewModel re-reads it. */
    version: Int,
    onClose: () -> Unit,
    onOpenExercise: (Long) -> Unit,
    onEditCustom: (Long) -> Unit,
) {
    val viewModel: ExerciseDetailViewModel = viewModel(
        key = "exercise-detail-pane-$exerciseId-v$version",
        factory = ExerciseDetailViewModel.Factory(
            exerciseId,
            container.exerciseRepository,
            container.workoutRepository,
            container.monthlyPlanRepository,
        ),
    )
    ExerciseDetailScreen(viewModel = viewModel, onBack = onClose, onOpenExercise = onOpenExercise, onEditCustom = onEditCustom)
}

/** W3-D — savedStateHandle keys the custom-exercise edit form sets on the two-pane library. */
private object CustomExerciseEditResult {
    const val SAVED = "custom_exercise_saved"
    const val DELETED = "custom_exercise_deleted"
}
