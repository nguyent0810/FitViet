package com.fitviet.app.ui.exercise.motion

import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Not a check: renders one exercise's still from a ring of camera yaws (dark row over light row), to
 * review the figure's anatomy from every side (head, hands, feet, joints). Runs only when
 * MOTION_TURNTABLE names an exercise id; MOTION_SHEETS_DIR is the output folder.
 *
 * ```
 * MOTION_TURNTABLE=dumbbell_biceps_curl MOTION_SHEETS_DIR=build/motion-sheets ./gradlew.bat testDebugUnitTest --tests '*MotionTurntableTool*'
 * ```
 */
class MotionTurntableTool {
    @Test
    fun render() {
        val ids = System.getenv("MOTION_TURNTABLE")
        val dir = System.getenv("MOTION_SHEETS_DIR")
        assumeTrue(!ids.isNullOrBlank() && !dir.isNullOrBlank())
        val out = File(dir!!).apply { mkdirs() }
        val dark = MotionPalette.of(false, 0xFF161B0E.toInt(), 0xFFB7F542.toInt())
        val light = MotionPalette.of(true, 0xFFFFFFFF.toInt(), 0xFFB7F542.toInt())
        val yaws = floatArrayOf(0f, 22f, 55f, 90f, 135f, 180f, -45f)
        val cell = 380
        for (id in ids!!.split(',').map { it.trim() }) {
            val entry = MotionTestData.entries().first { it.request.id == id }
            val base = MotionPatterns.build(entry.request)
            val sheet = BufferedImage(cell * yaws.size, cell * 2, BufferedImage.TYPE_INT_ARGB)
            val g = sheet.createGraphics()
            for ((i, yaw) in yaws.withIndex()) {
                val rt = MotionRuntime(base.copy(camera = base.camera.copy(yaw = yaw)))
                for ((row, pal) in listOf(dark, light).withIndex()) {
                    g.drawImage(AwtSceneRenderer.render(rt.staticScene(), pal, rt.staticBounds, cell, cell, 0.05f), i * cell, row * cell, null)
                }
            }
            g.dispose()
            ImageIO.write(sheet, "png", File(out, "turntable_$id.png"))
        }
    }
}
