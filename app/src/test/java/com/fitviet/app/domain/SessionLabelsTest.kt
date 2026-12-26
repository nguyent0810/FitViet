package com.fitviet.app.domain

import com.fitviet.app.data.local.seed.SeedData
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionLabelsTest {

    @Test
    fun `plain labels map to their key`() {
        assertEquals(SessionLabel(SessionLabelKey.PUSH, null), SessionLabels.parse("Push"))
        assertEquals(SessionLabel(SessionLabelKey.LEGS, null), SessionLabels.parse("Legs"))
        assertEquals(SessionLabel(SessionLabelKey.POWER_LOWER, null), SessionLabels.parse("Power Lower"))
        assertEquals(SessionLabel(SessionLabelKey.GLUTES_QUADS, null), SessionLabels.parse("Glutes & Quads"))
    }

    @Test
    fun `rotation letters are kept as the variant`() {
        assertEquals(SessionLabel(SessionLabelKey.UPPER, "A"), SessionLabels.parse("Upper A"))
        assertEquals(SessionLabel(SessionLabelKey.LOWER, "B"), SessionLabels.parse("Lower B"))
        assertEquals(SessionLabel(SessionLabelKey.FULL_BODY, "D"), SessionLabels.parse("Full Body D"))
    }

    @Test
    fun `matching ignores case and surrounding spaces`() {
        assertEquals(SessionLabel(SessionLabelKey.UPPER, "A"), SessionLabels.parse("  upper A "))
        assertEquals(SessionLabel(SessionLabelKey.FULL_BODY, null), SessionLabels.parse("FULL BODY"))
    }

    @Test
    fun `unknown, Vietnamese and blank labels are not recognised`() {
        assertNull(SessionLabels.parse("Ngực & Vai"))
        assertNull(SessionLabels.parse("Buổi A"))
        assertNull(SessionLabels.parse("My Leg Day"))
        assertNull(SessionLabels.parse("Upper AB"))
        assertNull(SessionLabels.parse(""))
        assertNull(SessionLabels.parse(null))
    }

    @Test
    fun `every label the generator writes is recognised`() {
        val catalog = SeedData.exercises.mapIndexed { index, exercise -> exercise.copy(id = (index + 1).toLong()) }
        val labels = SplitTemplate.entries.filterNot { it == SplitTemplate.CUSTOM }.flatMap { template ->
            val draft = MonthlyPlanGenerator.generate(
                MonthlyPlanGenerationInput(
                    goal = TrainingGoal.HYPERTROPHY,
                    level = ExerciseDifficulty.BEGINNER,
                    splitTemplate = template,
                    daysPerWeek = 6,
                    totalWeeks = 4,
                    sessionDurationTargetMinutes = 60,
                    catalog = catalog,
                    today = LocalDate.of(2026, 1, 5),
                ),
            )
            draft.weeks.flatMap { it.days }.mapNotNull { it.sessionType }
        }.toSet()
        assertEquals(19, labels.size)
        labels.forEach { assertEquals(it, true, SessionLabels.parse(it) != null) }
    }

    @Test
    fun `every built-in program day name is recognised`() {
        ProgramPresets.all.flatMap { it.customSplitDays.orEmpty() }.forEach { day ->
            assertEquals(day.label, true, SessionLabels.parse(day.label) != null)
        }
    }
}
