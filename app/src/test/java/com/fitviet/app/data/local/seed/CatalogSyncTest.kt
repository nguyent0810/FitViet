package com.fitviet.app.data.local.seed

import com.fitviet.app.data.local.entity.ExerciseEntity
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * R2 fix — controlled renames by catalog key / former name ([CatalogSync]): upgrading an install
 * seeded under the old names (v29 without catalog keys, v30 with them) renames the existing rows in
 * place — same id, uuid and updatedAt, so set logs and every chart that joins on the id keep their
 * history — and never inserts a second row for a renamed exercise.
 */
class CatalogSyncTest {

    // Unit tests run with the module directory as working directory.
    private val catalog = ExerciseCatalog.parse(File("src/main/assets/${ExerciseCatalog.ASSET_PATH}").readText())
    private val rows = catalog.seedRows(SeedData.exercises)
    private val formerNames = CatalogSync.formerNames(catalog)
    private val renamedKeys = rows.filter { formerNames.containsKey(it.nameVi) }.map { it.catalogKey!! }.toSet()

    /** The name a row had before the renames (the first former name), else its current name. */
    private fun oldName(row: ExerciseEntity) = formerNames[row.nameVi]?.first() ?: row.nameVi

    /** A v29 install: the Kotlin seeds only, old names, no v30 catalog columns. */
    private fun v29Install(): List<ExerciseEntity> = SeedData.exercises.mapIndexed { i, seed ->
        seed.copy(id = i + 1L, nameVi = oldName(seed), uuid = "u${i + 1}", updatedAt = 1_000L + i)
    }

    /** A v30 install seeded by the first R2 catalog: every row keyed, old names. */
    private fun v30Install(): List<ExerciseEntity> = rows
        .filter { it.catalogKey !in NEW_IN_THIS_FIX }
        .mapIndexed { i, row -> row.copy(id = i + 1L, nameVi = oldName(row), uuid = "u${i + 1}", updatedAt = 1_000L + i) }

    /** Applies [plan] the way the seeder does: inserts get fresh ids, updates replace by id. */
    private fun apply(db: List<ExerciseEntity>, plan: CatalogSync.Plan): List<ExerciseEntity> {
        val byId = db.associateBy { it.id }.toMutableMap()
        plan.updates.forEach { byId[it.id] = it }
        var next = (db.maxOfOrNull { it.id } ?: 0L) + 1
        plan.inserts.forEach { byId[next] = it.copy(id = next, uuid = "new$next"); next++ }
        return byId.values.sortedBy { it.id }
    }

    private fun assertRenamedInPlace(before: List<ExerciseEntity>, after: List<ExerciseEntity>) {
        val beforeById = before.associateBy { it.id }
        renamedKeys.forEach { key ->
            val matching = after.filter { it.catalogKey == key }
            assertEquals("rows for $key", 1, matching.size)
            val row = matching.single()
            val old = beforeById[row.id] ?: return@forEach // a JSON-only exercise a v29 install never had
            assertEquals("$key keeps its uuid", old.uuid, row.uuid)
            assertEquals("$key is not an edit", old.updatedAt, row.updatedAt)
            assertEquals(rows.first { it.catalogKey == key }.nameVi, row.nameVi)
        }
        val names = after.filterNot { it.isCustom }.map { it.nameVi }
        assertEquals("duplicate names after upgrade", names.size, names.toSet().size)
        val keys = after.mapNotNull { it.catalogKey }
        assertEquals("duplicate keys after upgrade", keys.size, keys.toSet().size)
        assertEquals(rows.size, after.count { !it.isCustom })
    }

    @Test
    fun `the fix renames Kotlin seeds and JSON-only exercises`() {
        assertTrue(renamedKeys.containsAll(listOf("clean", "snatch", "clean-and-jerk", "hang-clean", "seated-barbell-military-press", "power-clean", "power-snatch")))
    }

    @Test
    fun `a v29 install is renamed in place and only receives the JSON-only exercises`() {
        val before = v29Install()
        val plan = CatalogSync.plan(before, rows, formerNames, refreshContent = true)

        assertEquals(catalog.exercises.map { it.catalogKey }, plan.inserts.map { it.catalogKey })
        val after = apply(before, plan)
        assertRenamedInPlace(before, after)
        // Every v29 row is still there under its id (history joins on it).
        assertEquals(before.map { it.id }, after.take(before.size).map { it.id })
        assertEquals(SeedExerciseNames.FUNC_SNATCH, after.first { it.id == before.first { b -> b.nameVi == "Cử tạ thẳng (Snatch)" }.id }.nameVi)
    }

