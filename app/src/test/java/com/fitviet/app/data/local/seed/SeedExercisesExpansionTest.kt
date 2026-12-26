package com.fitviet.app.data.local.seed

import com.fitviet.app.domain.ExerciseInstructions
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.domain.CustomExerciseRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** P1-7 — the expanded library is ~250+ exercises with unique stable keys and complete content. */
class SeedExercisesExpansionTest {

    private val all = SeedData.exercises
    private val added = SeedExercisesExpansion.exercises

    @Test
    fun `the library has at least 250 exercises`() {
        assertTrue("was ${all.size}", all.size >= 250)
        assertEquals(155 + added.size, all.size)
    }

    @Test
    fun `nameVi is unique ignoring case, because the seeder matches by it`() {
        // Accents matter: "tạ đơn" (dumbbell) and "tạ đòn" (barbell) are different exercises.
        val keys = all.map { CustomExerciseRules.nameKey(it.nameVi) }
        val duplicates = keys.groupBy { it }.filterValues { it.size > 1 }.keys
        assertTrue("duplicate names: $duplicates", duplicates.isEmpty())
        val enDuplicates = all.map { it.nameEn.lowercase() }.groupBy { it }.filterValues { it.size > 1 }.keys
        assertTrue("duplicate English names: $enDuplicates", enDuplicates.isEmpty())
    }

    @Test
    fun `every added exercise has steps, common mistakes and sane suggestions`() {
        added.forEach { exercise ->
            val split = ExerciseInstructions.split(exercise.instructions)
            assertTrue("${exercise.nameEn}: steps", split.steps.size >= 3)
            assertTrue("${exercise.nameEn}: mistakes", split.mistakes.isNotEmpty())
            assertTrue("${exercise.nameEn}: sets", exercise.suggestedSetsMin in 1..exercise.suggestedSetsMax)
            assertTrue("${exercise.nameEn}: reps", exercise.suggestedRepsMin in 1..exercise.suggestedRepsMax)
            assertTrue("${exercise.nameEn}: equipment", exercise.equipment.isNotBlank())
            assertTrue("${exercise.nameEn}: group", MuscleGroup.entries.any { it.name == exercise.muscleGroupCode })
        }
    }

    @Test
    fun `every SeedExerciseNames constant is a seeded exercise`() {
        val names = all.map { it.nameVi }.toSet()
        val constants = SeedExerciseNames::class.java.declaredFields
            .filter { it.type == String::class.java }
            .map { it.isAccessible = true; it.get(null) as String }
        assertTrue("constants without an exercise: ${constants - names}", names.containsAll(constants))
    }

    @Test
    fun `bodyweight training covers legs, back, chest, shoulders and core`() {
        val bodyweightGroups = all.filter { it.equipment == "Không thiết bị" }.map { it.muscleGroupCode }.toSet()
        listOf(MuscleGroup.LEGS, MuscleGroup.BACK, MuscleGroup.CHEST, MuscleGroup.DELTOIDS, MuscleGroup.ABS, MuscleGroup.GLUTEUS)
            .forEach { assertTrue("$it", it.name in bodyweightGroups) }
    }
}
