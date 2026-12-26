package com.fitviet.app.ui.recap

import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.fitviet.app.data.highlights.HighlightsRepository
import com.fitviet.app.domain.recap.RecapPeriod
import com.fitviet.app.ui.achievements.AchievementsScreen
import com.fitviet.app.ui.achievements.AchievementsViewModel

/** Routes of the badge and recap screens (W2-B/W2-C), registered by [highlightsGraph]. */
object HighlightsRoutes {
    const val ACHIEVEMENTS = "achievements"
    const val RECAPS = "recaps"
    const val ARG_KEY = "key"
    const val RECAP_STORY = "recaps/{$ARG_KEY}"

    fun story(period: RecapPeriod): String = "recaps/${period.key}"
}

/**
 * Registers the badge screen, the recap hub and the recap story. One call from the nav host keeps
 * that hot file to a single line.
 */
fun NavGraphBuilder.highlightsGraph(repository: HighlightsRepository, navController: NavController) {
    composable(HighlightsRoutes.ACHIEVEMENTS) {
        val viewModel: AchievementsViewModel = viewModel(factory = AchievementsViewModel.Factory(repository))
        AchievementsScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
    }
    composable(HighlightsRoutes.RECAPS) {
        val viewModel: RecapHubViewModel = viewModel(factory = RecapHubViewModel.Factory(repository))
        RecapHubScreen(
            viewModel = viewModel,
            onBack = { navController.popBackStack() },
            onOpen = { period -> navController.navigate(HighlightsRoutes.story(period)) },
        )
    }
    composable(
        route = HighlightsRoutes.RECAP_STORY,
        arguments = listOf(navArgument(HighlightsRoutes.ARG_KEY) { type = NavType.StringType }),
    ) { entry ->
        val period = entry.arguments?.getString(HighlightsRoutes.ARG_KEY)?.let(RecapPeriod::fromKey)
        if (period == null) {
            LaunchedEffect(Unit) { navController.popBackStack() }
            return@composable
        }
        val viewModel: RecapStoryViewModel = viewModel(key = period.key, factory = RecapStoryViewModel.Factory(repository, period))
        RecapStoryScreen(viewModel = viewModel, onClose = { navController.popBackStack() })
    }
}
