package com.fitviet.app.ui.exercise

import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.data.local.seed.ExerciseCatalog
import com.fitviet.app.data.local.seed.SeedData
import com.fitviet.app.ui.exercise.motion.MotionDerivation
import com.fitviet.app.ui.exercise.motion.MotionPatterns
import com.fitviet.app.ui.exercise.motion.MotionRow
import com.fitviet.app.ui.exercise.motion.MotionTestData
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The production wiring (ExerciseMedia.kt): every library row the app seeds reaches an animation through
 * [ExerciseMotion]'s path (entity → derivable entity → MotionRow → request → spec), and custom exercises
 * either derive or fall back cleanly.
 */
class ExerciseMotionWiringTest {

    private val seeded: List<ExerciseEntity> by lazy {
        val catalog = ExerciseCatalog.parse(File("src/main/assets/${ExerciseCatalog.ASSET_PATH}").readText())
        catalog.seedRows(SeedData.exercises)
    }

    private fun resolves(e: ExerciseEntity): Boolean {
        val row = MotionRow.of(ExerciseMotion.derivable(e)) ?: return false
        val req = MotionDerivation.resolve(row, MotionTestData.library.entries) ?: return false
        return runCatching { MotionPatterns.build(req) }.isSuccess
    }

    @Test
    fun `every seeded library exercise resolves to an animation`() {
        assertTrue("catalog unexpectedly small: ${seeded.size}", seeded.size >= 970)
        val missing = seeded.filterNot(::resolves).map { it.catalogKey ?: it.nameVi }
        assertTrue("${missing.size} seeded exercises would show the placeholder: ${missing.take(20)}", missing.isEmpty())
    }

    @Test
    fun `catalog rows keep their catalog key as cache key`() {
        val e = seeded.first()
        assertEquals(e.catalogKey, ExerciseMotion.keyOf(e))
        assertEquals(e, ExerciseMotion.derivable(e))
    }

    private fun custom(pattern: String = "", equipment: List<String> = emptyList()) = ExerciseEntity(
        nameVi = "Bài của tôi", nameEn = "Bài của tôi", gifAsset = "", primaryMuscle = "Đùi trước · chính",
        secondaryMuscles = emptyList(), equipment = "Tạ đòn", instructions = emptyList(),
        suggestedSetsMin = 3, suggestedSetsMax = 4, suggestedRepsMin = 8, suggestedRepsMax = 12, suggestedRestSeconds = 90,
        muscleGroupCode = "LEGS", movementType = "COMPOUND", difficultyCode = "BEGINNER", isCustom = true,
        movementPattern = pattern, equipmentCodes = equipment, uuid = "u-1", updatedAt = 42L,
    )

    @Test
    fun `a custom exercise gets a unique synthetic key that changes on edit`() {
        val c = custom()
        assertEquals("custom:u-1:42", ExerciseMotion.keyOf(c))
        assertNotEquals(ExerciseMotion.keyOf(c), ExerciseMotion.keyOf(c.copy(updatedAt = 43L)))
        val key = ExerciseMotion.derivable(c).catalogKey!!
        assertTrue("derivation key has no letters a keyword rule could match: $key", key.removePrefix("custom-").none { it.isLetter() })
        assertNotEquals(key, ExerciseMotion.derivable(c.copy(updatedAt = 43L)).catalogKey)
        assertNotEquals(key, ExerciseMotion.derivable(c.copy(uuid = "u-2")).catalogKey)
    }

    @Test
    fun `a custom exercise with a movement pattern is derived`() {
        assertTrue(resolves(custom(pattern = "SQUAT", equipment = listOf("BARBELL"))))
    }

    @Test
    fun `a custom exercise without a movement pattern falls back to the placeholder`() {
        assertNull(MotionRow.of(ExerciseMotion.derivable(custom())))
    }

    @Test
    fun `camera presets pick the authored view as the nearest one`() {
        assertEquals(MotionAngle.QUARTER, MotionAngle.nearest(30f))
        assertEquals("authored ~22° views read as 3/4", MotionAngle.QUARTER, MotionAngle.nearest(22f))
        assertEquals(MotionAngle.SIDE, MotionAngle.nearest(10f))
        assertEquals(MotionAngle.FRONT, MotionAngle.nearest(80f))
        assertNull("the authored preset renders the authored yaw", MotionAngle.yawFor(MotionAngle.QUARTER, 30f))
        assertEquals(90f, MotionAngle.yawFor(MotionAngle.FRONT, 30f))
        assertNotNull(MotionAngle.yawFor(MotionAngle.SIDE, 30f))
    }
}
