package com.fitviet.app.ui.exercise

import com.fitviet.app.ui.exercise.motion.AwtSceneRenderer
import com.fitviet.app.ui.exercise.motion.Camera
import com.fitviet.app.ui.exercise.motion.MotionClip
import com.fitviet.app.ui.exercise.motion.MotionPalette
import com.fitviet.app.ui.exercise.motion.MotionRuntime
import com.fitviet.app.ui.exercise.motion.MotionSpec
import com.fitviet.app.ui.exercise.motion.MotionTestData
import java.awt.Color
import java.awt.Font
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Not a check: the review sheets of r2-motion-polish (design doc §11), drawn with the scene the app draws.
 * Runs only when MOTION_POLISH_DIR names an output folder (absolute; tests run in app/):
 *
 * ```
 * MOTION_POLISH_DIR=C:/…/docs/ui/r2-motion-polish ./gradlew.bat testDebugUnitTest --tests '*MotionPolishSheetsTool*'
 * ```
 * - `thumbs_tall_equipment_before_after.png`: 12 tall-equipment exercises at 56 dp × 3 (168 px), engine
 *   framing (before) over compact framing (after), dark and light.
 * - `hero_lying_front_before_after.png`: lying exercises on the hero's "Chính diện" preset, before (yaw 90)
 *   and after ([MotionFraming.heroCamera]).
 * - `bench_press_cameras.png`: barbell bench press at the authored camera and the alternatives checked
 *   for the near plate over the chest.
 */
class MotionPolishSheetsTool {

    private val dark = MotionPalette.of(false, 0xFF161B0E.toInt(), 0xFFB7F542.toInt())
    private val light = MotionPalette.of(true, 0xFFFFFFFF.toInt(), 0xFFB7F542.toInt())
    private val specs by lazy { MotionTestData.resolved().filter { it.ok }.associate { it.row.key to it.spec!! } }
    private val positions by lazy { MotionTestData.rows.associate { it.key to it.position } }

    private fun out(): File? = System.getenv("MOTION_POLISH_DIR")?.takeIf { it.isNotBlank() }?.let { File(it).apply { mkdirs() } }

    private fun Graphics2D.label(text: String, x: Int, y: Int, color: Int = 0x9AA391) {
        setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        this.color = Color(color)
        font = Font(Font.SANS_SERIF, Font.PLAIN, 12)
        drawString(text, x, y)
    }

    @Test
    fun tallEquipmentThumbnails() {
        val dir = out()
        assumeTrue(dir != null)
        val keys = listOf(
            "machine-high-row", "machine-lat-pulldown", "iso-lateral-lat-pulldown", "ab-crunch-machine",
            "chest-supported-t-bar-row", "smith-machine-glute-kickback", "barbell-z-press", "machine-bench-press",
            "reverse-pec-deck", "barbell-lateral-lunge", "barbell-side-bend", "landmine-squat",
        )
        val cell = 168
        val gap = 10
        val head = 20
        val rowH = cell + head
        val sheet = BufferedImage(140 + keys.size * (cell + gap), 4 * rowH + 10, BufferedImage.TYPE_INT_ARGB)
        val g = sheet.createGraphics()
        g.color = Color(0x0E1108); g.fillRect(0, 0, sheet.width, sheet.height)
        val rows = listOf("before · dark" to dark, "after · dark" to dark, "before · light" to light, "after · light" to light)
        for ((r, pair) in rows.withIndex()) {
            val (name, pal) = pair
            val after = name.startsWith("after")
            val y = r * rowH
            g.label(name, 8, y + head + cell / 2)
            for ((i, k) in keys.withIndex()) {
                val spec = specs.getValue(k)
                val rt = MotionRuntime(spec)
                val bounds = if (after) MotionFraming.compactBounds(rt.still, rt.staticBounds) else rt.staticBounds
                // 0.07 = the app's still padding; the card is rounded and bordered like ExerciseThumbnail.
                val img = AwtSceneRenderer.render(rt.still, pal, bounds, cell, cell, 0.07f)
                val x = 140 + i * (cell + gap)
                g.drawImage(img, x, y + head, null)
                if (r == 0) g.label(k.take(24), x, y + 14)
            }
        }
        g.dispose()
        ImageIO.write(sheet, "png", File(dir, "thumbs_tall_equipment_before_after.png"))
    }

