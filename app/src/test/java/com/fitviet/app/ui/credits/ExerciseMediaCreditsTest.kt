package com.fitviet.app.ui.credits

import com.fitviet.app.R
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
        val allowed = setOf("CC0 1.0", "CC BY 4.0", "CC BY 3.0", "CC BY-SA 3.0", "CC BY-SA 4.0")
        bundledCredits.files.forEach { credit ->
            assertTrue("${credit.file}: licence ${credit.licenseId}", credit.licenseId in allowed)
            assertTrue("${credit.file}: licence missing from table", credit.licenseId in bundledCredits.licenses)
            assertTrue("${credit.file}: author", credit.author.isNotBlank())
            assertTrue("${credit.file}: source", credit.source.startsWith("https://"))
            assertTrue("${credit.file}: exercises", credit.exercises.isNotEmpty())
            // Every file was cropped/resized/converted; CC BY-SA requires saying so.
            assertTrue("${credit.file}: modified", credit.modified && credit.changes.isNotBlank())
            val text = "${credit.author} ${credit.source} ${credit.originalUrl} ${credit.provider}".lowercase()
            assertFalse("${credit.file}: free-exercise-db images must never ship", "free-exercise-db" in text || "yuhonas" in text)
        }
        bundledCredits.licenses.values.forEach { assertTrue(it.url.startsWith("https://")) }
    }

    @Test
    fun photoMapUsesOnlyCreditedImagesAndEveryImageIsUsed() {
        val drawableNames = R.drawable::class.java.fields.associate { it.getInt(null) to it.name }
        val exerciseNames = SeedExerciseNames::class.java.declaredFields
            .filter { it.type == String::class.java }
            .map { it.isAccessible = true; it.get(null) as String }
        assertTrue(exerciseNames.size >= 155)
        val used = exerciseNames.flatMap { exercisePhotosFor(it) }.map { drawableNames.getValue(it) + ".webp" }.toSet()
        val credited = bundledCredits.files.map { it.file }.toSet()
        assertTrue("uncredited: ${used - credited}", credited.containsAll(used))
        assertEquals("unused image files", credited, used)
    }
}
