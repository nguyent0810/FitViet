package com.fitviet.app.ui.handbook

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.exercise.ExerciseLibraryActions
import com.fitviet.app.ui.exercise.ExerciseLibraryContent
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrType

/**
 * r2-browse-groups — "Thư viện bài tập". Opens on a landing of muscle-group tiles (each with the body
 * map lit where the group works and its exercise count), "Tất cả bài tập" and "Tạo bài tập riêng".
 * The search box stays on top: typing switches to the flat, filterable results in place (same list
 * as before, including the quick muscle chips), and clearing it returns to the tiles. A tile opens
 * [HandbookMuscleGroupScreen]. "Tất cả bài tập" shows the full list; Back returns to the tiles.
 */
@Composable
fun HandbookScreen(
    viewModel: HandbookViewModel,
    onBack: () -> Unit,
    onMuscleGroupClick: (MuscleGroup) -> Unit,
    onExerciseClick: (ExerciseEntity) -> Unit,
    onCreateCustomExercise: () -> Unit = {},
) {
    val browse by viewModel.browse.collectAsStateWithLifecycle()
    val libraryState by viewModel.library.state.collectAsStateWithLifecycle()
    var showAll by rememberSaveable { mutableStateOf(false) }
    var resetSignal by rememberSaveable { mutableIntStateOf(0) }
    val leaveAll: () -> Unit = {
        showAll = false
        resetSignal++
        viewModel.library.clear()
    }
    BackHandler(enabled = showAll, onBack = leaveAll)

    Column(modifier = Modifier.fillMaxSize().background(HrColors.Bg)) {
        Row(
            modifier = Modifier.padding(start = HrDimens.ScreenPaddingHorizontal, end = HrDimens.ScreenPaddingHorizontal, top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HrBackChip(onClick = if (showAll) leaveAll else onBack)
            Column {
                if (showAll) {
                    Text(text = stringResource(R.string.browse_library_title), style = HrType.bodyS, color = HrColors.TextLow)
                }
                Text(
                    text = stringResource(if (showAll) R.string.browse_all_exercises else R.string.browse_library_title),
                    style = HrType.headlineM,
                    color = HrColors.TextHi,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
            }
        }
        ExerciseLibraryContent(
            state = libraryState,
            actions = ExerciseLibraryActions.of(viewModel.library),
            onExerciseClick = onExerciseClick,
            onCreateCustom = onCreateCustomExercise,
            resetSignal = resetSignal,
            browse = if (showAll) {
                null
            } else {
                {
                    ExerciseBrowseLanding(
                        state = browse,
                        onAllExercises = { showAll = true },
                        onCreateCustom = onCreateCustomExercise,
                        onGroupClick = onMuscleGroupClick,
                    )
                }
            },
        )
    }
}
