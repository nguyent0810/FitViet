package com.fitviet.app.data.local.seed

import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.domain.BodyPosition
import com.fitviet.app.domain.CustomExerciseRules
import com.fitviet.app.domain.EquipmentType
import com.fitviet.app.domain.ExerciseDifficulty
import com.fitviet.app.domain.ExerciseInstructions
import com.fitviet.app.domain.GripType
import com.fitviet.app.domain.GripWidth
import com.fitviet.app.domain.Laterality
import com.fitviet.app.domain.MovementPattern
import com.fitviet.app.domain.MovementType
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.domain.MuscleInvolvement
import com.fitviet.app.domain.MuscleRegion
import com.fitviet.app.domain.StanceWidth
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * R2 library expansion — integrity of the bundled catalog (`assets/exercises/catalog.json`) as the
 * seeder sees it: the Kotlin seeds with their overlay applied plus the JSON-only exercises.
 */
class ExerciseCatalogTest {

    // Unit tests run with the module directory as working directory.
    private val catalog = ExerciseCatalog.parse(File("src/main/assets/${ExerciseCatalog.ASSET_PATH}").readText())
    private val rows = catalog.seedRows(SeedData.exercises)

    private fun problems(check: (ExerciseEntity) -> String?): List<String> =
        rows.mapNotNull { row -> check(row)?.let { "${row.nameVi}: $it" } }

    private fun assertNone(what: String, list: List<String>) =
        assertTrue("$what (${list.size}): ${list.take(15)}", list.isEmpty())

    @Test
    fun `the library has about a thousand exercises and keeps every Kotlin seed first, in order`() {
        assertTrue("was ${rows.size}", rows.size >= 900)
        assertEquals(SeedData.exercises.map { it.nameVi }, rows.take(SeedData.exercises.size).map { it.nameVi })
    }

    @Test
    fun `every Kotlin seed has an overlay`() {
        assertNone("seeds without overlay", SeedData.exercises.map { it.nameVi }.filter { it !in catalog.overlay })
        assertNone("overlay for unknown names", (catalog.overlay.keys - SeedData.exercises.map { it.nameVi }.toSet()).toList())
    }

    @Test
    fun `names and catalog keys are unique`() {
        fun dups(keys: List<String>) = keys.groupBy { it }.filterValues { it.size > 1 }.keys.toList()
        // Accents matter ("tạ đơn" vs "tạ đòn"); case and spacing do not.
        assertNone("duplicate nameVi", dups(rows.map { CustomExerciseRules.nameKey(it.nameVi) }))
        assertNone("duplicate nameEn", dups(rows.map { it.nameEn.trim().lowercase() }))
        assertNone("missing catalogKey", problems { if (it.catalogKey.isNullOrBlank()) "no key" else null })
        assertNone("duplicate catalogKey", dups(rows.map { it.catalogKey.orEmpty() }))
    }

    @Test
    fun `every exercise is fully classified`() {
        assertNone("classification", problems { e ->
            when {
                e.nameVi.isBlank() || e.nameEn.isBlank() -> "name"
                e.nameVi.length > CustomExerciseRules.MAX_NAME_LENGTH -> "nameVi too long"
                MovementPattern.fromCode(e.movementPattern) == null -> "pattern ${e.movementPattern}"
                MuscleGroup.entries.none { it.name == e.muscleGroupCode } -> "group"
                MovementType.entries.none { it.name == e.movementType } -> "mechanic"
                ExerciseDifficulty.entries.none { it.name == e.difficultyCode } -> "level"
                Laterality.entries.none { it.name == e.laterality } -> "laterality"
                BodyPosition.entries.none { it.name == e.bodyPosition } -> "position"
                e.equipmentCodes.isEmpty() || e.equipmentCodes.any { EquipmentType.fromCode(it) == null } -> "equipment ${e.equipmentCodes}"
                e.equipment.isBlank() -> "equipment text"
                e.gripType != null && GripType.entries.none { it.name == e.gripType } -> "grip"
                e.gripWidth != null && GripWidth.entries.none { it.name == e.gripWidth } -> "grip width"
                e.stanceWidth != null && StanceWidth.entries.none { it.name == e.stanceWidth } -> "stance"
                else -> null
            }
        })
    }

