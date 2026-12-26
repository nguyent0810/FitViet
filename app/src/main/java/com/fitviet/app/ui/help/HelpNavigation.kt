package com.fitviet.app.ui.help

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.fitviet.app.R
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.ui.common.SettingsRow
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes

/** Routes of the help screens (W3-E), registered by [HelpGraph.register]. */
object HelpRoutes {
    const val CENTER = "help"
    const val CHANGELOG = "help/changelog"
    const val ARG_ID = "id"
    const val ARTICLE = "help/article/{$ARG_ID}"
    const val CATEGORY = "help/category/{$ARG_ID}"

    fun article(id: String) = "help/article/$id"
    fun category(id: String) = "help/category/$id"
}

/** One call from the nav host keeps that hot file to a single line. */
object HelpGraph {
    fun register(builder: NavGraphBuilder, navController: NavController) = with(builder) {
        composable(HelpRoutes.CENTER) {
            HelpCenterScreen(
                viewModel = helpViewModel(),
                onBack = { navController.popBackStack() },
                onOpenArticle = { navController.navigate(HelpRoutes.article(it)) },
                onOpenCategory = { navController.navigate(HelpRoutes.category(it)) },
                onOpenChangelog = { navController.navigate(HelpRoutes.CHANGELOG) },
            )
        }
        composable(HelpRoutes.CATEGORY, arguments = listOf(navArgument(HelpRoutes.ARG_ID) { type = NavType.StringType })) { entry ->
            HelpCategoryScreen(
                viewModel = helpViewModel(),
                categoryId = entry.arguments?.getString(HelpRoutes.ARG_ID).orEmpty(),
                onBack = { navController.popBackStack() },
                onOpenArticle = { navController.navigate(HelpRoutes.article(it)) },
            )
        }
        composable(HelpRoutes.ARTICLE, arguments = listOf(navArgument(HelpRoutes.ARG_ID) { type = NavType.StringType })) { entry ->
            val messenger = LocalHrMessenger.current
            HelpArticleScreen(
                viewModel = helpViewModel(),
                articleId = entry.arguments?.getString(HelpRoutes.ARG_ID).orEmpty(),
                onBack = { navController.popBackStack() },
                onOpenArticle = { navController.navigate(HelpRoutes.article(it)) },
                onOpenLink = { link -> if (!navController.openHelpLink(link)) messenger.showError(R.string.help_link_failed) },
            )
        }
        composable(HelpRoutes.CHANGELOG) {
            val messenger = LocalHrMessenger.current
            ChangelogScreen(
                viewModel = helpViewModel(),
                onBack = { navController.popBackStack() },
                onOpenLink = { link -> if (!navController.openHelpLink(link)) messenger.showError(R.string.help_link_failed) },
            )
        }
    }
}

@Composable
private fun helpViewModel(): HelpViewModel {
    val assets = LocalContext.current.applicationContext.assets
    return viewModel(factory = HelpViewModel.Factory(HelpAssetSource.of(assets)))
}

/** Settings' entry: a one-row card that opens the help center (W3-E). */
@Composable
fun HelpSettingsEntry(onOpen: () -> Unit) {
    androidx.compose.foundation.layout.Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular),
    ) {
        SettingsRow(
            label = stringResource(R.string.help_entry_row),
            value = stringResource(R.string.help_entry_value),
            chevron = true,
            valueColor = HrColors.Accent,
            valueBold = true,
            onClick = onOpen,
            showDivider = false,
        )
    }
}
