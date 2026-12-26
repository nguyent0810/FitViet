package com.fitviet.app.ui.common.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrType

/** Width reserved on the left for the value axis labels ("10k"). */
private val AxisGutter = 34.dp

/**
 * Shared bar chart (W2-H): a 3-tick value axis (0 / middle / nice top) with faint grid lines, a label
 * over the tallest bar, an optional dashed average line, a selected bar in the accent, and tap
 * selection with a light haptic tick. [description] is the chart's TalkBack summary: one sentence
 * with the conclusion, not a list of numbers.
 *
 * Bars grow in with a spring on first show; with reduced motion they appear at full height.
 */
@Composable
fun HrBarChart(
    values: List<Double>,
    xLabels: List<String>,
    selectedIndex: Int?,
    onSelect: (Int) -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    showAverage: Boolean = true,
    chartHeight: Dp = 140.dp,
) {
    val haptics = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val growth = remember(values.size) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(values.size, reducedMotion) {
        if (reducedMotion) growth.snapTo(1f) else growth.animateTo(1f, spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow))
    }
    val separator = stringResource(R.string.w2h_decimal_separator).firstOrNull() ?: ','
    val ticks = ChartScale.niceTicks(values.maxOrNull() ?: 0.0)
    val top = ticks.last()
    val peak = ChartScale.peakIndex(values)
    val average = values.takeIf { it.isNotEmpty() }?.average() ?: 0.0
    val measurer = rememberTextMeasurer()
    val accent = HrColors.Accent
    val dim = HrColors.BarDim
    val grid = HrColors.Border
    val guide = HrColors.TextFaint
    val axisStyle = HrType.caption.copy(color = HrColors.TextFaint)
    val peakStyle = HrType.labelXS.copy(color = HrColors.TextHi)
    val grow = growth.value

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
                .semantics { contentDescription = description }
                .pointerInput(values.size) {
                    detectTapGestures { offset ->
                        if (values.isEmpty()) return@detectTapGestures
                        val plotLeft = AxisGutter.toPx()
                        val slot = (size.width - plotLeft) / values.size
                        val index = ((offset.x - plotLeft) / slot).toInt().coerceIn(0, values.lastIndex)
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(index)
                    }
                },
        ) {
            val plotLeft = AxisGutter.toPx()
            val labelRoom = 18.dp.toPx() // space above the plot for the peak label
            val plotTop = labelRoom
            val plotHeight = size.height - plotTop
            // Axis ticks + faint grid.
            ticks.forEach { tick ->
                val y = plotTop + ChartScale.yFor(tick, top, plotHeight)
                drawLine(grid, Offset(plotLeft, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                val layout = measurer.measure(ChartScale.compactLabel(tick, separator), axisStyle)
                drawText(layout, topLeft = Offset(plotLeft - layout.size.width - 6.dp.toPx(), (y - layout.size.height / 2f).coerceIn(0f, size.height - layout.size.height)))
            }
            if (values.isEmpty()) return@Canvas
            val slot = (size.width - plotLeft) / values.size
            val barWidth = (slot * 0.62f).coerceAtMost(28.dp.toPx())
            val radius = CornerRadius(minOf(barWidth / 2, 6.dp.toPx()))
            values.forEachIndexed { index, value ->
                val target = plotHeight - ChartScale.yFor(value, top, plotHeight)
                val h = (if (value <= 0) 2.dp.toPx() else target.coerceAtLeast(4.dp.toPx())) * grow
                val left = plotLeft + index * slot + (slot - barWidth) / 2
                drawRoundRect(
                    color = if (index == selectedIndex) accent else dim,
                    topLeft = Offset(left, plotTop + plotHeight - h),
                    size = Size(barWidth, h),
                    cornerRadius = radius,
                )
                if (index == peak && grow > 0.95f) {
                    val layout = measurer.measure(ChartScale.compactLabel(value, separator), peakStyle)
                    val x = (left + barWidth / 2 - layout.size.width / 2f).coerceIn(plotLeft, size.width - layout.size.width)
                    drawText(layout, topLeft = Offset(x, plotTop + plotHeight - h - layout.size.height - 2.dp.toPx()))
                }
            }
            if (showAverage && average > 0) {
                val y = plotTop + ChartScale.yFor(average, top, plotHeight)
                drawLine(guide, Offset(plotLeft, y), Offset(size.width, y), strokeWidth = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)))
            }
        }
        // X labels: every bucket when few, otherwise first / last and the selected (or middle) one,
        // dropping an edge label that would collide with it.
        Row(modifier = Modifier.fillMaxWidth().padding(start = AxisGutter, top = 4.dp)) {
            val labelled = if (xLabels.size <= 6) {
                xLabels.indices.toSet()
            } else {
                val focus = selectedIndex ?: (xLabels.lastIndex / 2)
                setOf(0, xLabels.lastIndex).filter { kotlin.math.abs(it - focus) > 2 }.toSet() + focus
            }
            xLabels.forEachIndexed { index, label ->
                Text(
                    text = if (index in labelled) label else "",
                    style = HrType.caption,
                    color = if (index == selectedIndex) HrColors.Accent else HrColors.TextFaint,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