    @Test
    fun `muscles are valid, on the body map, and never primary and secondary at once`() {
        assertNone("muscles", problems { e ->
            val primary = e.primaryMuscle.substringBefore('·').trim()
            when {
                primary.isEmpty() -> "no primary"
                primary in e.secondaryMuscles -> "primary also secondary"
                e.secondaryMuscles.size != e.secondaryMuscles.toSet().size -> "duplicate secondary"
                !MuscleInvolvement.isValid(e.involvementPercents, e.secondaryMuscles.size) -> "involvement ${e.involvementPercents}"
                primary != "Toàn thân" && MuscleRegion.fromLabel(primary).isEmpty() -> "label '$primary' not on the body map"
                e.secondaryMuscles.any { it != "Toàn thân" && MuscleRegion.fromLabel(it).isEmpty() } -> "secondary label not on the body map"
                else -> null
            }
        })
    }

    @Test
    fun `instructions follow the template in both languages`() {
        assertNone("instructions", problems { e ->
            val vi = ExerciseInstructions.split(e.instructions)
            val en = ExerciseInstructions.split(e.instructionsEn)
            when {
                vi.setup == null || vi.breathing == null || vi.steps.isEmpty() || vi.mistakes.isEmpty() -> "vi template"
                en.setup == null || en.breathing == null || en.steps.isEmpty() || en.mistakes.isEmpty() -> "en template"
                e.instructionsEn.any { it.startsWith(ExerciseInstructions.MISTAKE_PREFIX) } -> "vi prefix in English"
                else -> null
            }
        })
    }

    @Test
    fun `no calorie, fat-loss or medical claims`() {
        val banned = listOf("kcal", "calo", "calorie", "đốt mỡ", "giảm mỡ", "giảm cân", "chữa", "điều trị", "burn fat", "fat burn", "weight loss", "cure", "cures", "calories", "burns fat")
            .map { Regex("(?<![\\p{L}])${Regex.escape(it)}(?![\\p{L}])") }
        assertNone("claims", problems { e ->
            val text = (e.instructions + e.instructionsEn).joinToString(" ").lowercase()
            banned.firstOrNull { it.containsMatchIn(text) }?.pattern
        })
    }

    @Test
    fun `variant families have one base, no orphans and distinct chip labels`() {
        val byKey = rows.associateBy { it.catalogKey }
        val families = rows.filter { it.familyKey != null }.groupBy { it.familyKey!! }
        val found = mutableListOf<String>()
        families.forEach { (family, members) ->
            val base = byKey[family]
            if (base == null || base.familyKey != family) found += "$family: base missing or not a member"
            if (members.size < 2) found += "$family: single member"
            for (labels in listOf(members.map { it.variantLabelVi }, members.map { it.variantLabelEn })) {
                if (labels.any { it.isNullOrBlank() }) found += "$family: missing label"
                if (labels.map { it?.lowercase() }.toSet().size != labels.size) found += "$family: duplicate label $labels"
            }
        }
        assertNone("families", found)
        assertNone("labels without family", problems { if (it.familyKey == null && (it.variantLabelVi != null || it.variantLabelEn != null)) "label" else null })
    }

    @Test
    fun `existing seeds stay plan eligible and most new entries stay out of generated plans`() {
        assertTrue(rows.take(SeedData.exercises.size).all { it.planEligible })
        assertTrue(catalog.exercises.count { !it.planEligible } > catalog.exercises.size / 2)
    }
    private fun row(key: String) = rows.first { it.catalogKey == key }
    private fun primary(e: ExerciseEntity) = e.primaryMuscle.substringBefore('·').trim()

