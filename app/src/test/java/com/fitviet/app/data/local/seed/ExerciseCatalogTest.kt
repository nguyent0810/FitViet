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
}
