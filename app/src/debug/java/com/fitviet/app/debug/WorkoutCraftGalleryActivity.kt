package com.fitviet.app.debug

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fitviet.app.FitVietApp
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.domain.CustomExerciseInput
import com.fitviet.app.domain.MovementType
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.domain.SetType
import com.fitviet.app.ui.common.HrFeedbackProvider
import com.fitviet.app.ui.exercise.CustomExerciseScreen
import com.fitviet.app.ui.exercise.CustomExerciseViewModel
import com.fitviet.app.ui.exercise.ExerciseDetailScreen
import com.fitviet.app.ui.exercise.ExerciseDetailViewModel
import com.fitviet.app.ui.exercise.ProgressTabContent
import com.fitviet.app.ui.theme.HrDimens
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.ui.settings.FeedbackSection
import com.fitviet.app.ui.theme.FitVietTheme
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrPalettes
import com.fitviet.app.ui.workout.ExerciseListSheet
import com.fitviet.app.ui.workout.LoggedSet
import com.fitviet.app.ui.workout.PlannedSet
import com.fitviet.app.ui.workout.StraightBlockPlan
import com.fitviet.app.ui.workout.SupersetBlockPlan
import com.fitviet.app.ui.workout.WorkoutBlockPlan
import com.fitviet.app.ui.workout.WorkoutPhase
import com.fitviet.app.ui.workout.WorkoutUiState
import java.util.Locale
import kotlinx.coroutines.flow.first

/**
 * W3-A — screens of the workout/exercise sweep rendered straight from real components (debug builds
 * only), so they can be screenshot on a shared emulator without walking through the app:
 *
 * ```
 * adb shell am start -n <package>/com.fitviet.app.debug.WorkoutCraftGalleryActivity --es theme light --ei part 0 [--ef fontScale 1.3]
 * ```
 * `part`: 0 = workout exercise list sheet (straight + superset rows), 1 = exercise detail
 * ("Đẩy ngực tạ đòn", real history from the install's database), 2 = custom exercise edit form
 * (creates "Kéo cáp ngang mặt" if the install has no custom exercise), 3 = Settings › Phản hồi.
 */
class WorkoutCraftGalleryActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        val config = Configuration(newBase.resources.configuration).apply { setLocale(Locale("vi")) }
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        HrColors.palette = if (intent.getStringExtra("theme") == "light") HrPalettes.Light else HrPalettes.Dark
        val part = intent.getIntExtra("part", 0)
        val fontScaleExtra = intent.getFloatExtra("fontScale", 0f)
        val container = (application as FitVietApp).container
        setContent {
            val base = LocalDensity.current
            val density = if (fontScaleExtra > 0f) Density(base.density, fontScaleExtra) else base
            CompositionLocalProvider(LocalDensity provides density) {
                FitVietTheme {
                    HrFeedbackProvider {
                        Box(modifier = Modifier.fillMaxSize().background(HrColors.Bg).systemBarsPadding()) {
                            val catalog by produceState<List<ExerciseEntity>?>(null) { value = container.exerciseRepository.getAll() }
                            val exercises = catalog
                            if (exercises == null) {
                                Text("…")
                            } else {
                                when (part) {
                                    0 -> ExerciseListPart(exercises)
                                    1 -> {
                                        val bench = exercises.byName("Đẩy ngực tạ đòn")
                                        val vm: ExerciseDetailViewModel = viewModel(
                                            factory = ExerciseDetailViewModel.Factory(
                                                bench.id,
                                                container.exerciseRepository,
                                                container.workoutRepository,
                                                container.monthlyPlanRepository,
                                            ),
                                        )
                                        if (intent.getBooleanExtra("progress", false)) {
                                            // The "Tiến bộ" tab content on its own (no tap needed on a shared emulator).
                                            val state by vm.uiState.collectAsStateWithLifecycle()
                                            androidx.compose.foundation.layout.Column(
                                                modifier = Modifier
                                                    .verticalScroll(rememberScrollState())
                                                    .padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 16.dp),
                                            ) { ProgressTabContent(state.progress, state.history.size) }
                                        } else {
                                            ExerciseDetailScreen(viewModel = vm, onBack = {}, onEditCustom = {})
                                        }
                                    }
                                    2 -> {
                                        val customId by produceState<Long?>(null) {
                                            val existing = container.exerciseRepository.observeCustom().first().firstOrNull()
                                            value = existing?.id ?: (
                                                container.exerciseRepository.createCustom(
                                                    CustomExerciseInput(
                                                        name = "Kéo cáp ngang mặt",
                                                        muscleGroup = MuscleGroup.DELTOIDS,
                                                        movementType = MovementType.ISOLATION,
                                                        equipment = "Máy cáp",
                                                        notes = "Khuỷu tay cao ngang vai\nKéo dây về phía trán",
                                                    ),
                                                ) as? com.fitviet.app.data.repository.CustomExerciseResult.Saved
                                                )?.exerciseId
                                        }
                                        customId?.let { id ->
                                            val vm: CustomExerciseViewModel = viewModel(
                                                factory = CustomExerciseViewModel.Factory(container.exerciseRepository, id) { container.exerciseRepository.getById(it) },
                                            )
                                            CustomExerciseScreen(viewModel = vm, onBack = {}, onSaved = {})
                                        }
                                    }
                                    else -> FeedbackSection()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun List<ExerciseEntity>.byName(name: String): ExerciseEntity = firstOrNull { it.nameVi == name } ?: first()

@Composable
private fun ExerciseListPart(exercises: List<ExerciseEntity>) {
    val bench = exercises.byName("Đẩy ngực tạ đòn")
    val row = exercises.byName("Row tạ đơn một tay")
    val raise = exercises.byName("Nâng tạ đơn trước vai")
    val curl = exercises.byName("Cuốn tay trước tập trung")
    val state = WorkoutUiState(
        isLoading = false,
        phase = WorkoutPhase.StraightLog,
        currentBlockIndex = 0,
        blocks = listOf(
            WorkoutBlockPlan.Straight(StraightBlockPlan(bench, List(4) { PlannedSet(60.0, 8, SetType.NORMAL) }, exerciseOrder = 0)),
            WorkoutBlockPlan.Superset(SupersetBlockPlan(row, PlannedSet(22.5, 10), raise, PlannedSet(8.0, 12), totalRounds = 3, orderA = 1, orderB = 2)),
            WorkoutBlockPlan.Straight(StraightBlockPlan(curl, List(3) { PlannedSet(10.0, 12) }, exerciseOrder = 3)),
        ),
        loggedSetsByOrder = mapOf(0 to listOf(LoggedSet(bench.id, 0, 0, 60.0, 8))),
    )
    ExerciseListSheet(
        uiState = state,
        onJump = {},
        onMove = { _, _ -> },
        onRemove = {},
        onLink = {},
        onUnlink = {},
        onAdd = {},
        onDismiss = {},
    )
}
