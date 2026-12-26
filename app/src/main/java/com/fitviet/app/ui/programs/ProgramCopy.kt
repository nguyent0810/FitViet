package com.fitviet.app.ui.programs

import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ProgramEntity
import com.fitviet.app.domain.ProgramPresets
import com.fitviet.app.domain.SplitTemplate

/**
 * P1-8, W2-I — everything a built-in program shows, looked up by its stable preset key
 * ([ProgramPresets.keyOf]), never by the stored title. Changing a display title here is therefore
 * safe for existing installs: their rows keep the frozen storage title, which still maps to the same
 * key. Imported programs have no resources and show their stored text.
 */
internal data class ProgramCopyRes(
    @StringRes val title: Int,
    @StringRes val description: Int,
    @StringRes val audience: Int,
    /** Newline-separated points for "Vì sao chọn giáo án này". */
    @StringRes val why: Int,
    /** Only for CUSTOM splits, whose generic label ("Tuỳ chỉnh") says nothing. */
    @StringRes val split: Int? = null,
)

internal val PROGRAM_COPY: Map<String, ProgramCopyRes> = mapOf(
    "fullbody_8w" to ProgramCopyRes(R.string.program_fullbody_8w_title, R.string.program_fullbody_8w_desc, R.string.w2i_program_fullbody_8w_audience, R.string.w2i_program_fullbody_8w_why),
    "fatloss_home_30d" to ProgramCopyRes(
        R.string.program_fatloss_home_30d_title, R.string.program_fatloss_home_30d_desc, R.string.w2i_program_fatloss_home_30d_audience,
        R.string.w2i_program_fatloss_home_30d_why, R.string.w2i_split_fatloss_home_30d,
    ),
    "strength_5x5" to ProgramCopyRes(R.string.program_strength_5x5_title, R.string.program_strength_5x5_desc, R.string.w2i_program_strength_5x5_audience, R.string.w2i_program_strength_5x5_why),
    "beginner_fullbody_3" to ProgramCopyRes(
        R.string.program_beginner_fullbody_3_title, R.string.program_beginner_fullbody_3_desc, R.string.w2i_program_beginner_fullbody_3_audience,
        R.string.w2i_program_beginner_fullbody_3_why,
    ),
    "ppl_6" to ProgramCopyRes(R.string.w2i_program_ppl_6_title, R.string.program_ppl_6_desc, R.string.w2i_program_ppl_6_audience, R.string.w2i_program_ppl_6_why),
    "upper_lower_4" to ProgramCopyRes(R.string.w2i_program_upper_lower_4_title, R.string.program_upper_lower_4_desc, R.string.w2i_program_upper_lower_4_audience, R.string.w2i_program_upper_lower_4_why),
    "phul_4" to ProgramCopyRes(R.string.w2i_program_phul_4_title, R.string.program_phul_4_desc, R.string.w2i_program_phul_4_audience, R.string.w2i_program_phul_4_why),
    "bro_split_5" to ProgramCopyRes(R.string.program_bro_split_5_title, R.string.program_bro_split_5_desc, R.string.w2i_program_bro_split_5_audience, R.string.w2i_program_bro_split_5_why),
    "strength_upper_lower_4" to ProgramCopyRes(
        R.string.w2i_program_strength_upper_lower_4_title, R.string.program_strength_upper_lower_4_desc,
        R.string.w2i_program_strength_upper_lower_4_audience, R.string.w2i_program_strength_upper_lower_4_why,
    ),
    "glute_focus_4" to ProgramCopyRes(
        R.string.program_glute_focus_4_title, R.string.program_glute_focus_4_desc, R.string.w2i_program_glute_focus_4_audience,
        R.string.w2i_program_glute_focus_4_why, R.string.w2i_split_glute_focus_4,
    ),
    "fatloss_gym_4" to ProgramCopyRes(
        R.string.program_fatloss_gym_4_title, R.string.program_fatloss_gym_4_desc, R.string.w2i_program_fatloss_gym_4_audience,
        R.string.w2i_program_fatloss_gym_4_why, R.string.w2i_split_fatloss_gym_4,
    ),
    "dumbbell_home_4" to ProgramCopyRes(R.string.program_dumbbell_home_4_title, R.string.program_dumbbell_home_4_desc, R.string.w2i_program_dumbbell_home_4_audience, R.string.w2i_program_dumbbell_home_4_why),
    "bodyweight_home_3" to ProgramCopyRes(
        R.string.program_bodyweight_home_3_title, R.string.program_bodyweight_home_3_desc, R.string.w2i_program_bodyweight_home_3_audience,
        R.string.w2i_program_bodyweight_home_3_why,
    ),
    "busy_2day" to ProgramCopyRes(R.string.program_busy_2day_title, R.string.program_busy_2day_desc, R.string.w2i_program_busy_2day_audience, R.string.w2i_program_busy_2day_why),
    "joint_friendly_3" to ProgramCopyRes(
        R.string.program_joint_friendly_3_title, R.string.program_joint_friendly_3_desc, R.string.w2i_program_joint_friendly_3_audience,
        R.string.w2i_program_joint_friendly_3_why,
    ),
)

