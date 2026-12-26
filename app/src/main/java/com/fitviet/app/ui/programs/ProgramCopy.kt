package com.fitviet.app.ui.programs

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ProgramEntity
import com.fitviet.app.domain.ProgramPresets

/**
 * P1-8 — localized title/description for built-in programs ([ProgramPresets], matched by the stored
 * Vietnamese title) plus localized level/equipment labels. Imported programs have no resources and
 * show their stored text as is.
 */
private data class ProgramCopyRes(@StringRes val title: Int, @StringRes val description: Int)

private fun copyFor(program: ProgramEntity): ProgramCopyRes? = when (ProgramPresets.forTitle(program.titleVi)?.key) {
    "fullbody_8w" -> ProgramCopyRes(R.string.program_fullbody_8w_title, R.string.program_fullbody_8w_desc)
    "fatloss_home_30d" -> ProgramCopyRes(R.string.program_fatloss_home_30d_title, R.string.program_fatloss_home_30d_desc)
    "strength_5x5" -> ProgramCopyRes(R.string.program_strength_5x5_title, R.string.program_strength_5x5_desc)
    "beginner_fullbody_3" -> ProgramCopyRes(R.string.program_beginner_fullbody_3_title, R.string.program_beginner_fullbody_3_desc)
    "ppl_6" -> ProgramCopyRes(R.string.program_ppl_6_title, R.string.program_ppl_6_desc)
    "upper_lower_4" -> ProgramCopyRes(R.string.program_upper_lower_4_title, R.string.program_upper_lower_4_desc)
    "phul_4" -> ProgramCopyRes(R.string.program_phul_4_title, R.string.program_phul_4_desc)
    "bro_split_5" -> ProgramCopyRes(R.string.program_bro_split_5_title, R.string.program_bro_split_5_desc)
    "strength_upper_lower_4" -> ProgramCopyRes(R.string.program_strength_upper_lower_4_title, R.string.program_strength_upper_lower_4_desc)
    "glute_focus_4" -> ProgramCopyRes(R.string.program_glute_focus_4_title, R.string.program_glute_focus_4_desc)
    "fatloss_gym_4" -> ProgramCopyRes(R.string.program_fatloss_gym_4_title, R.string.program_fatloss_gym_4_desc)
    "dumbbell_home_4" -> ProgramCopyRes(R.string.program_dumbbell_home_4_title, R.string.program_dumbbell_home_4_desc)
    "bodyweight_home_3" -> ProgramCopyRes(R.string.program_bodyweight_home_3_title, R.string.program_bodyweight_home_3_desc)
    "busy_2day" -> ProgramCopyRes(R.string.program_busy_2day_title, R.string.program_busy_2day_desc)
    "joint_friendly_3" -> ProgramCopyRes(R.string.program_joint_friendly_3_title, R.string.program_joint_friendly_3_desc)
    else -> null
}

@Composable
fun programTitle(program: ProgramEntity): String = copyFor(program)?.let { stringResource(it.title) } ?: program.titleVi

/** Null for imported programs (no description stored). */
@Composable
fun programDescription(program: ProgramEntity): String? = copyFor(program)?.let { stringResource(it.description) }

@Composable
fun programLevelLabel(level: String): String = when (level) {
    "Mới bắt đầu" -> stringResource(R.string.level_beginner)
    "Trung cấp" -> stringResource(R.string.level_intermediate)
    "Nâng cao" -> stringResource(R.string.level_advanced)
    "Mọi trình độ" -> stringResource(R.string.program_level_all)
    else -> level
}

@Composable
fun programEquipmentLabel(equipment: String): String = when (equipment) {
    "Phòng gym" -> stringResource(R.string.program_equipment_gym)
    "Không thiết bị" -> stringResource(R.string.program_equipment_none)
    "Tạ đòn" -> stringResource(R.string.program_equipment_barbell)
    "Tạ đơn" -> stringResource(R.string.program_equipment_dumbbells)
    else -> equipment
}
