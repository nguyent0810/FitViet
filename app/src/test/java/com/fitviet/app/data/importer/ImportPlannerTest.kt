package com.fitviet.app.data.importer

import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.domain.WorkoutSessionSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportPlannerTest {
    private val day = 86_400_000L

    private fun workout(title: String, start: Long, vararg exercises: ImportedExercise, duration: Int = 3_600, end: Long? = start + duration * 1000L) =
        ImportedWorkout(title, start, end, duration, notes = null, exercises = exercises.toList())

    private val bench = ImportedExercise("Bench Press (Barbell)", listOf(ImportedSet(40.0, 10, true), ImportedSet(100.0, 5, false), ImportedSet(100.0, 5, false)))
    private val odd = ImportedExercise("Zercher Carry Variation", listOf(ImportedSet(null, 8, false)))
    private val parsed = ParsedImport(
        ImportSourceApp.HEVY,
        WeightUnit.KG,
        listOf(workout("Push", 10 * day, bench, odd), workout("Push", 12 * day, bench), workout("", 14 * day, odd)),
        skippedRows = 0,
    )

    @Test
    fun reviewListPutsUnmatchedFirstAndCountsSets() {
        val matcher = ExerciseMatcher(listOf(LibraryExercise(1, "Đẩy ngực tạ đòn", "Barbell Bench Press")))
        val items = ImportPlanner.reviewItems(parsed, matcher)
        assertEquals(listOf("Zercher Carry Variation", "Bench Press (Barbell)"), items.map { it.name })
        assertEquals(listOf(2, 6), items.map { it.setCount })
        assertEquals(ExerciseChoice.CreateCustom, ImportPlanner.defaultChoice(items[0].match))
        assertEquals(ExerciseChoice.Library(1), ImportPlanner.defaultChoice(items[1].match))
    }

    @Test
    fun buildsBackdatedFinishedSessions() {
        val batch = ImportPlanner.build(parsed, WeightUnit.KG, mapOf(bench.name to 1L, odd.name to 2L), emptySet(), "Buổi tập đã nhập", nowMillis = 99 * day)
        assertEquals(3, batch.sessions.size)
        val first = batch.sessions[0]
        assertEquals(WorkoutSessionSource.BACKDATED.name, first.session.source)
        assertEquals(10 * day + 3_600_000, first.session.completedAt)
        assertEquals(3_600, first.session.durationSeconds)
        assertEquals(1_000.0, first.session.totalVolumeKg, 0.0) // warm-up excluded
        assertEquals(listOf(0, 0, 0, 1), first.sets.map { it.exerciseOrder })
        assertEquals(listOf(0, 1, 2, 0), first.sets.map { it.setIndex })
        assertTrue(first.sets.all { it.isDone })
        assertEquals(0.0, first.sets[3].weightKg, 0.0) // bodyweight
        assertEquals("Buổi tập đã nhập", batch.sessions[2].session.dayLabel)
        assertEquals(8, batch.setCount)
    }

    @Test
    fun reimportSkipsExistingSessionsByStableUuid() {
        val ids = mapOf(bench.name to 1L, odd.name to 2L)
        val firstRun = ImportPlanner.build(parsed, WeightUnit.KG, ids, emptySet(), "x", 1L)
        val existing = firstRun.sessions.map { it.session.uuid }.toSet()
        val secondRun = ImportPlanner.build(parsed, WeightUnit.KG, ids, existing, "x", 2L)
        assertEquals(0, secondRun.sessions.size)
        assertEquals(3, secondRun.duplicates)
        // Set uuids are stable too, and distinct.
        val again = ImportPlanner.build(parsed, WeightUnit.KG, ids, emptySet(), "x", 3L)
        assertEquals(firstRun.sessions.flatMap { s -> s.sets.map { it.uuid } }, again.sessions.flatMap { s -> s.sets.map { it.uuid } })
        assertEquals(8, again.sessions.flatMap { s -> s.sets.map { it.uuid } }.toSet().size)
    }

    @Test
    fun sameStartDifferentTitleOrAppIsADifferentSession() {
        val a = workout("Push", 10 * day, bench)
        assertNotEquals(ImportPlanner.sessionUuid(ImportSourceApp.HEVY, a), ImportPlanner.sessionUuid(ImportSourceApp.HEVY, a.copy(title = "Pull")))
        assertNotEquals(ImportPlanner.sessionUuid(ImportSourceApp.HEVY, a), ImportPlanner.sessionUuid(ImportSourceApp.STRONG, a))
    }

    @Test
    fun skippedExercisesAndEmptyWorkouts() {
        val batch = ImportPlanner.build(parsed, WeightUnit.KG, mapOf(bench.name to 1L), emptySet(), "x", 1L)
        assertEquals(2, batch.sessions.size)
        assertEquals(1, batch.emptyWorkouts)
        assertTrue(batch.sessions.all { s -> s.sets.all { it.exerciseId == 1L } })
    }

    @Test
    fun poundsAreConvertedToKg() {
        assertEquals(61.23, ImportPlanner.toKg(135.0, WeightUnit.LB), 0.0)
        assertEquals(102.06, ImportPlanner.toKg(225.0, WeightUnit.LB), 0.0)
        assertEquals(62.5, ImportPlanner.toKg(62.5, WeightUnit.KG), 0.0)
        assertEquals(62.5, ImportPlanner.toKg(62.5, WeightUnit.UNKNOWN), 0.0)
        assertEquals(0.0, ImportPlanner.toKg(null, WeightUnit.LB), 0.0)
        val lb = parsed.copy(workouts = listOf(workout("Push", day, ImportedExercise("B", listOf(ImportedSet(225.0, 5, false))))))
        val batch = ImportPlanner.build(lb, WeightUnit.LB, mapOf("B" to 1L), emptySet(), "x", 1L)
        assertEquals(102.06, batch.sessions[0].sets[0].weightKg, 0.0)
    }

    @Test
    fun missingEndTimeFallsBackToDuration() {
        val w = workout("Strong", day, bench, duration = 2_700, end = null)
        val batch = ImportPlanner.build(parsed.copy(workouts = listOf(w)), WeightUnit.KG, mapOf(bench.name to 1L), emptySet(), "x", 1L)
        assertEquals(day + 2_700_000, batch.sessions[0].session.completedAt)
    }

    @Test
    fun muscleGroupGuesses() {
        assertEquals(MuscleGroup.CHEST, ImportPlanner.guessMuscleGroup("Svend Press (Plate) Chest"))
        assertEquals(MuscleGroup.BICEPS, ImportPlanner.guessMuscleGroup("Spider Curl (Dumbbell)"))
        assertEquals(MuscleGroup.LEGS, ImportPlanner.guessMuscleGroup("Leg Curl (Machine)"))
        assertEquals(MuscleGroup.BACK, ImportPlanner.guessMuscleGroup("Meadows Row"))
        assertEquals(MuscleGroup.GLUTEUS, ImportPlanner.guessMuscleGroup("Hip Thrust (Machine)"))
        assertEquals(MuscleGroup.FUNCTIONAL, ImportPlanner.guessMuscleGroup("Zercher Carry Variation"))
    }
}
