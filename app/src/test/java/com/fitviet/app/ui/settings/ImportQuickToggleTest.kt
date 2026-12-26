package com.fitviet.app.ui.settings

import com.fitviet.app.data.importer.ExerciseChoice
import com.fitviet.app.data.importer.ExerciseMatch
import org.junit.Assert.assertEquals
import org.junit.Test

class ImportQuickToggleTest {

    @Test
    fun longPressSkipsAnyChosenExercise() {
        assertEquals(ExerciseChoice.Skip, quickToggleChoice(ExerciseChoice.Library(7), ExerciseMatch.None))
        assertEquals(ExerciseChoice.Skip, quickToggleChoice(ExerciseChoice.CreateCustom, ExerciseMatch.None))
        assertEquals(ExerciseChoice.Skip, quickToggleChoice(null, ExerciseMatch.None))
    }

    @Test
    fun longPressOnASkippedExerciseRestoresTheImportersOwnChoice() {
        assertEquals(ExerciseChoice.CreateCustom, quickToggleChoice(ExerciseChoice.Skip, ExerciseMatch.None))
        assertEquals(ExerciseChoice.Library(3), quickToggleChoice(ExerciseChoice.Skip, ExerciseMatch.Exact(3)))
        assertEquals(ExerciseChoice.Library(9), quickToggleChoice(ExerciseChoice.Skip, ExerciseMatch.Suggested(9, 0.8)))
    }
}
