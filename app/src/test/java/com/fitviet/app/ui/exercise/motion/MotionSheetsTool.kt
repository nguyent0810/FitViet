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
 * Not a check: renders contact sheets of every authored animation (6 frames across one rep, dark and
 * light, plus the static thumbnail) with the same scene the app draws. Runs only when the
 * MOTION_SHEETS_DIR environment variable names an output folder:
 *
 * ```
 * MOTION_SHEETS_DIR=build/motion-sheets ./gradlew.bat testDebugUnitTest --tests '*MotionSheetsTool*'
 * ```
 * Also prints joint-limit / reach diagnostics per frame, which is handy while authoring.
 */
class MotionSheetsTool {

    @Test
    fun renderSheets() {
        val dir = System.getenv("MOTION_SHEETS_DIR")
        assumeTrue("set MOTION_SHEETS_DIR to render contact sheets", !dir.isNullOrBlank())
        val out = File(dir!!).apply { mkdirs() }
        val only = System.getenv("MOTION_ONLY")?.split(',')?.map { it.trim() }?.toSet()
        val style = if (System.getenv("MOTION_STYLE") == "line") MotionStyle.LINE else MotionStyle.SOLID
        val dark = MotionPalette.of(false, 0xFF161B0E.toInt(), 0xFFB7F542.toInt(), style)
        val light = MotionPalette.of(true, 0xFFFFFFFF.toInt(), 0xFFB7F542.toInt(), style)
        // Explicit entries by their id, plus any catalog row (derived or explicit) by its catalog key.
        val targets = if (only == null) {
            MotionTestData.entries().map { it.request.id to it.request }
        } else {
            val byId = MotionTestData.entries().associateBy { it.request.id }
            val resolved = MotionTestData.resolved().associateBy { it.row.key }
            only.mapNotNull { k -> byId[k]?.let { k to it.request } ?: resolved[k]?.request?.let { k to it } }
        }
        for ((id, request) in targets) {
            val rt = MotionRuntime(MotionPatterns.build(request), style)
            val frames = 6
            val cell = 340
            val label = 26
            val sheet = BufferedImage(cell * (frames + 1), (cell + label) * 2, BufferedImage.TYPE_INT_ARGB)
            val g = sheet.createGraphics()
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
            for ((row, pal) in listOf(dark, light).withIndex()) {
                val y0 = row * (cell + label)
                g.color = Color(pal.background, true)
                g.fillRect(0, y0, sheet.width, cell + label)
                for (i in 0 until frames) {
                    val t = rt.clip.cycleSeconds * i / frames
                    val img = AwtSceneRenderer.render(rt.scene(t), pal, rt.loopBounds, cell, cell)
                    g.drawImage(img, i * cell, y0 + label, null)
                    g.color = if (row == 0) Color(0x9AA391) else Color(0x545C46)
                    g.font = Font(Font.SANS_SERIF, Font.PLAIN, 14)
                    g.drawString("t=%.2fs".format(t), i * cell + 8, y0 + 18)
                    if (row == 0) {
                        val pose = rt.clip.poseAt(t)
                        val v = JointLimits.violations(pose, PoseSolver.solve(pose, rt.spec.equipment))
                        if (v.isNotEmpty()) println("[$id t=${"%.2f".format(t)}] " + v.joinToString("; "))
                    }
                }
                val thumb = AwtSceneRenderer.render(rt.staticScene(), pal, rt.staticBounds, cell, cell, padding = 0.08f)
                g.drawImage(thumb, frames * cell, y0 + label, null)
                g.drawString("static", frames * cell + 8, y0 + 18)
            }
            g.dispose()
            ImageIO.write(sheet, "png", File(out, "$id.png"))
            if (System.getenv("MOTION_BIG") != null) {
                ImageIO.write(AwtSceneRenderer.render(rt.staticScene(), dark, rt.staticBounds, 760, 760), "png", File(out, "${id}_big_dark.png"))
                ImageIO.write(AwtSceneRenderer.render(rt.staticScene(), light, rt.staticBounds, 760, 760), "png", File(out, "${id}_big_light.png"))
            }
            // Fine-grained sweep for diagnostics.
            for (k in 0 until 60) {
                val t = rt.clip.cycleSeconds * k / 60
                val pose = rt.clip.poseAt(t)
                val v = JointLimits.violations(pose, PoseSolver.solve(pose, rt.spec.equipment))
                if (v.isNotEmpty()) println("  sweep [$id t=${"%.2f".format(t)}] " + v.joinToString("; "))
            }
        }
    }
}

