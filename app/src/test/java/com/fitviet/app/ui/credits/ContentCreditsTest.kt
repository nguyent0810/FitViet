package com.fitviet.app.ui.credits

import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The credits must match what ships: exercise visuals are drawn by FitViet's own motion engine, so no
 * exercise image files ship and no media credits list remains; every file a credits asset names exists.
 * Unit tests run with the :app module directory as the working directory.
 */
class ContentCreditsTest {

    private val res = File("src/main/res")
    private val creditsDir = File("src/main/assets/credits")

    @Test
    fun noExerciseDrawingsShip() {
        val old = res.walkTopDown().filter { it.isFile && OLD_PREFIX.containsMatchIn(it.name) }.map { it.path }.toList()
        assertTrue("retired exercise drawings still ship: ${old.take(10)}", old.isEmpty())
        assertFalse("drawable-nodpi only held the retired drawings", File(res, "drawable-nodpi").exists())
    }

    @Test
    fun noMediaCreditsListRemains() {
        assertFalse(File(creditsDir, "exercise_media.json").exists())
    }

    @Test
    fun everyCreditedFileShips() {
        val assets = creditsDir.listFiles { f -> f.name.endsWith(".json") }.orEmpty()
        assertTrue("credits assets missing", assets.isNotEmpty())
        assertTrue(File("src/main/assets/$SOUND_CREDITS_ASSET").exists())
        assets.forEach { asset ->
            val files = JSONObject(asset.readText()).getJSONArray("files")
            for (i in 0 until files.length()) {
                val path = files.getJSONObject(i).getString("file")
                assertTrue("${asset.name}: credited file $path does not ship", File("src/main", path).isFile)
            }
        }
    }

    @Test
    fun exerciseTextDataCreditIsKept() {
        assertTrue(FREE_EXERCISE_DB_NAME.contains("Unlicense"))
        assertTrue(FREE_EXERCISE_DB_URL.startsWith("https://"))
    }

    @Test
    fun ownMotionEngineLineExistsInBothLanguages() {
        listOf("values", "values-en").forEach { dir ->
            val text = File(res, "$dir/strings_r2_motion.xml").readText()
            assertTrue("$dir: credits_motion_body", "name=\"credits_motion_body\"" in text)
            assertEquals("$dir: credits_motion_title", 1, Regex("name=\"credits_motion_title\"").findAll(text).count())
        }
    }

    private companion object {
        val OLD_PREFIX = Regex("^(ek|wger|gen)_.*\\.(webp|png|jpg)$")
    }
}