    @Test
    fun `Kotlin seed renames and the catalog's former names agree`() {
        val overlayFormer = catalog.formerNames.filterKeys { name -> SeedData.exercises.any { it.nameVi == name } }
        assertEquals(SeedExerciseNames.FORMER_NAMES, overlayFormer)
        val current = rows.map { CustomExerciseRules.nameKey(it.nameVi) }.toSet()
        assertNone("former names still in use", catalog.formerNames.values.flatten().filter { CustomExerciseRules.nameKey(it) in current })
    }

    @Test
    fun `olympic lifts use the Vietnamese weightlifting names`() {
        // "cử giật" is the snatch, "cử đẩy" the clean & jerk; a clean on its own is "lật tạ".
        assertEquals("Cử giật (Snatch)", row("snatch").nameVi)
        assertEquals("Cử đẩy (Clean & Jerk)", row("clean-and-jerk").nameVi)
        assertNone("olympic naming", problems { e ->
            val key = e.catalogKey.orEmpty()
            val name = e.nameVi.lowercase()
            when {
                e.movementPattern != MovementPattern.OLYMPIC.name -> null
                "snatch" in key && "giật" !in name -> "snatch without giật"
                "snatch" !in key && "giật" in name -> "giật on a lift that is not a snatch"
                "clean" in key && "jerk" !in key && "lật" !in name -> "clean without lật"
                else -> null
            }
        })
    }

    @Test
    fun `the seated military press is a front press and nothing loads behind the neck`() {
        val press = row("seated-barbell-military-press")
        val split = ExerciseInstructions.split(press.instructions)
        assertTrue((listOf(split.setup.orEmpty()) + split.steps).none { "gáy" in it })
        assertTrue(press.nameVi.lowercase().let { "gáy" !in it && "neck" !in it })
        assertNone("behind-the-neck aliases", problems { e -> e.aliases.firstOrNull { "behind the neck" in it.lowercase() } })
        assertEquals(ExerciseDifficulty.INTERMEDIATE.name, press.difficultyCode)
    }

    @Test
    fun `tibialis, serratus and rotator cuff exercises use their own muscle labels`() {
        assertEquals("Cơ chày trước", primary(row("tibialis-raise")))
        listOf("cable-external-rotation", "band-external-rotation", "side-lying-dumbbell-external-rotation", "cable-internal-rotation", "band-internal-rotation")
            .forEach { assertEquals(it, "Cơ chóp xoay", primary(row(it))) }
        listOf("barbell-incline-shoulder-raise", "dumbbell-incline-shoulder-raise", "scapular-push-up")
            .forEach { assertEquals(it, "Cơ răng cưa trước", primary(row(it))) }
        assertTrue("Cơ chóp xoay" in row("face-pull").secondaryMuscles)
    }

    @Test
    fun `conventional deadlifts are hip-extensor primary with the lower back secondary, and stay in the back group`() {
        val conventional = listOf("barbell-deadlift", "dumbbell-deadlift", "deficit-deadlift", "axle-deadlift", "kettlebell-deadlift")
        conventional.forEach { key ->
            val e = row(key)
            assertTrue("$key primary ${e.primaryMuscle}", primary(e) in setOf("Mông", "Đùi sau"))
            assertTrue("$key lower back", "Lưng dưới" in e.secondaryMuscles)
        }
        // The group drives weekly volume by group, the library grouping and the generator: unchanged,
        // so those charts keep their history. Only the muscle map moves deadlift sets to the glutes.
        assertEquals(MuscleGroup.BACK.name, row("barbell-deadlift").muscleGroupCode)
        assertEquals(setOf(MuscleRegion.GLUTES), MuscleRegion.primaryOf(row("barbell-deadlift").primaryMuscle, row("barbell-deadlift").muscleGroupCode))
    }
}
