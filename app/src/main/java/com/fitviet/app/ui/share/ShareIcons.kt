package com.fitviet.app.ui.share

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Share and download glyphs drawn like [com.fitviet.app.ui.icons.FitVietIcons] (24 viewport, round
 * 1.8 stroke), kept in this package so the share feature does not edit the shared icon file.
 */
object ShareIcons {
    val Share: ImageVector by lazy { line("FvShare", "M12 3.5v11M7.5 8L12 3.5 16.5 8M8 11H6.5A1.5 1.5 0 0 0 5 12.5v6A1.5 1.5 0 0 0 6.5 20h11a1.5 1.5 0 0 0 1.5-1.5v-6a1.5 1.5 0 0 0-1.5-1.5H16") }
    val Download: ImageVector by lazy { line("FvDownload", "M12 4v11M7.5 10.5L12 15l4.5-4.5M5 19.5h14") }

    private fun line(name: String, path: String): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).addPath(
        pathData = addPathNodes(path),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.8f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ).build()
}
