package com.fitviet.app.ui.exercise

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrType

/** First letters of the first two words of an exercise name: "Đẩy ngực tạ đòn" -> "ĐN". */
internal fun exerciseInitials(name: String): String =
    name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2)
        .joinToString("") { word -> String(Character.toChars(word.codePointAt(0))).uppercase() }

/**
 * What an exercise the motion engine can't animate shows (in practice a user's own exercise without a
 * movement pattern to derive from): a soft accent gradient, the muscle group's pictogram and the name's
 * initials — so it still reads as designed rather than "missing". [large] (detail hero / workout media)
 * adds a "no animation yet" caption and is announced to TalkBack; the small list variant is decorative
 * (its row already names the exercise).
 *
 * Deliberately no `BoxWithConstraints`: [ExerciseMediaBox] is placed under `IntrinsicSize` parents,
 * where a subcomposition layout throws. The caller clips; the background pictogram may overflow.
 */
@Composable
fun ExercisePlaceholder(exercise: ExerciseEntity, large: Boolean, modifier: Modifier = Modifier) {
    val group = remember(exercise.muscleGroupCode) { MuscleGroup.entries.find { it.name == exercise.muscleGroupCode } }
    val initials = remember(exercise.nameVi) { exerciseInitials(exercise.nameVi) }
    val background = Brush.linearGradient(listOf(HrColors.SurfaceAccent, HrColors.Surface))
    if (large) {
        val description = stringResource(R.string.w3_exercise_placeholder_cd, exercise.nameVi)
        Box(
            modifier = modifier
                .background(background)
                .clearAndSetSemantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = FitVietIcons.forMuscleGroup(group),
                contentDescription = null,
                tint = HrColors.Accent.copy(alpha = 0.10f),
                modifier = Modifier
                    .size(180.dp)
                    .align(Alignment.CenterEnd)
                    .offset(x = 40.dp),
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(HrColors.Bg.copy(alpha = 0.55f), shape = androidx.compose.foundation.shape.CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = FitVietIcons.forMuscleGroup(group),
                        contentDescription = null,
                        tint = HrColors.Accent,
                        modifier = Modifier.size(32.dp),
                    )
                }
                Text(text = initials, style = HrType.headlineM, color = HrColors.TextHi)
                Text(
                    text = stringResource(R.string.exercise_media_no_illustration),
                    style = HrType.bodyS,
                    color = HrColors.TextLow,
                    textAlign = TextAlign.Center,
                )
            }
        }
    } else {
        Box(modifier = modifier.background(background), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = FitVietIcons.forMuscleGroup(group),
                contentDescription = null,
                tint = HrColors.Accent.copy(alpha = 0.75f),
                modifier = Modifier.size(26.dp).align(Alignment.Center).offset(y = (-5).dp),
            )
            Text(
                text = initials,
                style = HrType.overline,
                color = HrColors.TextMid,
                maxLines = 1,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
            )
        }
    }
}
