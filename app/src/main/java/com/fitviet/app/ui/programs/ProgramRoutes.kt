package com.fitviet.app.ui.programs

import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.fitviet.app.R
import com.fitviet.app.data.AppContainer
import com.fitviet.app.data.repository.ImportProgramResult
import com.fitviet.app.domain.ProgramPresets
import com.fitviet.app.ui.common.ProvideNavAnimatedScope
import com.fitviet.app.ui.common.HrMessageKind
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.ui.navigation.FitVietDestination
import com.fitviet.app.util.readProgramFile
import com.fitviet.app.util.saveProgramForSharing
import com.fitviet.app.util.shareProgramIntent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "Programs"

/**
 * W2-I — the program detail and file-import routes, registered from FitVietNavHost with one call so
 * the hot nav file only gains a line.
 */
fun NavGraphBuilder.programRoutes(container: AppContainer, navController: NavHostController) {
    composable(
        route = FitVietDestination.ProgramDetail.route,
        arguments = listOf(navArgument(FitVietDestination.ProgramDetail.ARG_PROGRAM_ID) { type = NavType.LongType }),
    ) { backStackEntry ->
        val programId = backStackEntry.arguments?.getLong(FitVietDestination.ProgramDetail.ARG_PROGRAM_ID) ?: 0L
        val viewModel: ProgramDetailViewModel = viewModel(
            factory = ProgramDetailViewModel.Factory(
                programId,
                container.programRepository,
                container.monthlyPlanRepository,
                container.onboardingRepository,
                container.exerciseRepository,
                container.programPreferences,
                container.databaseReady,
            ),
        )
        val scope = rememberCoroutineScope()
        val messenger = LocalHrMessenger.current
        val context = LocalContext.current
        val resources = LocalResources.current
        // r2-craft-rest: the program card → detail hero container transform needs this scope.
        ProvideNavAnimatedScope(this) {
            ProgramDetailScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onStart = { trainNow ->
                    scope.launch {
                        val started = try {
                            viewModel.start()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.e(TAG, "start() failed", e)
                            messenger.showError(R.string.w2i_start_failed)
                            false
                        }
                        if (!started) return@launch
                        navController.navigate(FitVietDestination.Home.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                        if (trainNow) {
                            navController.navigate(FitVietDestination.Workout.createRoute())
                        } else {
                            messenger.show(R.string.w2i_start_done, kind = HrMessageKind.Success)
                        }
                    }
                },
                onOpenMonthlyPlan = { navController.navigate(FitVietDestination.MonthlyPlanDetail.route) },
                onSampleSession = { navController.navigate(FitVietDestination.WorkoutPreview.createRoute(programId)) },
                onShare = { program ->
                    scope.launch {
                        val title = resources.programTitle(program)
                        val json = viewModel.exportJson()
                        val uri = json?.let { withContext(Dispatchers.IO) { runCatching { saveProgramForSharing(context, title, it) }.getOrNull() } }
                        if (uri == null) {
                            messenger.showError(R.string.programs_export_failed)
                        } else {
                            context.startActivity(shareProgramIntent(uri, title, resources.getString(R.string.programs_export_chooser_title)))
                        }
                    }
                },
            )
        }
    }

    composable(
        route = FitVietDestination.ProgramImport.route,
        arguments = listOf(navArgument(FitVietDestination.ProgramImport.ARG_URI) { type = NavType.StringType; nullable = true; defaultValue = null }),
    ) { backStackEntry ->
        val uri = backStackEntry.arguments?.getString(FitVietDestination.ProgramImport.ARG_URI)?.let(Uri::parse)
        val appContext = LocalContext.current.applicationContext
        val viewModel: ProgramImportViewModel = viewModel(
            factory = ProgramImportViewModel.Factory(
                readFile = { readProgramFile { uri?.let { appContext.contentResolver.openInputStream(it) } } },
                programRepository = container.programRepository,
                exerciseRepository = container.exerciseRepository,
                databaseReady = container.databaseReady,
            ),
        )
        val scope = rememberCoroutineScope()
        val messenger = LocalHrMessenger.current
        val resources = LocalResources.current
        val openProgramReplacingImport: (Long) -> Unit = { id ->
            navController.navigate(FitVietDestination.ProgramDetail.createRoute(id)) {
                popUpTo(FitVietDestination.ProgramImport.route) { inclusive = true }
            }
        }
        val pickOther = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { picked ->
            if (picked != null) {
                navController.navigate(FitVietDestination.ProgramImport.createRoute(picked)) {
                    popUpTo(FitVietDestination.ProgramImport.route) { inclusive = true }
                }
            }
        }
        ProgramImportScreen(
            viewModel = viewModel,
            onBack = { navController.popBackStack() },
            onImport = { asCopy ->
                scope.launch {
                    val preset = (viewModel.uiState.value as? ProgramImportUiState.Ready)?.data?.presetKey?.let(ProgramPresets::forKey)
                    when (val result = viewModel.import(asCopy)) {
                        is ImportProgramResult.Success -> {
                            // A built-in program's copy shows its localized name, not the storage title.
                            val title = preset?.takeIf { !asCopy }?.let { resources.programTitle(it.toEntity()) } ?: result.titleVi
                            if (result.skippedExerciseNames.isEmpty()) {
                                messenger.show(R.string.w2i_import_done, title, kind = HrMessageKind.Success)
                            } else {
                                messenger.show(R.string.w2i_import_done_skipped, title, result.skippedExerciseNames.size, kind = HrMessageKind.Success)
                            }
                            openProgramReplacingImport(result.programId)
                        }
                        ImportProgramResult.InvalidFormat, ImportProgramResult.Failed -> messenger.showError(R.string.w2i_import_failed)
                        null -> Unit
                    }
                }
            },
            onOpenExisting = openProgramReplacingImport,
            onPickOther = { pickOther.launch("*/*") },
        )
    }
}

/** W2-I — routes a program file from another app to the import preview. */
fun NavHostController.openProgramImport(uri: Uri) {
    navigate(FitVietDestination.ProgramImport.createRoute(uri)) { launchSingleTop = true }
}
