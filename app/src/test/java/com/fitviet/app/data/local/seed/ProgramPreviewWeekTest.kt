package com.fitviet.app.data.local.seed

import com.fitviet.app.domain.ProgramPresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgramPreviewWeekTest {

    private val catalog = SeedData.exercises.mapIndexed { index, exercise -> exercise.copy(id = (index + 1).toLong()) }
    private val names = catalog.map { it.nameVi }.toSet()

    @Test
    fun `every preset previews a Monday-to-Sunday week with its training days filled`() {
        ProgramPresets.all.forEach { preset ->
            val week = ProgramPreviewWeek.build(preset, catalog)
            assertEquals(preset.key, (1..7).toList(), week.map { it.dayOfWeek })
            val training = week.filterNot { it.isRestDay }
            assertEquals(preset.key, preset.daysPerWeek, training.size)
            training.forEach { day ->
                assertTrue("${preset.key} ${day.titleVi}", day.exercises.isNotEmpty() && day.titleVi.isNotBlank())
                assertTrue(day.exercises.all { it.exerciseName in names })
                assertTrue(day.exercises.all { it.targetRepsMax >= it.targetRepsMin && it.targetSets >= 1 })
            }
        }
    }

    @Test
    fun `hypertrophy previews show a rep range, strength previews keep fixed reps`() {
        val upperLower = ProgramPresets.all.single { it.key == "upper_lower_4" }
        assertTrue(ProgramPreviewWeek.build(upperLower, catalog).flatMap { it.exercises }.any { it.targetRepsMax > it.targetRepsMin })
        val strength = ProgramPresets.all.single { it.key == "strength_upper_lower_4" }
        assertTrue(ProgramPreviewWeek.build(strength, catalog).flatMap { it.exercises }.all { it.targetRepsMax == it.targetRepsMin })
    }

    @Test
    fun `the hand-authored schedules still line up with the first three programs`() {
        assertEquals(3, SeedData.programSchedules.size)
        SeedData.programSchedules.forEachIndexed { index, days ->
            assertEquals(SeedData.programs[index].sessionsPerWeek, days.count { !it.isRestDay })
        }
    }
}
