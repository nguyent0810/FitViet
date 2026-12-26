package com.fitviet.app.ui.programs

import com.fitviet.app.domain.ProgramPresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** W2-I — display copy is keyed by the stable preset key, and search matches localized titles. */
class ProgramCopyTest {
    @Test
    fun `every built-in program has display copy, and copy exists only for real presets`() {
        assertEquals(ProgramPresets.all.map { it.key }.toSet(), PROGRAM_COPY.keys)
    }

    @Test
    fun `custom-split presets name their split, others use the generic split label`() {
        ProgramPresets.all.forEach { preset ->
            val custom = preset.splitTemplate == com.fitviet.app.domain.SplitTemplate.CUSTOM
            assertEquals(preset.key, custom, PROGRAM_COPY.getValue(preset.key).split != null)
        }
    }

    @Test
    fun `search ignores accents, case and word order and matches any shown text`() {
        val texts = listOf("Đẩy · Kéo · Chân 6 buổi", "Push Pull Legs 6 buổi")
        assertTrue(matchesProgramQuery("day keo chan", texts))
        assertTrue(matchesProgramQuery("CHÂN đẩy", texts))
        assertTrue(matchesProgramQuery("push pull", texts))
        assertTrue(matchesProgramQuery("  ", texts))
        assertFalse(matchesProgramQuery("giam mo", texts))
    }
}
