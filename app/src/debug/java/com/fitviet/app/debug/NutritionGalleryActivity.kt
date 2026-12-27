package com.fitviet.app.debug

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fitviet.app.data.AppContainer
import com.fitviet.app.data.repository.MealPlanUserWizardChoices
import com.fitviet.app.domain.FoodPortions
import com.fitviet.app.domain.MealSlot
import com.fitviet.app.domain.NutritionGoal
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.fitviet.app.FitVietApp
import com.fitviet.app.ui.common.HrFeedbackProvider
import com.fitviet.app.ui.common.HrSnackbarHost
import com.fitviet.app.ui.nutrition.NutritionQuickAddRequest
import com.fitviet.app.ui.nutrition.NutritionScreen
import com.fitviet.app.ui.nutrition.NutritionViewModel
import com.fitviet.app.ui.nutrition.calendar.CalendarScreen
import com.fitviet.app.ui.nutrition.calendar.CalendarViewModel
import com.fitviet.app.ui.nutrition.library.LibraryTab
import com.fitviet.app.ui.nutrition.library.NutritionLibraryScreen
import com.fitviet.app.ui.nutrition.library.NutritionLibraryViewModel
import com.fitviet.app.ui.nutrition.plan.PlanScreen
import com.fitviet.app.ui.nutrition.plan.PlanViewModel
import com.fitviet.app.ui.nutrition.recipedetail.RecipeDetailScreen
import com.fitviet.app.ui.nutrition.recipedetail.RecipeDetailViewModel
import com.fitviet.app.ui.theme.FitVietTheme
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrPalettes
import java.util.Locale

/**
 * W3-B — the nutrition screens (debug builds only) on the app's real data, at a chosen theme, font
 * scale and language, so large-font and both-theme checks don't touch the device-wide settings that
 * other apps and test runs share. Navigation callbacks do nothing here.
 *
 * ```
 * adb shell am start -n com.fitviet.app/com.fitviet.app.debug.NutritionGalleryActivity \
 *     --es screen day --es theme light --ef fontScale 2.0
 * ```
 * `--ez seed true` logs sample dishes (today and the two days before), `--ez plan true` creates a
 * weekly menu if there is none. `screen`: day (default), quickadd (the day view with "Thêm nhanh" open), library, recipe (with
 * `--el recipeId 1`), plan, calendar.
 */
class NutritionGalleryActivity : ComponentActivity() {
    /** Always Vietnamese (the app's default language), like the type test room. */
    override fun attachBaseContext(newBase: Context) {
        val config = Configuration(newBase.resources.configuration).apply { setLocale(Locale.forLanguageTag("vi")) }
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    @OptIn(ExperimentalSharedTransitionApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val light = intent.getStringExtra("theme") == "light"
        HrColors.palette = if (light) HrPalettes.Light else HrPalettes.Dark
        val screen = intent.getStringExtra("screen") ?: "day"
        val fontScale = intent.getFloatExtra("fontScale", 0f)
        val recipeId = intent.getLongExtra("recipeId", 1L)
        // `--es tab recipes|templates|plan` for the library.
        val tab = intent.getStringExtra("tab")?.let { name -> LibraryTab.entries.firstOrNull { it.name.equals(name, ignoreCase = true) } }
        val container = (application as FitVietApp).container
        if (screen == "quickadd") NutritionQuickAddRequest.request()
        // `--ez seed true`: log a few dishes on today and the two days before (once); `--ez plan true`:
        // create a weekly menu if there is none. Lets screenshots run without driving the UI.
        val ready = mutableStateOf(false)
        lifecycleScope.launch {
            if (intent.getBooleanExtra("seed", false)) seedLog(container)
            if (intent.getBooleanExtra("plan", false) && container.mealPlanRepository.observeActivePlan().first() == null) {
                container.mealPlanRepository.generateFromWizard(
                    MealPlanUserWizardChoices(goal = NutritionGoal.MAINTAIN, kcalTarget = 2000, proteinTargetG = 130, mealsPerDay = 3, cookTimeCeilingMinutes = null),
                )
            }
            ready.value = true
        }
        setContent {
            if (!ready.value) return@setContent
            val base = LocalDensity.current
            val density = if (fontScale > 0f) Density(base.density, fontScale) else base
            CompositionLocalProvider(LocalDensity provides density) {
                FitVietTheme {
                    HrFeedbackProvider {
                        Box(Modifier.fillMaxSize().background(HrColors.Bg).systemBarsPadding()) {
                            SharedTransitionLayout {
                                AnimatedVisibility(visible = true) {
                                    when (screen) {
                                        "library" -> NutritionLibraryScreen(
                                            viewModel = viewModel<NutritionLibraryViewModel>(
                                                factory = NutritionLibraryViewModel.Factory(
                                                    container.recipeRepository,
                                                    container.mealPlanRepository,
                                                    container.database.settingsDao(),
                                                    container.nutritionRepository,
                                                    container.database.measurementDao(),
                                                    container.profileRepository::isWeightGainGoal,
                                                ),
                                            ).also { vm -> tab?.let(vm::selectTab) },
                                            onBack = {},
                                            onOpenRecipe = {},
                                            onOpenPlan = {},
                                            onPlanGenerated = {},
                                            sharedTransitionScope = this@SharedTransitionLayout,
                                            animatedVisibilityScope = this,
                                        )
                                        "recipe" -> RecipeDetailScreen(
                                            viewModel = viewModel(factory = RecipeDetailViewModel.Factory(recipeId, container.recipeRepository, container.nutritionRepository)),
                                            recipeId = recipeId,
                                            onBack = {},
                                            sharedTransitionScope = this@SharedTransitionLayout,
                                            animatedVisibilityScope = this,
                                        )
                                        "plan" -> PlanScreen(
                                            viewModel = viewModel(factory = PlanViewModel.Factory(container.mealPlanRepository, container.recipeRepository)),
                                            onBack = {},
                                            onOpenCalendar = {},
                                        )
                                        "calendar" -> CalendarScreen(
                                            viewModel = viewModel(factory = CalendarViewModel.Factory(container.mealPlanRepository)),
                                            onBack = {},
                                        )
                                        else -> NutritionScreen(
                                            viewModel = viewModel(factory = NutritionViewModel.Factory(container.nutritionRepository, container.profileRepository)),
                                            onOpenLibrary = {},
                                            onOpenFoods = {},
                                        )
                                    }
                                }
                            }
                            HrSnackbarHost(modifier = Modifier.align(Alignment.BottomCenter))
                        }
                    }
                }
            }
        }
    }
}

private suspend fun seedLog(container: AppContainer) {
    val repo = container.nutritionRepository
    val today = LocalDate.now().toEpochDay()
    if (repo.observeMeals(today).first().isNotEmpty()) return
    val foods = repo.observeFoods().first()
    fun food(name: String) = foods.firstOrNull { it.nameVi.startsWith(name) }
    val plan = listOf(
        Triple(today, MealSlot.BREAKFAST, "Phở bò tái"),
        Triple(today, MealSlot.LUNCH, "Cơm tấm sườn"),
        Triple(today, MealSlot.SNACK, "Sữa chua"),
        Triple(today - 1, MealSlot.LUNCH, "Bún bò Huế"),
        Triple(today - 1, MealSlot.DINNER, "Cơm tấm sườn"),
        Triple(today - 2, MealSlot.BREAKFAST, "Phở bò tái"),
    )
    for ((day, slot, name) in plan) {
        val f = food(name) ?: continue
        repo.logFood(f, FoodPortions.defaultPortion(f), slot, day)
    }
}
