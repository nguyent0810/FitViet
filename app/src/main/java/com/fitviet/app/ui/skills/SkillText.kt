package com.fitviet.app.ui.skills

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.domain.skills.SkillGoal
import com.fitviet.app.domain.skills.SkillTreeId
import com.fitviet.app.domain.skills.StepBest
import com.fitviet.app.domain.skills.StepProgress
import com.fitviet.app.domain.skills.StepStatus
import com.fitviet.app.ui.icons.FitVietIcons
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@StringRes
internal fun SkillTreeId.nameRes(): Int = when (this) {
    SkillTreeId.PULL_UP -> R.string.w3f_tree_pull_up
    SkillTreeId.PUSH_UP -> R.string.w3f_tree_push_up
    SkillTreeId.DIP -> R.string.w3f_tree_dip
    SkillTreeId.HANDSTAND -> R.string.w3f_tree_handstand
    SkillTreeId.PISTOL -> R.string.w3f_tree_pistol
    SkillTreeId.L_SIT -> R.string.w3f_tree_l_sit
    SkillTreeId.MUSCLE_UP -> R.string.w3f_tree_muscle_up
    SkillTreeId.FRONT_LEVER -> R.string.w3f_tree_front_lever
}

@StringRes
internal fun SkillTreeId.descRes(): Int = when (this) {
    SkillTreeId.PULL_UP -> R.string.w3f_tree_pull_up_desc
    SkillTreeId.PUSH_UP -> R.string.w3f_tree_push_up_desc
    SkillTreeId.DIP -> R.string.w3f_tree_dip_desc
    SkillTreeId.HANDSTAND -> R.string.w3f_tree_handstand_desc
    SkillTreeId.PISTOL -> R.string.w3f_tree_pistol_desc
    SkillTreeId.L_SIT -> R.string.w3f_tree_l_sit_desc
    SkillTreeId.MUSCLE_UP -> R.string.w3f_tree_muscle_up_desc
    SkillTreeId.FRONT_LEVER -> R.string.w3f_tree_front_lever_desc
}

@StringRes
internal fun SkillTreeId.tipRes(): Int = when (this) {
    SkillTreeId.PULL_UP -> R.string.w3f_tree_pull_up_tip
    SkillTreeId.PUSH_UP -> R.string.w3f_tree_push_up_tip
    SkillTreeId.DIP -> R.string.w3f_tree_dip_tip
    SkillTreeId.HANDSTAND -> R.string.w3f_tree_handstand_tip
    SkillTreeId.PISTOL -> R.string.w3f_tree_pistol_tip
    SkillTreeId.L_SIT -> R.string.w3f_tree_l_sit_tip
    SkillTreeId.MUSCLE_UP -> R.string.w3f_tree_muscle_up_tip
    SkillTreeId.FRONT_LEVER -> R.string.w3f_tree_front_lever_tip
}

/** The emblem glyph of a tree. The handstand reuses the person drawn upside down (see [SkillGlyph]). */
internal fun SkillTreeId.glyph(): ImageVector = when (this) {
    SkillTreeId.PULL_UP -> FitVietIcons.PullUpBar
    SkillTreeId.PUSH_UP -> FitVietIcons.forMuscleGroup(MuscleGroup.CHEST)
    SkillTreeId.DIP -> FitVietIcons.Muscle
    SkillTreeId.HANDSTAND -> FitVietIcons.Person
    SkillTreeId.PISTOL -> FitVietIcons.forMuscleGroup(MuscleGroup.LEGS)
    SkillTreeId.L_SIT -> FitVietIcons.forMuscleGroup(MuscleGroup.ABS)
    SkillTreeId.MUSCLE_UP -> FitVietIcons.Bolt
    SkillTreeId.FRONT_LEVER -> FitVietIcons.forMuscleGroup(MuscleGroup.BACK)
}

@Composable
@ReadOnlyComposable
internal fun skillLocale(): Locale = LocalConfiguration.current.locales[0] ?: Locale.ROOT

/** The exercise name in the UI language: the library's English name in English, else Vietnamese. */
@Composable
@ReadOnlyComposable
internal fun exerciseName(exercise: ExerciseEntity?, fallbackVi: String): String {
    if (exercise == null) return fallbackVi
    return if (skillLocale().language == "en" && exercise.nameEn.isNotBlank()) exercise.nameEn else exercise.nameVi
}

@Composable
@ReadOnlyComposable
internal fun goalShort(goal: SkillGoal): String = when (goal) {
    is SkillGoal.Reps -> stringResource(R.string.w3f_goal_reps, goal.sets, goal.reps)
    is SkillGoal.Holds -> stringResource(R.string.w3f_goal_holds, goal.sessions, goal.holdSeconds)
}

@Composable
@ReadOnlyComposable
internal fun goalLong(goal: SkillGoal): String = when (goal) {
    is SkillGoal.Reps -> stringResource(R.string.w3f_goal_reps_long, goal.sets, goal.reps)
    is SkillGoal.Holds -> stringResource(R.string.w3f_goal_holds_long, goal.sessions, goal.setsPerSession, goal.holdSeconds)
}

/** "13/12/2026" in Vietnamese (what people write), the locale's medium date elsewhere ("Dec 13, 2026"). */
internal fun formatSkillDate(date: LocalDate, locale: Locale): String =
    if (locale.language == "vi") {
        date.format(DateTimeFormatter.ofPattern("d/M/yyyy", locale))
    } else {
        date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
    }

@Composable
@ReadOnlyComposable
internal fun statusText(step: StepProgress): String = when (step.status) {
    StepStatus.MASTERED -> stringResource(R.string.w3f_status_mastered, formatSkillDate(step.achievedOn!!, skillLocale()))
    StepStatus.PASSED -> stringResource(R.string.w3f_status_passed)
    StepStatus.CURRENT -> stringResource(R.string.w3f_status_current)
    StepStatus.LOCKED -> stringResource(R.string.w3f_status_locked, step.index)
}

/** "Buổi tốt nhất: 8 · 8 · 6 lần", "2/3 buổi đủ set" or "Chưa ghi lần nào". */
@Composable
@ReadOnlyComposable
internal fun bestText(step: StepProgress): String = when (val best = step.best) {
    null -> stringResource(R.string.w3f_best_none)
    is StepBest.Reps -> stringResource(R.string.w3f_best_reps, best.topSets.joinToString(" · "))
    is StepBest.Holds -> stringResource(R.string.w3f_best_holds, best.qualifyingSessions, (step.step.goal as SkillGoal.Holds).sessions)
}
