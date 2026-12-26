package com.fitviet.app.ui.credits

import com.fitviet.app.R
import com.fitviet.app.data.local.seed.CalisthenicsExerciseNames
import com.fitviet.app.data.local.seed.SeedExerciseNames
import com.fitviet.app.ui.exercise.exercisePhotosFor
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseMediaCreditsTest {

    private val sample = """
        {
          "version": 1,
          "licenses": {
            "CC BY-SA 4.0": {"name": "Attribution-ShareAlike 4.0", "url": "https://creativecommons.org/licenses/by-sa/4.0/"},
            "CC BY-SA 3.0": {"name": "Attribution-ShareAlike 3.0", "url": "https://creativecommons.org/licenses/by-sa/3.0/"}
          },
          "files": [
            {"file": "b.webp", "exercises": ["Squat"], "author": "Greg Priday (Everkinetic)", "authorUrl": null,
             "license": "CC BY-SA 4.0", "provider": "Everkinetic", "source": "https://example.org/b",
             "originalUrl": "https://example.org/b.png", "modified": true, "changes": "Cropped."},
            {"file": "a.webp", "exercises": ["Bench Press", "Incline Press"], "author": "Everkinetic", "authorUrl": "",
             "license": "CC BY-SA 3.0", "provider": "wger.de", "source": "https://example.org/a",
             "originalUrl": "https://example.org/a.png", "modified": true, "changes": "Cropped.", "note": "Series."},
            {"file": "c.webp", "exercises": ["Ab Rollout"], "author": "Greg Priday (Everkinetic)",
             "license": "CC BY-SA 4.0", "provider": "Everkinetic", "source": "https://example.org/c",
             "originalUrl": "https://example.org/c.png", "modified": false, "changes": ""}
          ]
        }
    """.trimIndent()

    @Test
    fun parse_readsEveryField() {
        val credits = ExerciseMediaCredits.parse(sample)
        assertEquals(2, credits.licenses.size)
        val a = credits.files.single { it.file == "a.webp" }
        assertEquals(listOf("Bench Press", "Incline Press"), a.exercises)
        assertEquals("Everkinetic", a.author)
        assertNull("blank authorUrl is treated as absent", a.authorUrl)
        assertEquals("CC BY-SA 3.0", a.licenseId)
        assertEquals("wger.de", a.provider)
        assertTrue(a.modified)
        assertEquals("Series.", a.note)
        assertNull(credits.files.single { it.file == "b.webp" }.note)
        assertFalse(credits.files.single { it.file == "c.webp" }.modified)
    }

    @Test
    fun groupedByLicense_ordersLicencesAndFiles() {
        val groups = ExerciseMediaCredits.parse(sample).groupedByLicense()
        assertEquals(listOf("CC BY-SA 3.0", "CC BY-SA 4.0"), groups.map { it.first.id })
        assertEquals("https://creativecommons.org/licenses/by-sa/4.0/", groups[1].first.url)
        assertEquals(listOf("c.webp", "b.webp"), groups[1].second.map { it.file })
    }

    @Test
    fun groupedByLicense_unknownLicenceFallsBackToItsId() {
        val json = sample.replace("\"license\": \"CC BY-SA 3.0\"", "\"license\": \"CC0 1.0\"")
        val group = ExerciseMediaCredits.parse(json).groupedByLicense().first { it.first.id == "CC0 1.0" }
        assertEquals("CC0 1.0", group.first.name)
    }

    // ---- The shipped asset, the shipped image files and the photo map must stay in sync. ----
    // Unit tests run with the :app module directory as the working directory.

    private val bundledCredits by lazy {
        ExerciseMediaCredits.parse(File("src/main/assets/$EXERCISE_MEDIA_CREDITS_ASSET").readText())
    }
    private val bundledImageFiles by lazy {
        File("src/main/res/drawable-nodpi").listFiles().orEmpty().map { it.name }.sorted()
    }

    @Test
    fun everyBundledImageHasExactlyOneCreditEntry() {
        val credited = bundledCredits.files.map { it.file }
        assertEquals("duplicate credit entries", credited.size, credited.toSet().size)
        assertEquals(bundledImageFiles, credited.sorted())
    }

    @Test
    fun everyCreditEntryIsCompleteAndOpenlyLicensed() {
        val allowed = setOf("CC0 1.0", "CC BY 4.0", "CC BY 3.0", "CC BY-SA 3.0", "CC BY-SA 4.0", OWN_WORK_LICENSE_ID)
        bundledCredits.files.forEach { credit ->
            assertTrue("${credit.file}: licence ${credit.licenseId}", credit.licenseId in allowed)
            assertTrue("${credit.file}: licence missing from table", credit.licenseId in bundledCredits.licenses)
            assertTrue("${credit.file}: author", credit.author.isNotBlank())
            assertTrue("${credit.file}: exercises", credit.exercises.isNotEmpty())
            if (credit.isOwnWork) {
                // FitViet's own drawings: generated files, named gen_*, credited to FitViet.
                assertTrue("${credit.file}: own work file name", credit.file.startsWith("gen_"))
                assertTrue("${credit.file}: own work author", credit.author.startsWith("FitViet"))
                assertTrue("${credit.file}: own work source", credit.source.isNotBlank())
            } else {
                assertTrue("${credit.file}: source", credit.source.startsWith("https://"))
                // Every third-party file was cropped/resized/converted; CC BY-SA requires saying so.
                assertTrue("${credit.file}: modified", credit.modified && credit.changes.isNotBlank())
                assertFalse("${credit.file}: gen_ is reserved for FitViet's own drawings", credit.file.startsWith("gen_"))
            }
            val text = "${credit.author} ${credit.source} ${credit.originalUrl} ${credit.provider}".lowercase()
            assertFalse("${credit.file}: free-exercise-db images must never ship", "free-exercise-db" in text || "yuhonas" in text)
        }
        bundledCredits.licenses.forEach { (id, license) ->
            if (id != OWN_WORK_LICENSE_ID) assertTrue(license.url.startsWith("https://"))
        }
    }

    @Test
    fun ownWork_isListedSeparatelyFromThirdPartyLicences() {
        val json = sample.replace(
            "\"files\": [",
            "\"files\": [{\"file\": \"gen_b_2.webp\", \"exercises\": [\"Plank\"], \"author\": \"FitViet (generated, own work)\", " +
                "\"license\": \"$OWN_WORK_LICENSE_ID\", \"provider\": \"FitViet\", \"source\": \"tools\", \"originalUrl\": \"\", " +
                "\"modified\": false, \"changes\": \"\"}, " +
                "{\"file\": \"gen_b_1.webp\", \"exercises\": [\"Plank\"], \"author\": \"FitViet (generated, own work)\", " +
                "\"license\": \"$OWN_WORK_LICENSE_ID\", \"provider\": \"FitViet\", \"source\": \"tools\", \"originalUrl\": \"\", " +
                "\"modified\": false, \"changes\": \"\"}, " +
                "{\"file\": \"gen_a_1.webp\", \"exercises\": [\"Burpee\"], \"author\": \"FitViet (generated, own work)\", " +
                "\"license\": \"$OWN_WORK_LICENSE_ID\", \"provider\": \"FitViet\", \"source\": \"tools\", \"originalUrl\": \"\", " +
                "\"modified\": false, \"changes\": \"\"},",
        )
        val credits = ExerciseMediaCredits.parse(json)
        assertEquals(listOf("CC BY-SA 3.0", "CC BY-SA 4.0"), credits.groupedByLicense().map { it.first.id })
        assertEquals(3, credits.ownWork().size)
        assertTrue(credits.ownWork().all { it.isOwnWork })
        assertEquals(listOf("Burpee", "Plank"), credits.ownWorkExercises())
    }

    @Test
    fun photoMapUsesOnlyCreditedImagesAndEveryImageIsUsed() {
        val drawableNames = R.drawable::class.java.fields.associate { it.getInt(null) to it.name }
        // W3-F skill-tree exercises keep their keys in CalisthenicsExerciseNames.
        val exerciseNames = listOf(SeedExerciseNames::class.java, CalisthenicsExerciseNames::class.java)
            .flatMap { holder -> holder.declaredFields.filter { it.type == String::class.java } }
            .map { it.isAccessible = true; it.get(null) as String }
        assertTrue(exerciseNames.size >= 250)
        val used = exerciseNames.flatMap { exercisePhotosFor(it) }.map { drawableNames.getValue(it) + ".webp" }.toSet()
        val credited = bundledCredits.files.map { it.file }.toSet()
        assertTrue("uncredited: ${used - credited}", credited.containsAll(used))
        assertEquals("unused image files", credited, used)
    }
}