private fun copyFor(program: ProgramEntity): ProgramCopyRes? = ProgramPresets.keyOf(program)?.let(PROGRAM_COPY::get)

@Composable
@ReadOnlyComposable
fun programTitle(program: ProgramEntity): String = copyFor(program)?.let { stringResource(it.title) } ?: program.titleVi

/** Same as [programTitle], outside composition (share file names, messages). */
fun Resources.programTitle(program: ProgramEntity): String = copyFor(program)?.let { getString(it.title) } ?: program.titleVi

/** Null for imported programs (no description stored). */
@Composable
@ReadOnlyComposable
fun programDescription(program: ProgramEntity): String? = copyFor(program)?.let { stringResource(it.description) }

/** "Hợp với ai" — one line on the card. */
@Composable
@ReadOnlyComposable
fun programAudience(program: ProgramEntity): String = stringResource(copyFor(program)?.audience ?: R.string.w2i_card_imported)

@Composable
@ReadOnlyComposable
fun programWhyPoints(program: ProgramEntity): List<String> =
    stringResource(copyFor(program)?.why ?: R.string.w2i_detail_imported_why).split('\n').map { it.trim() }.filter { it.isNotEmpty() }

/** The split the program actually generates with (the preset's, not the possibly older stored one). */
@Composable
@ReadOnlyComposable
fun programSplitLabel(program: ProgramEntity): String {
    copyFor(program)?.split?.let { return stringResource(it) }
    val split = ProgramPresets.keyOf(program)?.let { ProgramPresets.forKey(it)?.splitTemplate }
        ?: SplitTemplate.entries.find { it.name == program.splitTemplate }
        ?: SplitTemplate.FULL_BODY
    return stringResource(splitTemplateLabelRes(split))
}

@StringRes
internal fun splitTemplateLabelRes(template: SplitTemplate): Int = when (template) {
    SplitTemplate.PPL -> R.string.split_ppl_title
    SplitTemplate.UPPER_LOWER -> R.string.split_upper_lower_title
    SplitTemplate.FULL_BODY -> R.string.split_fullbody_title
    SplitTemplate.BRO_SPLIT -> R.string.split_bro_title
    SplitTemplate.PHUL -> R.string.split_phul_title
    // Defensive only — QuickGenerate's own picker excludes CUSTOM and ProgramTransfer.decode
    // rejects it on import, so only built-in presets (which have their own label) use it.
    SplitTemplate.CUSTOM -> R.string.split_custom_title
}

@Composable
@ReadOnlyComposable
fun programLevelLabel(level: String): String = when (level) {
    "Mới bắt đầu" -> stringResource(R.string.level_beginner)
    "Trung cấp" -> stringResource(R.string.level_intermediate)
    "Nâng cao" -> stringResource(R.string.level_advanced)
    "Mọi trình độ" -> stringResource(R.string.program_level_all)
    else -> level
}

@Composable
@ReadOnlyComposable
fun programEquipmentLabel(equipment: String): String = when (equipment) {
    "Phòng gym" -> stringResource(R.string.program_equipment_gym)
    "Không thiết bị" -> stringResource(R.string.program_equipment_none)
    "Tạ đòn" -> stringResource(R.string.program_equipment_barbell)
    "Tạ đơn" -> stringResource(R.string.program_equipment_dumbbells)
    else -> equipment
}

/** Minutes per session the program targets (imported programs: the generator default). */
fun programSessionMinutes(program: ProgramEntity): Int =
    ProgramPresets.keyOf(program)?.let { ProgramPresets.forKey(it)?.sessionMinutes } ?: ProgramPresets.DEFAULT_SESSION_MINUTES

/** "3 hiệp × 8–12 reps", or "3 hiệp × 5 reps" when the range is a single number. */
@Composable
@ReadOnlyComposable
fun setsRepsText(sets: Int, repsMin: Int, repsMax: Int): String =
    if (repsMin == repsMax) stringResource(R.string.w2i_sets_reps_fixed, sets, repsMin) else stringResource(R.string.monthly_plan_exercise_meta, sets, repsMin, repsMax)
