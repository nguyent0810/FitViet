package com.fitviet.app.ui.exercise.motion

import com.fitviet.app.data.local.seed.SeedData
import com.fitviet.app.data.local.seed.ExerciseCatalog
import java.io.File
import com.fitviet.app.domain.MuscleRegion
import kotlin.math.abs
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * The quality gate for authored animations: every shipped entry parses and resolves to a spec, and
 * every spec stays anatomically possible and physically consistent on every frame of its loop.
 */
class MotionSpecsTest {

    private val entries = MotionTestData.entries()
    private val runtimes = entries.associate { it.request.id to MotionRuntime(MotionPatterns.build(it.request)) }
    private fun rt(id: String) = runtimes.getValue(id)

    /** 120 samples per loop: finer than the 60 fps a 2 s loop is drawn at. */
    private fun samples(rt: MotionRuntime, n: Int = 120) = (0 until n).map { rt.clip.cycleSeconds * it / n }

    @Test
    fun `the twelve phase-1 exercises are keyed by real catalog keys`() {
        val catalog = ExerciseCatalog.parse(File("src/main/assets/${ExerciseCatalog.ASSET_PATH}").readText())
        val rows = catalog.seedRows(SeedData.exercises).associateBy { it.catalogKey }
        val required = listOf(
            "barbell-squat", "barbell-deadlift", "barbell-bench-press", "pullups", "plank", "dumbbell-lunges",
            "barbell-hip-thrust", "dumbbell-bicep-curl", "standing-military-press", "bent-over-barbell-row", "burpee", "cable-fly",
        )
        val keys = entries.map { it.key }
        for (k in required) assertTrue("no animation for '$k'", k in keys)
        assertEquals("duplicate key", keys.size, keys.toSet().size)
        for (e in entries) {
            val row = rows[e.key]
            assertNotNull("'${e.key}' is not a catalog key", row)
            assertEquals("${e.key}: nameVi", row!!.nameVi, e.nameVi)
            assertEquals("${e.key}: pattern", row.movementPattern, e.request.pattern.name)
            // The template's position must agree with the library's (a standing press is not a seated one).
            val libPosition = row.bodyPosition
            if (libPosition.isNotEmpty() && e.request.position != null) {
                val ok = libPosition == e.request.position.name
                assertTrue("${e.key}: library says $libPosition, animation is ${e.request.position}", ok)
            }
        }
    }

    @Test
    fun `every entry resolves to a spec whose steps, keyframes and loop are consistent`() {
        for ((id, rt) in runtimes) {
            val spec = rt.spec
            assertTrue("$id has no cycle", spec.cycleSeconds > 0.5f)
            assertTrue("$id: muscles", spec.primary.isNotEmpty())
            // The loop closes without a jump at the seam.
            val a = PoseSolver.solve(rt.clip.poseAt(0f), spec.equipment)
            val b = PoseSolver.solve(rt.clip.poseAt(spec.cycleSeconds - 1e-4f), spec.equipment)
            assertTrue("$id jumps at the loop seam", a.head.distanceTo(b.head) < 0.5f && a.pelvis.distanceTo(b.pelvis) < 0.5f)
        }
    }

    @Test
    fun `no frame of any animation breaks a joint limit, misses a contact or sinks into the floor`() {
        val problems = ArrayList<String>()
        for ((id, rt) in runtimes) {
            for (t in samples(rt)) {
                val pose = rt.clip.poseAt(t)
                val v = JointLimits.violations(pose, PoseSolver.solve(pose, rt.spec.equipment))
                if (v.isNotEmpty()) problems += "$id @${"%.2f".format(t)}s: ${v.joinToString()}"
            }
        }
        if (problems.isNotEmpty()) fail(problems.take(20).joinToString("\n"))
    }

