package com.fitviet.app.domain

import com.fitviet.app.data.local.seed.SeedData
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** W2-I — the week-by-week preview and muscle focus shown on program cards and detail. */
class ProgramPreviewBuilderTest {
    private val catalog = SeedData.exercises.mapIndexed { index, exercise -> exercise.copy(id = (index + 1).toLong()) }
    private val today = LocalDate.of(2026, 12, 28)

    private fun previewOf(key: String): ProgramPreview {
        val preset = ProgramPresets.forKey(key)!!
        val params = ProgramPresets.paramsFor(preset.toEntity(), userEquipmentProfile = null, catalog = catalog)
        return ProgramPreviewBuilder.build(params, catalog, today)!!
    }

    @Test
    fun `every preset previews four weeks, its days per week, and ends on a lighter deload week`() {
        ProgramPresets.all.forEach { preset ->
            val preview = previewOf(preset.key)
            assertEquals(preset.key, 4, preview.weeks.size)
            assertEquals(preset.key, preset.daysPerWeek, preview.sessionsPerWeek)
            preview.weeks.forEach { week -> assertEquals(preset.key, 7, week.sessions.size + week.restDays.size) }
            val deload = preview.weeks.last()
            assertTrue(preset.key, deload.isDeload)
            assertEquals(preset.key, 1, preview.weeks.count { it.isDeload })
            assertTrue("${preset.key}: deload ${deload.totalSets} vs max ${preview.maxWeeklySets}", deload.totalSets <= preview.maxWeeklySets)
        }
    }

    @Test
    fun `the first session is today, so the preview matches what starting today generates`() {
        val preview = previewOf("upper_lower_4")
        assertEquals(today.dayOfWeek, preview.weeks.first().sessions.first().dayOfWeek)
        assertEquals("Upper A", preview.weeks.first().sessions.first().sessionType)
    }

    @Test
    fun `focus is scaled 0 to 4 with the most-worked muscle at 4`() {
        ProgramPresets.all.forEach { preset ->
            val focus = previewOf(preset.key).focus
            assertTrue(preset.key, focus.isNotEmpty())
            assertEquals(preset.key, 4, focus.values.max())
            assertTrue(preset.key, focus.values.all { it in 1..4 })
        }
    }

    @Test
    fun `focus follows the split - a glute program works glutes hardest, PPL works the chest`() {
        val glutes = previewOf("glute_focus_4").focus
        assertEquals(4, MuscleRegion.entries.filter { it.group == MuscleGroup.GLUTEUS }.maxOf { glutes[it] ?: 0 })
        val ppl = previewOf("ppl_6").focus
        assertTrue(MuscleRegion.entries.filter { it.group == MuscleGroup.CHEST }.any { (ppl[it] ?: 0) >= 2 })
    }

    @Test
    fun `no catalog or unsupported values give no preview instead of crashing`() {
        val params = ProgramPresets.paramsFor(ProgramPresets.all.first().toEntity(), null, catalog)
        assertNull(ProgramPreviewBuilder.build(params, emptyList(), today))
        assertNull(ProgramPreviewBuilder.build(params.copy(daysPerWeek = 9), catalog, today))
    }
}
