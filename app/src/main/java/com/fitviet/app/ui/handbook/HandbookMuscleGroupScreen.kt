package com.fitviet.app.ui.handbook

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.exercise.ExerciseLibraryActions
import com.fitviet.app.ui.exercise.ExerciseLibraryContent
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.labelRes

/** Gate E5 — the exercises inside one muscle group. W3: the shared library list (search, filters,
 * sorting, thumbnails with designed placeholders) with this screen's group fixed. */
@Composable
fun HandbookMuscleGroupScreen(
    viewModel: HandbookMuscleGroupViewModel,
    onBack: () -> Unit,
    onExerciseClick: (ExerciseEntity) -> Unit,
) {
    val state by viewModel.library.state.collectAsStateWithLifecycle()
    val baseGroups = setOf(viewModel.group)

    Column(modifier = Modifier.fillMaxSize().background(HrColors.Bg)) {
        Row(
            modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HrBackChip(onClick = onBack)
            Column {
                Text(text = stringResource(R.string.handbook_title), style = HrType.bodyS, color = HrColors.TextLow)
                Text(
                    text = stringResource(viewModel.group.labelRes()),
                    style = HrType.headlineM,
                    color = HrColors.TextHi,
                    modifier = Modifier.semantics { heading() },
                )
            }
        }
        ExerciseLibraryContent(
            state = state,
            actions = ExerciseLibraryActions.of(viewModel.library, keepGroups = baseGroups),
            onExerciseClick = onExerciseClick,
            showGroupChips = false,
            baseGroups = baseGroups,
        )
    }
}
