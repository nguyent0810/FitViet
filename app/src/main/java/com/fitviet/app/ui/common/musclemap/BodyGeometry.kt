package com.fitviet.app.ui.common.musclemap

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.PathParser
import com.fitviet.app.domain.MuscleRegion

/** Front or back view of the body map. */
enum class BodySide { FRONT, BACK }

/**
 * Parsed, mirrored body paths in figure units ([BodyPathData.WIDTH] × [BodyPathData.HEIGHT]).
 * Built once and shared: geometry has no colour, so nothing here depends on the theme.
 */
internal object BodyGeometry {
    val silhouette: Path by lazy { symmetric(BodyPathData.SILHOUETTE) }

    val front: Map<MuscleRegion, Path> by lazy { BodyPathData.FRONT.mapValues { (_, d) -> symmetric(d) } }
    val back: Map<MuscleRegion, Path> by lazy { BodyPathData.BACK.mapValues { (_, d) -> symmetric(d) } }

    val frontDetail: Path by lazy { symmetric(BodyPathData.FRONT_DETAIL) }
    val backDetail: Path by lazy { symmetric(BodyPathData.BACK_DETAIL) }

    fun regions(side: BodySide): Map<MuscleRegion, Path> = if (side == BodySide.FRONT) front else back
    fun detail(side: BodySide): Path = if (side == BodySide.FRONT) frontDetail else backDetail

    private fun symmetric(d: String): Path = symmetric(listOf(d))

    private fun symmetric(pieces: List<String>): Path {
        val out = Path()
        pieces.forEach { d ->
            out.addPath(PathParser().parsePathString(d).toPath())
            out.addPath(PathParser().parsePathString(BodyPathMirror.mirror(d, BodyPathData.WIDTH)).toPath())
        }
        return out
    }
}

/**
 * Mirrors absolute SVG path data (M, L, C, Z only — what [BodyPathData] uses) across the vertical
 * centre line: x → width − x. Pure string maths so it is unit-tested on the JVM.
 */
object BodyPathMirror {
    private val token = Regex("[MLCZmlcz]|-?\\d+(?:\\.\\d+)?")

    fun mirror(d: String, width: Float): String {
        val out = StringBuilder()
        var numberIndex = 0
        token.findAll(d).forEach { match ->
            val t = match.value
            if (t[0].isLetter()) {
                require(t[0].isUpperCase()) { "Only absolute commands are supported: $t" }
                if (out.isNotEmpty()) out.append(' ')
                out.append(t)
                numberIndex = 0
            } else {
                val value = t.toFloat()
                val mapped = if (numberIndex % 2 == 0) width - value else value
                out.append(if (numberIndex % 2 == 0) ' ' else ',').append(format(mapped))
                numberIndex++
            }
        }
        return out.toString()
    }

    private fun format(v: Float): String = if (v == v.toLong().toFloat()) v.toLong().toString() else v.toString()
}
