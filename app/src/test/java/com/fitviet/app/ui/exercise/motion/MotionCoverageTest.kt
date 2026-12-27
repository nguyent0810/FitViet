package com.fitviet.app.ui.exercise.motion

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * Catalog-wide quality gate (design doc §5): every library exercise resolves to an animation —
 * explicit or derived from its catalog fields — or is on a spec file's documented `unsupported`
 * list, and every resolved animation stays within joint limits, keeps its contacts, never sinks into
 * the floor, closes its loop and moves smoothly. Also writes a coverage report
 * (build/reports/motion-coverage.txt).
 */
class MotionCoverageTest {

    private val resolved = MotionTestData.resolved()
    private val unsupported = MotionTestData.library.unsupported

    @Test
    fun `every catalog exercise has an animation or is documented as unsupported`() {
        val missing = resolved.filter { !it.ok && it.row.key !in unsupported }
        writeReport()
        if (missing.isNotEmpty()) {
            fail("${missing.size} catalog exercises have no animation and are not on an unsupported list:\n" +
                missing.take(40).joinToString("\n") { "${it.row.key} [${it.row.pattern}/${it.row.position}]: ${it.error}" })
        }
    }

    @Test
    fun `the unsupported lists only hold real catalog keys that really have no animation`() {
        val keys = resolved.associateBy { it.row.key }
        val stale = unsupported.keys.filter { k -> keys[k]?.ok != false }
        assertTrue("remove these from the unsupported lists (they resolve, or are not catalog keys): $stale", stale.isEmpty())
    }

    @Test
    fun `explicit entries are real catalog keys`() {
        val keys = MotionTestData.rows.mapTo(HashSet()) { it.key }
        val bad = MotionTestData.library.entries.keys.filter { it !in keys }
        assertTrue("not catalog keys: $bad", bad.isEmpty())
    }

