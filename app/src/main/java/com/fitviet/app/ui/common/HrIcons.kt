package com.fitviet.app.ui.common

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Builds one of the app's hand-authored line icons: a single stroked, unfilled path on a 24×24
 * viewport with round caps/joins. Every icon in the app goes through this so they share one stroke
 * weight and read as a family (the app has no icon-library dependency on purpose — see
 * `app/build.gradle.kts`).
 *
 * The stroke colour here is a placeholder: icons are always drawn through `Icon(tint = …)`, which
 * replaces it, so the same vector serves selected/idle/accent states.
 */
fun hrStrokeIcon(name: String, strokeWidth: Float = 1.8f, pathBuilder: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = strokeWidth,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = pathBuilder,
    ).build()

/** Shared (non-navigation) line icons. Bottom-nav icons live in `ui/navigation/NavIcons.kt`. */
object HrIcons {
    /** Speech bubble — the comment/reply counter on community posts (replaces the 💬 emoji, which
     * rendered as a full-colour glyph against the app's monochrome-plus-lime language). */
    val Comment: ImageVector by lazy {
        hrStrokeIcon("HrComment") {
            moveTo(5f, 5.5f)
            lineTo(19f, 5.5f)
            lineTo(19f, 15.5f)
            lineTo(11f, 15.5f)
            lineTo(7.5f, 19f)
            lineTo(7.5f, 15.5f)
            lineTo(5f, 15.5f)
            close()
        }
    }

    /** A plain "×" — clear/dismiss affordances. */
    val Close: ImageVector by lazy {
        hrStrokeIcon("HrClose") {
            moveTo(7f, 7f)
            lineTo(17f, 17f)
            moveTo(17f, 7f)
            lineTo(7f, 17f)
        }
    }
}
