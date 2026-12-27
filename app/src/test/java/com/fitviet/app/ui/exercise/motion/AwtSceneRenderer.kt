package com.fitviet.app.ui.exercise.motion

import java.awt.AlphaComposite
import java.awt.BasicStroke
import java.awt.Color
import java.awt.GradientPaint
import java.awt.Graphics2D
import java.awt.RadialGradientPaint
import java.awt.RenderingHints
import java.awt.geom.AffineTransform
import java.awt.geom.Path2D
import java.awt.geom.Point2D
import java.awt.image.BufferedImage

/**
 * Test-only java.awt renderer for [Scene]: the same drawing as the Compose renderer, so contact
 * sheets can be produced and reviewed on the JVM (see [MotionSheetsTool]).
 */
object AwtSceneRenderer {

    fun render(scene: Scene, palette: MotionPalette, bounds: Bounds, w: Int, h: Int, padding: Float = 0.04f): BufferedImage {
        val img = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE)
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        g.color = Color(palette.background, true)
        g.fillRect(0, 0, w, h)
        draw(g, scene, palette, bounds, 0f, 0f, w.toFloat(), h.toFloat(), padding)
        g.dispose()
        return img
    }

    fun draw(g: Graphics2D, scene: Scene, palette: MotionPalette, bounds: Bounds, x: Float, y: Float, w: Float, h: Float, padding: Float) {
        val t = MotionFrame.fit(bounds, w, h, padding)
        val saved = g.transform
        g.translate(x.toDouble(), y.toDouble())
        val xf = AffineTransform(t.scale.toDouble(), 0.0, 0.0, -t.scale.toDouble(), t.dx.toDouble(), t.dy.toDouble())
        for (op in scene.ops) {
            if (palette.isInvisible(op.ink)) continue
            val shape = toShape(op.path)
            val oldClip = g.clip
            if (op.clip != null) g.clip(xf.createTransformedShape(toShape(op.clip)))
            val composite = g.composite
            if (op.alpha < 1f) g.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, op.alpha.coerceIn(0f, 1f))
            val base = palette.color(op.ink, op.shade)
            val gr = op.gradient
            val rd = op.radial
            g.paint = when {
                rd != null -> {
                    val c = Point2D.Float(rd.cx, rd.cy).let { xf.transform(it, null) }
                    RadialGradientPaint(c, (rd.r * t.scale).coerceAtLeast(0.5f), floatArrayOf(0f, 1f), arrayOf(Color(base, true), Color(base and 0x00FFFFFF, true)))
                }
                gr != null -> {
                    val p0 = xf.transform(Point2D.Float(gr.x0, gr.y0), null)
                    val p1 = xf.transform(Point2D.Float(gr.x1, gr.y1), null)
                    // Gradient alphas multiply the ink's own alpha (e.g. the translucent rim).
                    fun withAlpha(c: Int, a: Float) = Color((c and 0x00FFFFFF) or (((c ushr 24) / 255f * a.coerceIn(0f, 1f) * 255f).toInt() shl 24), true)
                    GradientPaint(p0, withAlpha(palette.color(op.ink, op.shade + gr.shade0), gr.alpha0), p1, withAlpha(palette.color(op.ink, op.shade + gr.shade1), gr.alpha1))
                }
                else -> Color(base, true)
            }
            val screen = xf.createTransformedShape(shape)
            if (op.stroke > 0f) {
                g.stroke = BasicStroke(op.stroke * t.scale, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
                g.draw(screen)
            } else {
                g.fill(screen)
            }
            g.composite = composite
            g.clip = oldClip
        }
        g.transform = saved
    }

    private fun toShape(p: PathData): Path2D.Float {
        val path = Path2D.Float(Path2D.WIND_NON_ZERO)
        var pi = 0
        val pts = p.pts
        for (i in 0 until p.cmdCount) {
            when (p.cmds[i]) {
                PathData.MOVE -> { path.moveTo(pts[pi], pts[pi + 1]); pi += 2 }
                PathData.LINE -> { path.lineTo(pts[pi], pts[pi + 1]); pi += 2 }
                PathData.CUBIC -> { path.curveTo(pts[pi], pts[pi + 1], pts[pi + 2], pts[pi + 3], pts[pi + 4], pts[pi + 5]); pi += 6 }
                else -> path.closePath()
            }
        }
        return path
    }
}
