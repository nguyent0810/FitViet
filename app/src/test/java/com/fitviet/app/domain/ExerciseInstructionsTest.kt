package com.fitviet.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ExerciseInstructionsTest {

    @Test
    fun `split separates marked mistakes from steps and keeps their order`() {
        val split = ExerciseInstructions.split(
            listOf(
                "Bước 1",
                ExerciseInstructions.mistake("Võng hông."),
                "Bước 2",
                ExerciseInstructions.mistake("Nín thở."),
            ),
        )
        assertEquals(listOf("Bước 1", "Bước 2"), split.steps)
        assertEquals(listOf("Võng hông.", "Nín thở."), split.mistakes)
    }

    @Test
    fun `instructions without the marker are all steps`() {
        val split = ExerciseInstructions.split(listOf("A", "B"))
        assertEquals(listOf("A", "B"), split.steps)
        assertEquals(emptyList<String>(), split.mistakes)
    }

    @Test
    fun `a marker with no text is dropped`() {
        assertEquals(emptyList<String>(), ExerciseInstructions.split(listOf(ExerciseInstructions.MISTAKE_PREFIX)).mistakes)
    }
}
