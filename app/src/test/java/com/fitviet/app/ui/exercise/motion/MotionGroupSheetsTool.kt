package com.fitviet.app.ui.exercise.motion

import java.awt.Color
import java.awt.Font
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Not a check: review sheets for the whole catalog, one per movement pattern (paged by 24
 * exercises): every exercise of the pattern as 3 key frames (start, the static pose, the frame
 * farthest from both) in the dark theme, labelled with its catalog key and template variant.
 *
 * ```
 * MOTION_GROUP_SHEETS_DIR=docs/ui/r2-motion-phase2 ./gradlew.bat testDebugUnitTest --tests '*MotionGroupSheetsTool*'
 * ```
 * MOTION_GROUPS=squat,hinge limits the patterns (lower-case pattern keys).
 */
class MotionGroupSheetsTool {

    @Test
    fun renderGroupSheets() {
        val dir = System.getenv("MOTION_GROUP_SHEETS_DIR")
        assumeTrue("set MOTION_GROUP_SHEETS_DIR to render group sheets", !dir.isNullOrBlank())
        val out = File(dir!!).apply { mkdirs() }
        val groups = System.getenv("MOTION_GROUPS")?.split(',')?.map { it.trim().uppercase() }?.toSet()
        val light = System.getenv("MOTION_THEME") == "light"
        val pal = if (light) {
            MotionPalette.of(true, 0xFFFFFFFF.toInt(), 0xFFB7F542.toInt(), MotionStyle.SOLID)
        } else {
            MotionPalette.of(false, 0xFF161B0E.toInt(), 0xFFB7F542.toInt(), MotionStyle.SOLID)
        }
        val byPattern = MotionTestData.resolved().groupBy { it.row.pattern }.toSortedMap()
        for ((pattern, list) in byPattern) {
            if (groups != null && pattern !in groups) continue
            val pages = list.chunked(PER_PAGE)
            for ((pi, page) in pages.withIndex()) {
                val name = pattern.lowercase() + if (pages.size > 1) "-${pi + 1}" else ""
                ImageIO.write(sheet(page, pal, light), "png", File(out, "$name.png"))
            }
        }
    }

    private fun sheet(page: List<MotionTestData.Resolved>, pal: MotionPalette, light: Boolean): BufferedImage {
        val cols = COLS
        val rows = (page.size + cols - 1) / cols
        val tileW = CELL * 3 + GAP
        val tileH = CELL + LABEL
        val img = BufferedImage(tileW * cols, tileH * rows, BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        g.color = Color(pal.background, true)
        g.fillRect(0, 0, img.width, img.height)
        for ((i, r) in page.withIndex()) {
            val x0 = (i % cols) * tileW
            val y0 = (i / cols) * tileH
            g.color = if (light) Color(0x30343A) else Color(0xC9D1BE)
            g.font = Font(Font.SANS_SERIF, Font.BOLD, 13)
            g.drawString(r.row.key.take(44), x0 + 6, y0 + 15)
            g.font = Font(Font.SANS_SERIF, Font.PLAIN, 11)
            g.color = if (light) Color(0x6A7060) else Color(0x8E977F)
            val info = "${r.row.position.lowercase()} · ${r.request?.implement?.key ?: "-"} · ${r.request?.variant ?: "-"}" +
                (if (r.row.key in MotionTestData.library.entries) " · explicit" else "")
            g.drawString(info.take(60), x0 + 6, y0 + 29)
            val spec = r.spec
            if (spec == null) {
                g.color = Color(0xE05050)
                g.drawString("UNSUPPORTED: ${r.error?.take(50)}", x0 + 6, y0 + LABEL + 20)
                continue
            }
            val rt = MotionRuntime(spec)
            for ((k, t) in keyTimes(rt).withIndex()) {
                val cell = AwtSceneRenderer.render(rt.scene(t), pal, rt.loopBounds, CELL, CELL)
                g.drawImage(cell, x0 + k * CELL, y0 + LABEL, null)
                val pose = rt.clip.poseAt(t)
                if (JointLimits.violations(pose, PoseSolver.solve(pose, spec.equipment)).isNotEmpty()) {
                    g.color = Color(0xE05050)
                    g.fillOval(x0 + k * CELL + CELL - 14, y0 + LABEL + 4, 9, 9)
                }
            }
        }
        g.dispose()
        return img
    }

    /** Start, the static pose, and the sampled frame farthest from both. */
    private fun keyTimes(rt: MotionRuntime): List<Float> {
        val c = rt.clip
        val t0 = 0f
        val ts = c.phaseOf(c.spec.staticPose) * c.cycleSeconds
        fun sig(t: Float): List<Vec3> = c.skeletonAt(t).let { sk -> listOf(sk.head, sk.pelvis) + Limb.entries.map { sk.limb(it).end } }
        val a = sig(t0); val b = sig(ts)
        fun dist(x: List<Vec3>, y: List<Vec3>) = x.indices.sumOf { x[it].distanceTo(y[it]).toDouble() }
        val far = (0 until 24).map { c.cycleSeconds * it / 24 }.maxByOrNull { t -> val s = sig(t); minOf(dist(s, a), dist(s, b)) } ?: t0
        return listOf(t0, far, ts).sortedBy { ((it - t0) + c.cycleSeconds) % c.cycleSeconds }
    }

    companion object {
        const val CELL = 190
        const val LABEL = 34
        const val GAP = 14
        const val COLS = 4
        const val PER_PAGE = 24
    }
}

/**
 * Not a check: rewrites each spec file's `unsupported` list from the current resolution results
 * (keys that do not resolve, with the reason). Run after adding templates:
 * `MOTION_WRITE_UNSUPPORTED=1 ./gradlew.bat testDebugUnitTest --tests '*MotionUnsupportedTool*'`
 */
class MotionUnsupportedTool {
    @Test
    fun writeUnsupported() {
        assumeTrue(System.getenv("MOTION_WRITE_UNSUPPORTED") != null)
        val failing = MotionTestData.resolved().filter { !it.ok }
        val dir = File("src/main/assets/motion/specs")
        for (file in dir.listFiles { f -> f.name.endsWith(".json") }.orEmpty()) {
            val group = file.nameWithoutExtension
            val mine = failing.filter { groupOf(it.row.pattern) == group }
            val text = file.readText()
            val start = text.indexOf("\"unsupported\"")
            require(start >= 0) { "${file.name}: no unsupported list" }
            val body = mine.joinToString(",\n") { r ->
                val reason = (r.error ?: "").replace("\\", "/").replace("\"", "'")
                "    { \"key\": \"${r.row.key}\", \"reason\": \"$reason\" }"
            }
            val list = if (mine.isEmpty()) "\"unsupported\": []" else "\"unsupported\": [\n$body\n  ]"
            file.writeText(text.substring(0, start) + list + "\n}\n")
        }
    }

    companion object {
        fun groupOf(pattern: String): String = when (pattern) {
            "SQUAT", "LUNGE", "CALF" -> "lower"
            "HINGE", "LEG_ISOLATION" -> "hinge"
            "HORIZONTAL_PUSH", "VERTICAL_PUSH", "CHEST_FLY" -> "push"
            "HORIZONTAL_PULL", "VERTICAL_PULL" -> "pull"
            "ARM_CURL", "ARM_EXTENSION", "SHOULDER_ISOLATION", "GRIP" -> "arms"
            "CORE_ANTI_EXTENSION", "CORE_ANTI_ROTATION", "CORE_LATERAL", "CORE_FLEXION", "CORE_ROTATION", "CARRY" -> "core"
            "MOBILITY" -> "mobility"
            else -> "conditioning"
        }
    }
}
