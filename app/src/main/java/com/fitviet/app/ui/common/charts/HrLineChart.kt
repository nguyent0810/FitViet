package com.fitviet.app.ui.common.charts

import com.fitviet.app.ui.theme.Motion
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrType

/**
 * Shared line chart (W2-H): area fill, three faint grid lines, hollow dots, and the record point
 * ([prIndex]) drawn as a ringed dot with its label ([prLabel], e.g. "PR 102,5 kg") written right
 * next to it instead of in a legend. [description] is the TalkBack summary for the whole chart.
 */
@Composable
fun HrLineChart(
    values: List<Double>,
    startLabel: String,
    endLabel: String,
    description: String,
    modifier: Modifier = Modifier,
    prIndex: Int? = null,
    prLabel: String? = null,
    chartHeight: Dp = 128.dp,
) {
    if (values.isEmpty()) return
    val reducedMotion = rememberReducedMotion()
    var started by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) { started = true }
    val reveal by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = Motion.tweenOrSnap(Motion.Duration.ExtraLong1, Motion.Easing.EmphasizedDecelerate, reduced = reducedMotion),
        label = "lineReveal",
    )
    val measurer = rememberTextMeasurer()
    val accent = HrColors.Accent
    val grid = HrColors.Border
    val surface = HrColors.Surface
    val labelStyle = HrType.labelXS.copy(color = HrColors.Accent)
    Column(modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = description }) {
        Canvas(modifier = Modifier.fillMaxWidth().height(chartHeight).clearAndSetSemantics { }) {
            val minV = values.min()
            val maxV = values.max()
            val span = (maxV - minV).takeIf { it > 0.0 } ?: 1.0
            val padTop = 24.dp.toPx() // room for the PR label above the highest point
            val padBottom = 8.dp.toPx()
            val padX = 8.dp.toPx()
            val usableH = size.height - padTop - padBottom
            val usableW = size.width - padX * 2
            fun x(i: Int) = padX + if (values.size == 1) usableW / 2 else i * usableW / (values.size - 1)
            fun y(v: Double) = padTop + usableH - ((if (maxV - minV <= 0.0) 0.5 else (v - minV) / span) * usableH).toFloat()
            repeat(3) { row ->
                val gy = padTop + usableH * row / 2f
                drawLine(grid, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.dp.toPx(), pathEffect = if (row == 2) null else PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
            }
            val line = Path()
            val fill = Path()
            values.forEachIndexed { i, v ->
                if (i == 0) {
                    line.moveTo(x(i), y(v))
                    fill.moveTo(x(i), size.height - padBottom)
                    fill.lineTo(x(i), y(v))
                } else {
                    line.lineTo(x(i), y(v))
                    fill.lineTo(x(i), y(v))
                }
            }
            fill.lineTo(x(values.lastIndex), size.height - padBottom)
            fill.close()
            clipRect(right = (size.width * reveal).coerceAtLeast(1f)) {
                drawPath(fill, Brush.verticalGradient(listOf(accent.copy(alpha = 0.22f), accent.copy(alpha = 0f))))
                drawPath(line, accent, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                values.forEachIndexed { i, v ->
                    val center = Offset(x(i), y(v))
                    if (i == prIndex) {
                        drawCircle(accent, radius = 7.dp.toPx(), center = center, style = Stroke(width = 2.dp.toPx()))
                        drawCircle(accent, radius = 3.5.dp.toPx(), center = center)
                    } else {
                        drawCircle(surface, radius = 3.dp.toPx(), center = center)
                        drawCircle(accent, radius = 3.dp.toPx(), center = center, style = Stroke(width = 1.5.dp.toPx()))
                    }
                }
            }
            if (prIndex != null && prLabel != null && prIndex in values.indices && reveal > 0.95f) {
                val layout = measurer.measure(prLabel, labelStyle)
                val center = Offset(x(prIndex), y(values[prIndex]))
                val lx = (center.x - layout.size.width / 2f).coerceIn(0f, size.width - layout.size.width)
                val ly = (center.y - 10.dp.toPx() - layout.size.height).coerceAtLeast(0f)
                drawText(layout, topLeft = Offset(lx, ly))
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(text = startLabel, style = HrType.caption, color = HrColors.TextFaint, modifier = Modifier.weight(1f))
            Text(text = endLabel, style = HrType.caption, color = HrColors.TextFaint)
        }
    }
}

/**
 * Sparkline with a baseline (W2-H): a faint dashed line at the first value, so "up since then"
 * reads at a glance, and a dot on the latest value. Decorative: it carries no semantics of its own;
 * the row it sits in says the change in words.
 */
@Composable
fun HrSparkline(values: List<Double>, modifier: Modifier = Modifier) {
    val accent = HrColors.Accent
    val dim = HrColors.BarDim
    val faint = HrColors.GlyphFaint
    Canvas(modifier = modifier.clearAndSetSemantics { }) {
        if (values.size < 2) {
            drawLine(dim, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            return@Canvas
        }
        val min = values.min()
        val max = values.max()
        val flat = max - min <= 0.01
        val span = if (flat) 1.0 else max - min
        val step = size.width / (values.size - 1)
        val pad = 3.dp.toPx()
        fun y(v: Double) = pad + (size.height - 2 * pad) * (1f - if (flat) 0.5f else ((v - min) / span).toFloat())
        val baseY = y(values.first())
        drawLine(faint, Offset(0f, baseY), Offset(size.width, baseY), strokeWidth = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f)))
        val path = Path()
        values.forEachIndexed { i, v -> if (i == 0) path.moveTo(0f, y(v)) else path.lineTo(i * step, y(v)) }
        drawPath(path, accent, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(accent, radius = 3.dp.toPx(), center = Offset(size.width, y(values.last())))
    }
}
