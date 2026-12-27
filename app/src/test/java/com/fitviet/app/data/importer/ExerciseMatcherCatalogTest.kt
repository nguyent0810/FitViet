package com.fitviet.app.data.importer

import com.fitviet.app.data.local.seed.ExerciseCatalog
import com.fitviet.app.data.local.seed.SeedData
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * R2 fix — Hevy/Strong names matched against the real library (Kotlin seeds + bundled catalog), the
 * way [WorkoutImporter] builds it, for the names that used to land on the wrong exercise.
 */
class ExerciseMatcherCatalogTest {

    // Unit tests run with the module directory as working directory.
    private val rows = ExerciseCatalog.parse(File("src/main/assets/${ExerciseCatalog.ASSET_PATH}").readText())
        .seedRows(SeedData.exercises)
        .mapIndexed { i, e -> e.copy(id = i + 1L) }
    private val matcher = ExerciseMatcher(rows.map { LibraryExercise(it.id, it.nameVi, it.nameEn, it.aliases) })

    private fun keyOf(match: ExerciseMatch): String? = when (match) {
        is ExerciseMatch.Exact -> rows.first { it.id == match.exerciseId }.catalogKey
        else -> null
    }

    private fun assertMatches(imported: String, expectedKey: String) =
        assertEquals(imported, expectedKey, keyOf(matcher.match(imported)))

    @Test
    fun `Air Bike is the fan bike, the bicycle crunch keeps its own names`() {
        assertMatches("Air Bike", "fan-air-bike")
        assertMatches("Assault Bike", "fan-air-bike")
        assertMatches("Fan Bike", "fan-air-bike")
        assertMatches("Bicycle Crunch", "air-bike")
        assertMatches("Bicycle Crunches", "air-bike")
        val fanBike = rows.first { it.catalogKey == "fan-air-bike" }
        assertEquals("CARDIO", fanBike.movementPattern)
        assertEquals("CARDIO", fanBike.muscleGroupCode)
        assertTrue(fanBike.equipmentCodes.first() == "STATIONARY_BIKE")
    }

    @Test
    fun `kettlebell deadlift is the conventional one, sumo keeps its own name`() {
        assertMatches("Kettlebell Deadlift", "kettlebell-deadlift")
        assertMatches("Deadlift (Kettlebell)", "kettlebell-deadlift")
        assertMatches("Sumo Deadlift (Kettlebell)", "kettlebell-sumo-deadlift")
    }

    @Test
    fun `specific variants win over the generic exercise`() {
        assertMatches("Deadlift (Trap Bar)", "trap-bar-deadlift")
        assertMatches("Squat (Smith Machine)", "smith-machine-squat")
        assertMatches("Bench Press (Smith Machine)", "smith-machine-bench-press")
        assertMatches("Shoulder Press (Machine)", "machine-shoulder-press")
        assertMatches("Romanian Deadlift (Dumbbell)", "dumbbell-romanian-deadlift")
        assertMatches("Overhead Press (Barbell)", "standing-military-press")
        assertMatches("Push Jerk (Barbell)", "power-jerk")
        assertMatches("Muscle Up", "bar-muscle-up")
        assertMatches("Clap Push Up", "plyo-push-up")
        assertMatches("Plyo Push Up", "plyometric-push-up")
    }

    @Test
    fun `behind-the-neck names no longer land on the front seated press`() {
        assertTrue(keyOf(matcher.match("Behind the Neck Press")) != "seated-barbell-military-press")
    }

    @Test
    fun `every built-in alias target is an exercise of the library`() {
        val names = rows.map { ExerciseMatcher.tokens(it.nameEn) }.toSet()
        val missing = ExerciseMatcher.ALIAS_SOURCE.values.filter { ExerciseMatcher.tokens(it) !in names }
        assertTrue("alias targets missing from the library: $missing", missing.isEmpty())
    }

    @Test
    fun `no alias belongs to two exercises`() {
        val owners = rows.flatMap { row -> row.aliases.map { ExerciseMatcher.tokens(it) to row.catalogKey } }
            .groupBy({ it.first }, { it.second })
            .filterValues { it.toSet().size > 1 }
        assertTrue("shared aliases: $owners", owners.isEmpty())
    }
}