    @Test
    fun lyingHeroFront() {
        val dir = out()
        assumeTrue(dir != null)
        val keys = listOf("dumbbell-bench-press", "barbell-bench-press", "crunches", "barbell-glute-bridge", "lying-leg-curls", "superman", "dumbbell-flyes", "incline-dumbbell-press", "side-lying-hip-abduction")
        val w = 300
        val h = 220
        val sheet = BufferedImage(110 + keys.size * (w + 8), 2 * (h + 22) * 2, BufferedImage.TYPE_INT_ARGB)
        val g = sheet.createGraphics()
        g.color = Color(0x0E1108); g.fillRect(0, 0, sheet.width, sheet.height)
        var row = 0
        for ((theme, pal) in listOf("dark" to dark, "light" to light)) {
            for (after in listOf(false, true)) {
                val y = row * (h + 22)
                g.label("${if (after) "after" else "before"} · $theme", 6, y + 22 + h / 2)
                for ((i, k) in keys.withIndex()) {
                    val spec = specs.getValue(k)
                    val camera = if (after) {
                        val yaw = if (positions[k] in MotionFraming.LYING_POSITIONS) MotionFraming.feetEndYaw(MotionClip(spec).staticSkeleton()) else null
                        MotionFraming.heroCamera(MotionAngle.FRONT, spec.camera, yaw)
                    } else {
                        MotionAngle.yawFor(MotionAngle.FRONT, spec.camera.yaw)?.let { spec.camera.copy(yaw = it) }
                    }
                    val img = renderHero(spec, camera, pal, w, h)
                    val x = 110 + i * (w + 8)
                    g.drawImage(img, x, y + 22, null)
                    if (row == 0) g.label(k, x, y + 15)
                }
                row++
            }
        }
        g.dispose()
        ImageIO.write(sheet, "png", File(dir, "hero_lying_front_before_after.png"))
    }

    @Test
    fun benchPressCameras() {
        val dir = out()
        assumeTrue(dir != null)
        val spec = specs.getValue("barbell-bench-press")
        val cams = listOf(
            "authored ${spec.camera.yaw.toInt()}°/${spec.camera.pitch.toInt()}°" to spec.camera,
            "yaw 0 (side)" to spec.camera.copy(yaw = 0f),
            "yaw 0, pitch 40" to spec.camera.copy(yaw = 0f, pitch = 40f),
            "yaw +22" to spec.camera.copy(yaw = 22f),
            "yaw -60" to spec.camera.copy(yaw = -60f),
            "feet end, pitch 40" to spec.camera.copy(yaw = 90f, pitch = 40f),
        )
        val w = 340
        val h = 240
        val sheet = BufferedImage(cams.size * (w + 8), 2 * (h + 22), BufferedImage.TYPE_INT_ARGB)
        val g = sheet.createGraphics()
        g.color = Color(0x0E1108); g.fillRect(0, 0, sheet.width, sheet.height)
        for ((r, pal) in listOf(dark, light).withIndex()) for ((i, c) in cams.withIndex()) {
            val img = renderHero(spec, c.second, pal, w, h)
            g.drawImage(img, i * (w + 8), r * (h + 22) + 22, null)
            if (r == 0) g.label(c.first, i * (w + 8) + 4, 15)
        }
        g.dispose()
        ImageIO.write(sheet, "png", File(dir, "bench_press_cameras.png"))
    }

    private fun renderHero(spec: MotionSpec, camera: Camera?, pal: MotionPalette, w: Int, h: Int): BufferedImage {
        val rt = MotionRuntime(if (camera == null) spec else spec.copy(camera = camera))
        return AwtSceneRenderer.render(rt.still, pal, rt.loopBounds, w, h, 0.06f)
    }
}
