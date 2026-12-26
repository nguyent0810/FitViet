package com.fitviet.app.domain

import com.fitviet.app.data.local.entity.ProgramEntity
import com.fitviet.app.data.local.seed.SeedData
import com.fitviet.app.data.local.seed.SeedExerciseNames
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** P1-8 — every built-in program produces a valid plan on its own equipment profile. */
class ProgramPresetsTest {

    private val catalog = SeedData.exercises.mapIndexed { index, exercise -> exercise.copy(id = (index + 1).toLong()) }
    private val byId = catalog.associateBy { it.id }
    private val monday = LocalDate.of(2024, 1, 1)

    @Test
    fun `there are 12 to 15 programs with unique titles and keys, the original three first`() {
        val presets = ProgramPresets.all
        assertTrue(presets.size in 12..15)
        assertEquals(presets.size, presets.map { it.titleVi }.toSet().size)
        assertEquals(presets.size, presets.map { it.key }.toSet().size)
        assertEquals(
            listOf("Tăng cơ toàn thân 8 tuần", "Giảm mỡ 30 ngày tại nhà", "Sức mạnh cơ bản 5×5"),
            presets.take(3).map { it.titleVi },
        )
        assertEquals(presets.map { it.titleVi }, SeedData.programs.map { it.titleVi })
    }

    @Test
    fun `program levels and tags use the values the list screen understands`() {
        val knownTags = setOf(
            ProgramPresets.TAG_MUSCLE, ProgramPresets.TAG_FAT_LOSS, ProgramPresets.TAG_HOME,
            ProgramPresets.TAG_GYM, ProgramPresets.TAG_BEGINNER,
        )
        ProgramPresets.all.forEach { preset ->
            assertTrue(preset.key, preset.level in setOf("Mới bắt đầu", "Trung cấp", "Nâng cao", "Mọi trình độ"))
            assertTrue(preset.key, preset.tags.isNotEmpty() && knownTags.containsAll(preset.tags))
            assertTrue(preset.key, preset.daysPerWeek in ProgramPresets.MIN_DAYS..ProgramPresets.MAX_DAYS)
            assertTrue(preset.key, (preset.splitTemplate == SplitTemplate.CUSTOM) == !preset.customSplitDays.isNullOrEmpty())
        }
    }

    @Test
    fun `every program generates a valid plan for its equipment profile`() {
        ProgramPresets.all.forEach { preset ->
            val input = ProgramPresets.generationInput(preset, catalog, monday)
            assertEquals(preset.key, preset.equipmentProfile, input.equipmentProfile)
            val draft = MonthlyPlanGenerator.generate(input)
            assertEquals(4, draft.weeks.size)
            draft.weeks.forEach { week ->
                val training = week.days.filterNot { it.isRestDay }
                assertEquals("${preset.key}: training days in week ${week.weekIndex}", preset.daysPerWeek, training.size)
                training.forEach { day ->
                    assertTrue("${preset.key} ${day.sessionType}: ${day.exercises.size} exercises", day.exercises.size >= 3)
                    assertEquals("${preset.key}: no repeated exercise in a day", day.exercises.size, day.exercises.map { it.exerciseId }.toSet().size)
                    day.exercises.forEach { pick ->
                        val exercise = byId.getValue(pick.exerciseId)
                        assertTrue(
                            "${preset.key}: ${exercise.nameVi} (${exercise.equipment}) not allowed on ${preset.equipmentProfile}",
                            EquipmentProfiles.allows(preset.equipmentProfile, exercise.equipment),
                        )
                        assertTrue("${preset.key}: excluded ${exercise.nameVi}", pick.exerciseId !in input.exclusionExerciseIds)
                        assertTrue("${preset.key}: sets", pick.targetSets >= 1)
                    }
                }
            }
        }
    }

    @Test
    fun `the glute program spends most of its exercises on glutes and legs`() {
        val preset = ProgramPresets.all.single { it.key == "glute_focus_4" }
        val picks = MonthlyPlanGenerator.generate(ProgramPresets.generationInput(preset, catalog, monday))
            .weeks.first().days.flatMap { it.exercises }
        val lower = picks.count { byId.getValue(it.exerciseId).muscleGroupCode in setOf(MuscleGroup.GLUTEUS.name, MuscleGroup.LEGS.name) }
        assertTrue("$lower of ${picks.size}", lower * 2 > picks.size)
    }