    @Test
    fun `a catalog key defined in two spec files fails`() {
        val a = """{ "version": 1, "exercises": [ { "key": "plank", "pattern": "core_anti_extension" } ] }"""
        try {
            MotionLibraryJson.merge(mapOf("a.json" to a, "b.json" to a))
            fail("accepted a duplicate key")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("duplicate"))
        }
    }

    /** 24 samples per loop over the whole catalog (the 13 hand-authored phase-1 specs get 120 in MotionSpecsTest). */
    @Test
    fun `no frame of any catalog animation breaks a joint limit, misses a contact or sinks into the floor`() {
        val problems = ArrayList<String>()
        for (r in resolved) {
            val spec = r.spec ?: continue
            val clip = MotionClip(spec)
            val n = 24
            for (i in 0 until n) {
                val t = clip.cycleSeconds * i / n
                val pose = clip.poseAt(t)
                val v = JointLimits.violations(pose, PoseSolver.solve(pose, spec.equipment))
                if (v.isNotEmpty()) {
                    problems += "${r.row.key} @${"%.2f".format(t)}s: ${v.joinToString()}"
                    break
                }
            }
        }
        if (problems.isNotEmpty()) fail("${problems.size} animations break limits:\n" + problems.take(40).joinToString("\n"))
    }

    @Test
    fun `every catalog animation loops without a seam and moves smoothly`() {
        val problems = ArrayList<String>()
        for (r in resolved) {
            val spec = r.spec ?: continue
            val clip = MotionClip(spec)
            if (spec.cycleSeconds < 0.5f) problems += "${r.row.key}: cycle ${spec.cycleSeconds}s"
            if (spec.primary.isEmpty()) problems += "${r.row.key}: no primary muscles"
            val a = PoseSolver.solve(clip.poseAt(0f), spec.equipment)
            val b = PoseSolver.solve(clip.poseAt(spec.cycleSeconds - 1e-4f), spec.equipment)
            if (a.head.distanceTo(b.head) > 0.5f || a.pelvis.distanceTo(b.pelvis) > 0.5f) problems += "${r.row.key}: jumps at the loop seam"
            val dt = 1f / 60f
            val n = (clip.cycleSeconds / dt).toInt()
            val frames = (0..n + 1).map { clip.skeletonAt(it * dt) }
            loop@ for (limb in Limb.entries) {
                val d = (1 until frames.size).map { frames[it - 1].limb(limb).end.distanceTo(frames[it].limb(limb).end) }
                for (i in d.indices) {
                    val neighbours = maxOf(d.getOrElse(i - 1) { d[i] }, d.getOrElse(i + 1) { d[i] })
                    if (d[i] >= 15f || d[i] >= 2.5f * neighbours + 1.5f) {
                        problems += "${r.row.key}: ${limb.name} pops ${"%.1f".format(d[i])} cm at frame $i"
                        break@loop
                    }
                }
            }
            val p = (1 until frames.size).map { frames[it - 1].pelvis.distanceTo(frames[it].pelvis) }
            if (p.any { it >= 6f }) problems += "${r.row.key}: pelvis jumps"
        }
        if (problems.isNotEmpty()) fail("${problems.size} problems:\n" + problems.take(40).joinToString("\n"))
    }

    @Test
    fun `derived params follow the row`() {
        val row = MotionRow(key = "x", pattern = "HORIZONTAL_PUSH", position = "SUPINE", equipment = listOf("DUMBBELL", "BENCH"),
            gripType = "NEUTRAL", gripWidth = "WIDE", stance = null, incline = 30, laterality = "ALTERNATING")
        val req = MotionDerivation.resolve(row, emptyMap())!!
        assertEquals(Implement.DUMBBELL, req.implement)
        assertTrue(req.has(Implement.BENCH))
        assertEquals("wide", req.params.s("grip", ""))
        assertEquals("neutral", req.params.s("gripType", ""))
        assertEquals(30f, req.params.f("incline", 0f))
        assertEquals("alternate", req.params.s("side", ""))
    }

    @Test
    fun `a variant inherits its family's explicit entry but keeps its distinguishing fields`() {
        val base = MotionLibraryJson.parseEntry(org.json.JSONObject(
            """{ "key": "base", "pattern": "squat", "implement": "barbell", "params": { "stanceWidth": 17, "depth": 40 }, "camera": { "yaw": 10 } }""",
        ))
        val row = MotionRow(key = "base-wide", pattern = "SQUAT", position = "STANDING", equipment = listOf("BARBELL"), stance = "WIDE", familyKey = "base")
        val req = MotionDerivation.resolve(row, mapOf("base" to base))!!
        assertEquals(40f, req.params.f("depth", 0f))
        assertEquals(26f, stanceZ(req.params, 17f))
        assertEquals(10f, req.camera!!.yaw)
    }

    private fun writeReport() {
        val sb = StringBuilder()
        val byPattern = resolved.groupBy { it.row.pattern }.toSortedMap()
        val explicit = MotionTestData.library.entries.keys
        sb.append("Motion coverage: ${resolved.count { it.ok }} / ${resolved.size} catalog exercises animated ")
        sb.append("(${resolved.count { it.ok && it.row.key in explicit }} explicit, ${resolved.count { it.ok && it.row.key !in explicit }} derived), ")
        sb.append("${resolved.count { !it.ok }} unsupported\n\n")
        sb.append("%-22s %5s %5s %8s %8s %11s\n".format("pattern", "rows", "ok", "explicit", "derived", "unsupported"))
        for ((pattern, list) in byPattern) {
            sb.append("%-22s %5d %5d %8d %8d %11d\n".format(pattern, list.size, list.count { it.ok },
                list.count { it.ok && it.row.key in explicit }, list.count { it.ok && it.row.key !in explicit }, list.count { !it.ok }))
        }
        sb.append("\nUnsupported:\n")
        for (r in resolved.filter { !it.ok }) sb.append("  ${r.row.key} [${r.row.pattern}/${r.row.position}] ${unsupported[r.row.key] ?: r.error}\n")
        sb.append("\nVariants per exercise:\n")
        for (r in resolved.filter { it.ok }.sortedBy { it.row.pattern + it.row.key }) {
            sb.append("  ${r.row.pattern.padEnd(20)} ${r.row.key.padEnd(52)} ${r.request?.variant ?: "-"}\n")
        }
        val out = File("build/reports/motion-coverage.txt")
        out.parentFile.mkdirs()
        out.writeText(sb.toString())
        println(sb.lineSequence().take(30).joinToString("\n"))
    }
}
