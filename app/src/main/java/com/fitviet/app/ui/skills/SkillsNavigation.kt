package com.fitviet.app.ui.skills

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.fitviet.app.R
import com.fitviet.app.data.repository.MonthlyPlanRepository
import com.fitviet.app.data.skills.SkillsRepository
import com.fitviet.app.data.skills.SkillsSnapshot
import com.fitviet.app.domain.skills.SkillTreeId
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.navigation.FitVietDestination
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.workout.WorkoutLaunchMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Routes of the skill screens (W3-F), registered by [skillsGraph]. */
object SkillsRoutes {
    const val SKILLS = "skills"
    const val ARG_TREE = "tree"
    const val TREE = "skills/{$ARG_TREE}"

    fun tree(id: SkillTreeId): String = "skills/${id.key}"
}

/** Registers the skill overview and the per-tree path. One call from the nav host. */
fun NavGraphBuilder.skillsGraph(
    repository: SkillsRepository,
    monthlyPlanRepository: MonthlyPlanRepository,
    navController: NavController,
) {
    val openExercise: (Long) -> Unit = { id -> navController.navigate(FitVietDestination.ExerciseDetail.createRoute(id)) }
    val startFree: () -> Unit = { navController.navigate(FitVietDestination.Workout.createRoute(mode = WorkoutLaunchMode.FREE.name)) }
    composable(SkillsRoutes.SKILLS) {
        val viewModel: SkillsViewModel = viewModel(factory = SkillsViewModel.Factory(repository, monthlyPlanRepository))
        SkillsScreen(
            viewModel = viewModel,
            onBack = { navController.popBackStack() },
            onOpenTree = { id -> navController.navigate(SkillsRoutes.tree(id)) },
            onOpenExercise = openExercise,
            onStartFreeWorkout = startFree,
        )
    }
    composable(
        route = SkillsRoutes.TREE,
        arguments = listOf(navArgument(SkillsRoutes.ARG_TREE) { type = NavType.StringType }),
    ) { entry ->
        val id = SkillTreeId.fromKey(entry.arguments?.getString(SkillsRoutes.ARG_TREE))
        if (id == null) {
            LaunchedEffect(Unit) { navController.popBackStack() }
            return@composable
        }
        val viewModel: SkillsViewModel = viewModel(factory = SkillsViewModel.Factory(repository, monthlyPlanRepository))
        SkillTreeScreen(
            viewModel = viewModel,
            treeId = id,
            onBack = { navController.popBackStack() },
            onOpenExercise = openExercise,
            onStartFreeWorkout = startFree,
        )
    }
}

/** Read-only progress for [SkillsEntryCard]: it never celebrates or marks anything as seen. */
class SkillsEntryViewModel(repository: SkillsRepository) : ViewModel() {
    val snapshot: StateFlow<SkillsSnapshot?> = repository.observe()
        .map<SkillsSnapshot, SkillsSnapshot?> { it }
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    class Factory(private val repository: SkillsRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = SkillsEntryViewModel(repository) as T
    }
}

/**
 * The Progress tab's entry row: the focus tree's emblem, "Lộ trình kỹ năng" and where the user is
 * ("Kéo xà · bậc 3/7"), or what the paths are before anything was logged. A lime dot marks a step
 * mastered but not celebrated yet (the celebration plays on the skills screen).
 */
@Composable
fun SkillsEntryCard(repository: SkillsRepository, onOpen: () -> Unit) {
    val viewModel: SkillsEntryViewModel = viewModel(factory = SkillsEntryViewModel.Factory(repository))
    val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
    val loaded: SkillsSnapshot = snapshot ?: return
    val focus = loaded.focus
    val trained = loaded.trees.any { it.lastActivityAt != null }
    val hasNew = loaded.newlyMastered.isNotEmpty()
    val title = stringResource(R.string.w3f_entry_title)
    val value = if (focus != null && trained) {
        stringResource(R.string.w3f_entry_value, stringResource(focus.tree.id.nameRes()), (focus.current?.index ?: 0) + 1, focus.steps.size)
    } else {
        stringResource(R.string.w3f_entry_value_start)
    }
    val newLabel = stringResource(R.string.w3f_celebrate_eyebrow)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .heightIn(min = 64.dp)
            .pressScale(enabled = true, role = Role.Button, onClick = onOpen)
            .semantics(mergeDescendants = true) { contentDescription = "$title, $value" + if (hasNew) ", $newLabel" else "" }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val tree = focus ?: loaded.trees.first()
        Column(Modifier.clearAndSetSemantics { }) {
            SkillEmblem(tree = tree.tree.id, steps = tree.steps.size, done = tree.doneCount, currentFraction = tree.current?.fraction ?: 0f, size = 44.dp, complete = tree.isComplete)
        }
        Column(modifier = Modifier.weight(1f).clearAndSetSemantics { }) {
            Text(text = title, style = HrType.labelL, color = HrColors.TextHi)
            Text(text = value, style = HrType.bodyS, color = HrColors.TextLow, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (hasNew) Box(Modifier.size(8.dp).clip(HrShapes.ButtonCta).background(HrColors.AccentFill).clearAndSetSemantics { })
        Icon(imageVector = FitVietIcons.ChevronRight, contentDescription = null, tint = HrColors.TextLow, modifier = Modifier.size(20.dp).clearAndSetSemantics { })
    }
}


/** Stacks the Progress tab's entry rows (Thành tựu · Tổng kết, then Lộ trình kỹ năng) in its one list slot. */
@Composable
fun ProgressEntryStack(content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.ListGapLarge), content = content)
}
