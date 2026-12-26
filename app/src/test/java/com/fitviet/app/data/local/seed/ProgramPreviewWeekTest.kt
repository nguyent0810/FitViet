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
            }
        }
    }

    @Test
    fun `the hand-authored schedules still line up with the first three programs`() {
        assertEquals(3, SeedData.programSchedules.size)
        SeedData.programSchedules.forEachIndexed { index, days ->
            assertEquals(SeedData.programs[index].sessionsPerWeek, days.count { !it.isRestDay })
        }
    }
}