    @Test
    fun `motion is smooth - no jumps or spikes between consecutive 60 fps frames`() {
        for ((id, rt) in runtimes) {
            val dt = 1f / 60f
            val n = (rt.clip.cycleSeconds / dt).toInt()
            val frames = (0..n + 1).map { rt.clip.skeletonAt(it * dt) }
            for (limb in Limb.entries) {
                val d = (1 until frames.size).map { frames[it - 1].limb(limb).end.distanceTo(frames[it].limb(limb).end) }
                for (i in d.indices) {
                    // A pop is a frame that moves far more than both neighbours (fast moves like a jump's
                    // arm swing ramp up over several frames); 15 cm per frame (9 m/s) is never plausible.
                    val neighbours = maxOf(d.getOrElse(i - 1) { d[i] }, d.getOrElse(i + 1) { d[i] })
                    assertTrue("$id ${limb.name} pops ${"%.1f".format(d[i])} cm at frame $i", d[i] < 15f && d[i] < 2.5f * neighbours + 1.5f)
                }
            }
            val p = (1 until frames.size).map { frames[it - 1].pelvis.distanceTo(frames[it].pelvis) }
            assertTrue("$id pelvis jumps", p.all { it < 6f })
        }
    }

    @Test
    fun `squat and deadlift keep the bar over midfoot on every frame`() {
        for (id in listOf("back_squat", "conventional_deadlift")) {
            val rt = rt(id)
            val xs = samples(rt).map { rt.clip.skeletonAt(it).equipment("bar")!!.position.x }
            val midfoot = 6f
            for (x in xs) assertTrue("$id bar x=$x drifts off midfoot", abs(x - midfoot) < 1.5f)
        }
    }

    @Test
    fun `planted feet do not slide`() {
        for (id in listOf("back_squat", "conventional_deadlift", "barbell_bench_press", "barbell_hip_thrust", "barbell_overhead_press", "barbell_bent_over_row", "dumbbell_biceps_curl", "cable_fly")) {
            val rt = rt(id)
            for (leg in listOf(Limb.LEG_R, Limb.LEG_L)) {
                val pts = samples(rt).map { rt.clip.skeletonAt(it).limb(leg).end }
                val drift = pts.maxOf { it.distanceTo(pts.first()) }
                assertTrue("$id ${leg.name} foot slides ${"%.2f".format(drift)} cm", drift < 0.5f)
            }
        }
    }

    @Test
    fun `hands stay on the bar and the pull-up bar`() {
        for (id in listOf("back_squat", "conventional_deadlift", "barbell_bench_press", "barbell_hip_thrust", "barbell_overhead_press", "barbell_bent_over_row")) {
            val rt = rt(id)
            for (t in samples(rt)) {
                val sk = rt.clip.skeletonAt(t)
                val bar = sk.equipment("bar")!!.position
                for (arm in listOf(Limb.ARM_R, Limb.ARM_L)) {
                    val hand = sk.limb(arm).end
                    assertTrue("$id ${arm.name} off the bar at $t", abs(hand.y - bar.y) < 0.6f && abs(hand.x - bar.x) < 0.6f)
                }
            }
        }
        val pull = rt("pull_up")
        for (t in samples(pull)) {
            val sk = pull.clip.skeletonAt(t)
            for (arm in listOf(Limb.ARM_R, Limb.ARM_L)) assertEquals(232f, sk.limb(arm).end.y, 0.6f)
        }
    }

    @Test
    fun `deadlift arms stay straight and the squat reaches depth`() {
        val dl = rt("conventional_deadlift")
        for (t in samples(dl)) {
            val a = JointAngles.of(dl.clip.skeletonAt(t))
            assertTrue("deadlift elbows bend ${a.elbowFlex[0]}° at $t", a.elbowFlex[0] < 15f)
        }
        val sq = rt("back_squat").clip
        val bottom = PoseSolver.solve(sq.spec.keyframes.getValue("bottom"), sq.spec.equipment)
        val hip = bottom.limb(Limb.LEG_R).root
        val knee = bottom.limb(Limb.LEG_R).mid
        assertTrue("squat bottom: hip crease should reach knee height (hip ${hip.y} vs knee ${knee.y})", hip.y <= knee.y + 3f)
    }