    @Test
    fun `a v30 install is renamed in place and only receives the exercises added by the fix`() {
        val before = v30Install()
        val plan = CatalogSync.plan(before, rows, formerNames, refreshContent = true)

        assertEquals(NEW_IN_THIS_FIX, plan.inserts.map { it.catalogKey }.toSet())
        val after = apply(before, plan)
        assertRenamedInPlace(before, after)
        assertEquals(before.map { it.id }, after.take(before.size).map { it.id })
    }

    @Test
    fun `a second pass writes nothing`() {
        for (install in listOf(v29Install(), v30Install())) {
            val once = apply(install, CatalogSync.plan(install, rows, formerNames, refreshContent = true))
            val again = CatalogSync.plan(once, rows, formerNames, refreshContent = true)
            assertTrue("inserts ${again.inserts.map { it.nameVi }}, updates ${again.updates.map { it.nameVi }}", again.isEmpty)
        }
    }

    @Test
    fun `without the catalog asset only the Kotlin seed renames apply and nothing is duplicated`() {
        val before = v30Install()
        val kotlinFormer = CatalogSync.formerNames(null)
        val plan = CatalogSync.plan(before, SeedData.exercises, kotlinFormer, refreshContent = false)

        assertTrue(plan.inserts.map { it.nameVi }.toString(), plan.inserts.isEmpty())
        assertEquals(SeedExerciseNames.FORMER_NAMES.keys, plan.updates.map { it.nameVi }.toSet())
        plan.updates.forEach { updated ->
            val old = before.first { it.id == updated.id }
            assertEquals(old.copy(nameVi = updated.nameVi), updated) // nothing but the name changes
        }
    }

    @Test
    fun `custom exercises are never claimed, renamed or rewritten, even under an old seed name`() {
        val custom = ExerciseEntity(
            id = 9_000, nameVi = "Cử tạ thẳng (Snatch)", nameEn = "Cử tạ thẳng (Snatch)", gifAsset = "", primaryMuscle = "Vai · chính",
            secondaryMuscles = emptyList(), equipment = "Tạ đòn", instructions = emptyList(), suggestedSetsMin = 3, suggestedSetsMax = 3,
            suggestedRepsMin = 5, suggestedRepsMax = 5, suggestedRestSeconds = 90, muscleGroupCode = "FUNCTIONAL", movementType = "COMPOUND",
            difficultyCode = "ADVANCED", isCustom = true, uuid = "custom", updatedAt = 7,
        )
        // An install that never had the seed snatch (it is renamed away) but has a custom one with its old name.
        val before = v30Install().filterNot { it.catalogKey == "snatch" } + custom
        val plan = CatalogSync.plan(before, rows, formerNames, refreshContent = true)

        assertTrue(plan.updates.none { it.id == custom.id })
        assertTrue(plan.inserts.any { it.catalogKey == "snatch" })
    }

    @Test
    fun `a name match never takes a row that belongs to another catalog key`() {
        val before = v30Install().map { if (it.catalogKey == "clean") it.copy(nameVi = SeedExerciseNames.FUNC_SNATCH) else it }
            .filterNot { it.catalogKey == "snatch" }
        val plan = CatalogSync.plan(before, rows, formerNames, refreshContent = true)

        assertTrue(plan.inserts.any { it.catalogKey == "snatch" })
        // The clean row keeps its (unexpected) name: it is not one of the clean's former names.
        assertTrue(plan.updates.filter { it.catalogKey == "clean" }.all { it.nameVi == SeedExerciseNames.FUNC_SNATCH })
    }

    @Test
    fun `program files exported before a rename resolve to the renamed exercise`() {
        SeedExerciseNames.FORMER_NAMES.forEach { (current, former) ->
            former.forEach { assertEquals(current, SeedExerciseNames.CURRENT_NAME_BY_FORMER[it]) }
        }
    }

    private companion object {
        /** Exercises this fix adds (not in a v30 install yet). */
        val NEW_IN_THIS_FIX = setOf("kettlebell-deadlift", "scapular-push-up")
    }
}
