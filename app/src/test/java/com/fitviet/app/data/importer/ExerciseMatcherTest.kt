package com.fitviet.app.data.importer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseMatcherTest {
    private val names = listOf(
        "Barbell Bench Press", "Lateral Raise", "Wide-Grip Lat Pulldown", "Pullups", "Chin-Up", "Barbell Squat",
        "Leg Press", "Romanian Deadlift", "Hammer Curls", "Triceps Pushdown - Rope Attachment", "Bent Over Barbell Row",
        "Barbell Deadlift", "Dumbbell Bicep Curl", "Barbell Curl", "Farmer's Walk", "Incline Dumbbell Press",
        "Lying Leg Curls", "Dumbbell Shoulder Press", "Standing Calf Raises", "Crunches", "Dumbbell Flyes",
    )
    private val library = names.mapIndexed { i, n -> LibraryExercise(id = i + 1L, nameVi = "VI $n", nameEn = n) }
    private val matcher = ExerciseMatcher(library)
    private fun id(name: String) = library.first { it.nameEn == name }.id

    private fun assertExact(imported: String, expected: String) =
        assertEquals(imported, ExerciseMatch.Exact(id(expected)), matcher.match(imported))

    @Test
    fun wordOrderAndBracketedEquipment() {
        assertExact("Bench Press (Barbell)", "Barbell Bench Press")
        assertExact("Squat (Barbell)", "Barbell Squat")
        assertExact("Deadlift (Barbell)", "Barbell Deadlift")
        assertExact("Bent Over Row (Barbell)", "Bent Over Barbell Row")
        assertExact("Bicep Curl (Dumbbell)", "Dumbbell Bicep Curl")
    }

    @Test
    fun equipmentIgnoredWhenLibraryNameHasNone() {
        assertExact("Lateral Raise (Dumbbell)", "Lateral Raise")
        assertExact("Leg Press (Machine)", "Leg Press")
        assertExact("Romanian Deadlift (Barbell)", "Romanian Deadlift")
        assertExact("Hammer Curl (Dumbbell)", "Hammer Curls")
    }

    @Test
    fun pluralsJoinedWordsAndPunctuation() {
        assertExact("Pull Up", "Pullups")
        assertExact("pull-up", "Pullups")
        assertExact("Chin Up", "Chin-Up")
        assertExact("Farmers Walk", "Farmer's Walk")
        assertExact("Crunch", "Crunches")
        assertExact("  BENCH   press (barbell) ", "Barbell Bench Press")
    }

    @Test
    fun aliases() {
        assertExact("Lat Pulldown (Cable)", "Wide-Grip Lat Pulldown")
        assertExact("Overhead Press (Dumbbell)", "Dumbbell Shoulder Press")
        assertExact("Bicep Curl (Barbell)", "Barbell Curl")
        assertExact("Triceps Rope Pushdown", "Triceps Pushdown - Rope Attachment")
        assertExact("Incline Bench Press (Dumbbell)", "Incline Dumbbell Press")
        assertExact("Chest Fly (Dumbbell)", "Dumbbell Flyes")
        assertExact("Calf Raise (Standing)", "Standing Calf Raises")
        assertExact("Leg Curl (Lying)", "Lying Leg Curls")
    }

    @Test
    fun differentEquipmentNeverMatchesExactly() {
        val match = matcher.match("Bench Press (Dumbbell)")
        assertTrue(match.toString(), match !is ExerciseMatch.Exact)
    }

    @Test
    fun closeNamesAreSuggested() {
        val match = matcher.match("Close Grip Lat Pulldown")
        assertTrue(match.toString(), match is ExerciseMatch.Suggested && match.exerciseId == id("Wide-Grip Lat Pulldown"))
    }

    @Test
    fun unrelatedNamesDoNotMatch() {
        assertEquals(ExerciseMatch.None, matcher.match("Zercher Carry Variation"))
        assertEquals(ExerciseMatch.None, matcher.match("()"))
    }

    @Test
    fun customExerciseMatchesByItsOwnName() {
        val withCustom = ExerciseMatcher(library + LibraryExercise(999, "Zercher Carry Variation", "Zercher Carry Variation"))
        assertEquals(ExerciseMatch.Exact(999), withCustom.match("Zercher Carry Variation"))
    }

    @Test
    fun vietnameseNamesWithAccentsAreComparable() {
        val vi = ExerciseMatcher(listOf(LibraryExercise(5, "Đẩy ngực tạ đòn", "Barbell Bench Press")))
        assertEquals(ExerciseMatch.Exact(5), vi.match("day nguc ta don"))
    }

    @Test
    fun `R2 aliases of a library exercise match exactly, but never over another exercise's own name`() {
        val lib = listOf(
            LibraryExercise(1, "Squat ngồi bục tạ đòn", "Barbell Box Squat", aliases = listOf("Box Squat", "Barbell Squat")),
            LibraryExercise(2, "Squat tạ đòn", "Barbell Squat"),
        )
        val m = ExerciseMatcher(lib)
        assertEquals(ExerciseMatch.Exact(1), m.match("Box Squat"))
        assertEquals(ExerciseMatch.Exact(2), m.match("Squat (Barbell)"))
    }
}