    @Test
    fun `every muscle region on the body map can be highlighted`() {
        val pose = Pose(pelvis = Vec3(0f, 92f, 0f), legR = LimbPose.foot(0f, 12f), legL = LimbPose.foot(0f, 12f))
        val sk = PoseSolver.solve(pose, emptyList())
        // Muscles facing away from the camera are hidden by their body part, so check from front and back.
        for (region in MuscleRegion.entries) {
            val visible = floatArrayOf(30f, 210f).any { yaw ->
                SceneBuilder(Camera(yaw = yaw), setOf(region), emptySet()).build(sk).ops.any { it.ink == Ink.MUSCLE_PRIMARY }
            }
            assertTrue("no art for $region", visible)
        }
    }

    @Test
    fun `still and loop framing contain the figure`() {
        for ((id, rt) in runtimes) {
            assertTrue("$id still outside the loop framing", rt.loopBounds.width >= rt.staticBounds.width - 0.01f)
            assertNotNull(rt.still)
        }
    }

    // ---------------------------------------------------------------- parsing

    @Test
    fun `an entry parses pattern, position, implement, params, muscles and camera`() {
        val e = MotionLibraryJson.parseEntry(
            JSONObject(
                """{ "key": "barbell-squat", "nameVi": "Squat tạ đòn", "id": "x", "pattern": "squat", "position": "standing", "implement": "barbell",
                    "params": { "depth": 40, "barPosition": "front", "ecc": 3 }, "primary": ["QUADS"], "secondary": ["GLUTES", "ABS"],
                    "camera": { "yaw": 15, "pitch": 4 } }""",
            ),
        )
        assertEquals("barbell-squat", e.key)
        assertEquals("Squat tạ đòn", e.nameVi)
        assertEquals(MovementPattern.SQUAT, e.request.pattern)
        assertEquals(BodyPosition.STANDING, e.request.position)
        assertEquals(Implement.BARBELL, e.request.implement)
        assertEquals(40f, e.request.params.f("depth", 0f))
        assertEquals("front", e.request.params.s("barPosition", "back"))
        assertEquals(setOf(MuscleRegion.QUADS), e.request.primary)
        assertEquals(setOf(MuscleRegion.GLUTES, MuscleRegion.ABS), e.request.secondary)
        assertEquals(Camera(yaw = 15f, pitch = 4f), e.request.camera)
        val spec = MotionPatterns.build(e.request)
        // Overrides win: tempo, muscles, camera.
        assertEquals(3f, spec.sequence[1].seconds)
        assertEquals(setOf(MuscleRegion.QUADS), spec.primary)
        assertEquals(15f, spec.camera.yaw)
        assertNotNull(spec.equipment.firstOrNull { it.mount == Mount.Anchored(BodyAnchor.FRONT_RACK) })
    }

    @Test
    fun `defaults apply when optional fields are missing`() {
        val e = MotionLibraryJson.parseEntry(JSONObject("""{ "key": "burpee", "pattern": "cardio", "params": { "variant": "burpee" } }"""))
        assertEquals("burpee", e.request.id)
        assertEquals(null, e.request.primary)
        val spec = MotionPatterns.build(e.request)
        assertTrue(spec.primary.isNotEmpty())
    }

    @Test
    fun `bad data fails loudly`() {
        fun fails(json: String) {
            try {
                MotionLibraryJson.parseEntry(JSONObject(json))
                fail("accepted $json")
            } catch (_: IllegalArgumentException) {
            }
        }
        fails("""{ "key": "a", "pattern": "teleport" }""")
        fails("""{ "key": "a", "pattern": "squat", "position": "upside_down" }""")
        fails("""{ "key": "a", "pattern": "squat", "implement": "sword" }""")
        fails("""{ "key": "a", "pattern": "squat", "primary": ["BICEP"] }""")
        try {
            MotionLibraryJson.parse("""{ "version": 99, "exercises": [] }""")
            fail("accepted a future version")
        } catch (_: IllegalArgumentException) {
        }
    }

    @Test
    fun `spec validation rejects steps to unknown poses`() {
        val p = Pose(pelvis = Vec3(0f, 90f, 0f))
        try {
            MotionSpec("x", mapOf("a" to p), listOf(Step("b", 1f)), "a")
            fail("accepted a step to an unknown pose")
        } catch (_: IllegalArgumentException) {
        }
    }
}