    @Test
    fun `the joint-friendly program never picks advanced or high-impact exercises`() {
        val preset = ProgramPresets.all.single { it.key == "joint_friendly_3" }
        val picked = MonthlyPlanGenerator.generate(ProgramPresets.generationInput(preset, catalog, monday))
            .weeks.flatMap { it.days }.flatMap { it.exercises }.map { byId.getValue(it.exerciseId) }
        assertTrue(picked.isNotEmpty())
        assertTrue(picked.none { it.difficultyCode == ExerciseDifficulty.ADVANCED.name })
        assertTrue(picked.none { it.nameVi == SeedExerciseNames.DEADLIFT || it.nameVi == SeedExerciseNames.LEGS_JUMP_SQUAT })
    }

    @Test
    fun `fat-loss programs include cardio`() {
        listOf("fatloss_home_30d", "fatloss_gym_4").forEach { key ->
            val preset = ProgramPresets.all.single { it.key == key }
            val groups = MonthlyPlanGenerator.generate(ProgramPresets.generationInput(preset, catalog, monday))
                .weeks.first().days.flatMap { it.exercises }.map { byId.getValue(it.exerciseId).muscleGroupCode }
            assertTrue(key, MuscleGroup.CARDIO.name in groups)
        }
    }

    @Test
    fun `the stricter equipment profile wins`() {
        assertEquals(EquipmentProfiles.NO_EQUIPMENT, ProgramPresets.stricterProfile(EquipmentProfiles.NO_EQUIPMENT, null))
        assertEquals(EquipmentProfiles.NO_EQUIPMENT, ProgramPresets.stricterProfile(EquipmentProfiles.HOME_DUMBBELLS, EquipmentProfiles.NO_EQUIPMENT))
        assertEquals(EquipmentProfiles.HOME_DUMBBELLS, ProgramPresets.stricterProfile(null, EquipmentProfiles.HOME_DUMBBELLS))
        assertNull(ProgramPresets.stricterProfile(null, null))
    }

    @Test
    fun `a home user tapping a gym program keeps their home profile, a gym user keeps a bodyweight program bodyweight`() {
        val gym = ProgramPresets.all.single { it.key == "ppl_6" }.toEntity()
        assertEquals(EquipmentProfiles.HOME_DUMBBELLS, ProgramPresets.paramsFor(gym, EquipmentProfiles.HOME_DUMBBELLS, catalog).equipmentProfile)
        val home = ProgramPresets.all.single { it.key == "bodyweight_home_3" }.toEntity()
        assertEquals(EquipmentProfiles.NO_EQUIPMENT, ProgramPresets.paramsFor(home, null, catalog).equipmentProfile)
    }

    @Test
    fun `an older install's stored row still generates from the current preset`() {
        // Before P1-8 this program was stored as PPL; the preset now runs it as custom circuits.
        val stored = ProgramEntity(
            titleVi = "Giảm mỡ 30 ngày tại nhà", imageAsset = "giam-mo-30-ngay.jpg", durationWeeks = 4, sessionsPerWeek = 5,
            level = "Mới bắt đầu", equipment = "Không thiết bị", tags = listOf("Giảm mỡ", "Tại nhà"),
            goal = TrainingGoal.GENERAL_FITNESS.name, splitTemplate = SplitTemplate.PPL.name,
        )
        val params = ProgramPresets.paramsFor(stored, null, catalog)
        assertEquals(SplitTemplate.CUSTOM, params.splitTemplate)
        assertEquals(3, params.customSplitDays?.size)
        assertEquals(EquipmentProfiles.NO_EQUIPMENT, params.equipmentProfile)
    }

    @Test
    fun `an imported program uses its stored values, with a CUSTOM split and odd day counts made safe`() {
        val imported = ProgramEntity(
            titleVi = "Giáo án của bạn tôi", imageAsset = "", durationWeeks = 6, sessionsPerWeek = 7,
            level = "Nâng cao", equipment = "Tạ đơn", tags = emptyList(),
            goal = TrainingGoal.STRENGTH.name, splitTemplate = SplitTemplate.CUSTOM.name,
        )
        val params = ProgramPresets.paramsFor(imported, null, catalog)
        assertEquals(6, params.daysPerWeek)
        assertEquals(SplitTemplate.PPL, params.splitTemplate)
        assertNull(params.customSplitDays)
        assertEquals(TrainingGoal.STRENGTH, params.goal)
        assertEquals(ExerciseDifficulty.ADVANCED, params.level)
        assertEquals(EquipmentProfiles.HOME_DUMBBELLS, params.equipmentProfile)
        assertTrue(params.exclusionExerciseIds.isEmpty())
        // And it really generates.
        MonthlyPlanGenerator.generate(
            ProgramPresets.generationInput(ProgramPresets.all.first(), catalog, monday).copy(
                goal = params.goal, splitTemplate = params.splitTemplate, daysPerWeek = params.daysPerWeek,
                customSplitDays = params.customSplitDays, equipmentProfile = params.equipmentProfile,
            ),
        )
    }
}
