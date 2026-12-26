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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fitviet.app.FitVietApp
import com.fitviet.app.ui.common.HrFeedbackProvider
import com.fitviet.app.ui.common.HrSnackbarHost
import com.fitviet.app.ui.nutrition.NutritionQuickAddRequest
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
 * `screen`: day (default), quickadd (the day view with "Thêm nhanh" open), library, recipe (with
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
        val container = (application as FitVietApp).container
        if (screen == "quickadd") NutritionQuickAddRequest.request()
        setContent {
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
                                            viewModel = viewModel(
                                                factory = NutritionLibraryViewModel.Factory(
                                                    container.recipeRepository,
                                                    container.mealPlanRepository,
                                                    container.database.settingsDao(),
                                                    container.nutritionRepository,
                                                    container.database.measurementDao(),
                                                    container.profileRepository::isWeightGainGoal,
                                                ),
                                            ),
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
