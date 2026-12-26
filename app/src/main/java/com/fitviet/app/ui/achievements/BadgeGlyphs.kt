package com.fitviet.app.ui.achievements

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import com.fitviet.app.ui.icons.FV_ICON_STROKE
import kotlin.math.cos
import kotlin.math.sin

/**
 * Line glyphs that only badges use, drawn on the same 24×24 grid and stroke weight as
 * [com.fitviet.app.ui.icons.FitVietIcons] so badges read as part of the app's icon family. Colour is
 * applied by tint.
 */
internal object BadgeGlyphs {
    val Scooter: ImageVector by lazy {
        glyph("BadgeScooter") {
            stroke("M8 16.5a2.5 2.5 0 1 1-5 0 2.5 2.5 0 0 1 5 0zM21 16.5a2.5 2.5 0 1 1-5 0 2.5 2.5 0 0 1 5 0z")
            stroke("M8 16.5h5c1.6 0 2.7-1 3.1-2.5L17.8 7.5M16 6h3.5M3.8 13.2c.4-.6 1-.9 1.7-.9H11l1.2 4.2M5 10.5h4.5")
        }
    }

    val Elephant: ImageVector by lazy {
        glyph("BadgeElephant") {
            stroke("M20.5 17.5V12a5 5 0 0 0-5-5h-5A5.5 5.5 0 0 0 5 12.5v2.2c0 1-.7 1.8-1.7 1.8")
            stroke("M8.5 15v2.5M12.5 15v2.5M17.5 15v2.5M11 7.3c-1.3 1.6-1.2 4.1.9 5.4M20.5 12.5l1.2 1.8")
            solid("M8.9 10.5a.9.9 0 1 1-1.8 0 .9.9 0 0 1 1.8 0z")
        }
    }

    val Bus: ImageVector by lazy {
        glyph("BadgeBus") {
            stroke("M6 3.5h12A2 2 0 0 1 20 5.5V17H4V5.5A2 2 0 0 1 6 3.5z")
            stroke("M4 10.5h16M7 17v2.5M17 17v2.5M9 6.5h6")
            solid("M8.4 13.8a1 1 0 1 1-2 0 1 1 0 0 1 2 0zM17.6 13.8a1 1 0 1 1-2 0 1 1 0 0 1 2 0z")
        }
    }

    val RailCar: ImageVector by lazy {
        glyph("BadgeRailCar") {
            stroke("M7 3h10a3 3 0 0 1 3 3v8.5a2.5 2.5 0 0 1-2.5 2.5h-11A2.5 2.5 0 0 1 4 14.5V6a3 3 0 0 1 3-3z")
            stroke("M4 9.5h16M12 3v6.5M8 17l-2.5 3.5M16 17l2.5 3.5M7 19.5h10")
            solid("M9 13.3a1 1 0 1 1-2 0 1 1 0 0 1 2 0zM17 13.3a1 1 0 1 1-2 0 1 1 0 0 1 2 0z")
        }
    }

    val Whale: ImageVector by lazy {
        glyph("BadgeWhale") {
            stroke("M2.8 13c0-3.6 3.6-5.8 8.2-5.8 4.6 0 7.6 2.6 8.4 6l2.1-2.2-.4 4.4-2.1-.3c-1.6 2.7-5 4.2-8.6 4.2-4.4 0-7.6-2.4-7.6-6.3z")
            stroke("M3.6 14.6h6.2M8.5 6.8V4.6c0-1 .7-1.6 1.6-1.6M8.5 4.6c0-1-.7-1.6-1.6-1.6")
            solid("M7.6 11.6a.9.9 0 1 1-1.8 0 .9.9 0 0 1 1.8 0z")
        }
    }

    val Jet: ImageVector by lazy {
        glyph("BadgeJet") {
            stroke(
                "M12 2.5c.9 0 1.4 1 1.4 2.4v4.4l7.1 4.3v2l-7.1-2.3v4.4l2.4 1.9v1.6L12 20.1l-3.8 1.1v-1.6l2.4-1.9v-4.4l-7.1 2.3v-2l7.1-4.3V4.9c0-1.4.5-2.4 1.4-2.4z",
            )
        }
    }

    val Sunrise: ImageVector by lazy {
        glyph("BadgeSunrise") {
            stroke("M3 18.5h18M7 18.5a5 5 0 0 1 10 0M12 6v2.5M5.3 10.8l1.7 1.7M18.7 10.8L17 12.5M9.5 21h5")
        }
    }

    val Moon: ImageVector by lazy {
        glyph("BadgeMoon") {
            stroke("M19.5 14.6A7.6 7.6 0 1 1 9.4 4.5a6 6 0 0 0 10.1 10.1z")
            solid("M17 3l.7 1.6 1.6.7-1.6.7L17 7.6l-.7-1.6-1.6-.7 1.6-.7z")
        }
    }

    /** Hoa mai: five round petals around a centre, the flower of a southern Tết. */
    val Blossom: ImageVector by lazy {
        glyph("BadgeBlossom") {
            val petals = StringBuilder()
            for (i in 0 until 5) {
                val angle = Math.toRadians(-90.0 + i * 72.0)
                val cx = 12 + 4.6 * cos(angle)
                val cy = 12 + 4.6 * sin(angle)
                petals.append(circle(cx, cy, 3.1))
            }
            stroke(petals.toString())
            solid(circle(12.0, 12.0, 1.4))
        }
    }

    val Laurel: ImageVector by lazy {
        glyph("BadgeLaurel") {
            stroke("M8 20.5C4.8 18.6 3.3 15.3 3.6 11.5M16 20.5c3.2-1.9 4.7-5.2 4.4-9")
            stroke("M4.2 15.2c1.3-.2 2.4.5 2.9 1.6M3.6 11.5c1.2.3 2 1.2 2.2 2.4M4.4 7.8c1 .7 1.4 1.8 1.2 3M19.8 15.2c-1.3-.2-2.4.5-2.9 1.6M20.4 11.5c-1.2.3-2 1.2-2.2 2.4M19.6 7.8c-1 .7-1.4 1.8-1.2 3")
            stroke("M12 7.2l1.3 2.6 2.9.4-2.1 2 .5 2.9L12 13.7l-2.6 1.4.5-2.9-2.1-2 2.9-.4z")
        }
    }

    private fun circle(cx: Double, cy: Double, r: Double): String {
        fun f(v: Double) = "%.2f".format(java.util.Locale.ROOT, v)
        return "M${f(cx - r)} ${f(cy)}a${f(r)} ${f(r)} 0 1 0 ${f(2 * r)} 0a${f(r)} ${f(r)} 0 1 0 ${f(-2 * r)} 0z"
    }

    private inline fun glyph(name: String, block: GlyphBuilder.() -> Unit): ImageVector {
        val builder = ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        GlyphBuilder(builder).block()
        return builder.build()
    }

    class GlyphBuilder(private val builder: ImageVector.Builder) {
        fun stroke(pathData: String) {
            builder.addPath(
                pathData = addPathNodes(pathData),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = FV_ICON_STROKE,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }

        fun solid(pathData: String) {
            builder.addPath(pathData = addPathNodes(pathData), fill = SolidColor(Color.Black))
        }
    }
}
