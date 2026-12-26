package com.fitviet.app.ui.profile

import android.graphics.BlurMaskFilter
import android.graphics.Paint as FrameworkPaint
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.domain.BodyMetric
import com.fitviet.app.domain.BodyMetricUnit
import com.fitviet.app.domain.MetricPoint
import com.fitviet.app.domain.MetricReading
import com.fitviet.app.ui.common.HrAutoShrinkText
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.PillShape
import com.fitviet.app.util.formatOneDecimal
import java.time.LocalDate
import kotlin.math.abs

/** Shared P1-9 body-metric UI: labels, formatting, metric chips, the trend line and reading tiles.
 * Used by Profile and by the Progress tab's body section. */

@StringRes
fun BodyMetric.labelRes(): Int = when (this) {
    BodyMetric.WEIGHT -> R.string.body_metric_weight
    BodyMetric.BODY_FAT -> R.string.body_metric_body_fat
    BodyMetric.CHEST -> R.string.body_metric_chest
    BodyMetric.WAIST -> R.string.body_metric_waist
    BodyMetric.HIPS -> R.string.body_metric_hips
    BodyMetric.THIGH -> R.string.body_metric_thigh
    BodyMetric.ARM -> R.string.body_metric_arm
}

/** Compact label for dense lists ("Mỡ" for body fat). */
@StringRes
fun BodyMetric.shortLabelRes(): Int = when (this) {
    BodyMetric.BODY_FAT -> R.string.body_metric_body_fat_short
    BodyMetric.WEIGHT -> R.string.body_metric_weight_short
    else -> labelRes()
}

@StringRes
fun BodyMetric.unitRes(): Int = when (unit) {
    BodyMetricUnit.KG -> R.string.body_unit_kg
    BodyMetricUnit.CM -> R.string.body_unit_cm
    BodyMetricUnit.PERCENT -> R.string.body_unit_percent
}

/** "72,5 kg", "18 %", "81 cm". */
@Composable
fun formatMetric(metric: BodyMetric, value: Double): String = stringResource(metric.unitRes(), formatOneDecimal(value))

/** "+0,5 kg" / "−1 cm"; empty for no change. */
@Composable
fun formatMetricChange(metric: BodyMetric, change: Double): String {
    if (abs(change) < 0.05) return stringResource(R.string.body_change_none)
    val sign = if (change > 0) "+" else "−"
    return sign + formatMetric(metric, abs(change))
}

/** Horizontally scrolling single-choice chips for picking which metric a chart shows. */
@Composable
fun MetricChips(metrics: List<BodyMetric>, selected: BodyMetric, onSelect: (BodyMetric) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        metrics.forEach { metric ->
            val isSelected = metric == selected
            Box(
                modifier = Modifier
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(PillShape)
                    .background(if (isSelected) HrColors.SurfaceAccent else HrColors.SurfaceInput)
                    .border(1.dp, if (isSelected) HrColors.Accent else HrColors.Border, PillShape)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(metric) })
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(metric.labelRes()),
                    style = HrType.labelS,
                    color = if (isSelected) HrColors.Accent else HrColors.TextMid,
                    maxLines = 1,
                )
            }
        }
    }
}

/** One reading tile: value, label, change since the previous reading of the same metric. */
@Composable
fun MetricReadingTile(reading: MetricReading, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(HrShapes.ButtonSmall)
            .background(HrColors.SurfaceInput)
            .semantics(mergeDescendants = true) {}
            .padding(vertical = 11.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Shrinks instead of clipping: "74,5 kg" must fit a quarter of a 360dp screen at 1.3x font.
        HrAutoShrinkText(
            text = formatMetric(reading.metric, reading.value),
            maxFontSize = HrType.titleS.fontSize,
            minFontSize = HrType.MinTextSize,
            color = HrColors.TextHi,
            fontFamily = HrType.titleS.fontFamily,
            fontWeight = HrType.titleS.fontWeight,
        )
        Text(
            text = stringResource(reading.metric.shortLabelRes()),
            style = HrType.caption,
            color = HrColors.TextLow,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp),
        )
        val change = reading.change
        if (change != null && abs(change) >= 0.05) {
            Text(
                text = formatMetricChange(reading.metric, change),
                style = HrType.caption,
                fontWeight = FontWeight.Bold,
                color = HrColors.Accent,
                maxLines = 1,
            )
        }
    }
}

/** Reading tiles laid out [perRow] to a row. */
@Composable
fun MetricReadingGrid(readings: List<MetricReading>, modifier: Modifier = Modifier, perRow: Int = 4) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        readings.chunked(perRow).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { MetricReadingTile(it, Modifier.weight(1f)) }
                repeat(perRow - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * Animated line chart of one metric (the original weight chart's look: glowing accent line, dots,
 * min/max labels, first/last date). Needs >= 2 points; TalkBack reads a sentence instead.
 */
@Composable
fun MetricLineChart(points: List<MetricPoint>, metric: BodyMetric, modifier: Modifier = Modifier, height: androidx.compose.ui.unit.Dp = 120.dp) {
    if (points.size < 2) return
    val values = points.map { it.value }
    val minValue = values.min()
    val maxValue = values.max()
    val isFlat = maxValue - minValue <= 0.01
    val reducedMotion = rememberReducedMotion()
    val progress = remember(points) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(points, reducedMotion) {
        if (reducedMotion) progress.snapTo(1f) else progress.animateTo(1f, tween(durationMillis = 900))
    }
    val accent = HrColors.Accent
    val fillTop = HrColors.Accent.copy(alpha = 0.18f)
    val description = stringResource(
        R.string.body_chart_cd,
        stringResource(metric.labelRes()),
        points.size,
        formatMetric(metric, points.first().value),
        formatMetric(metric, points.last().value),
    )
    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth().height(height).clearAndSetSemantics { contentDescription = description }) {
            Column(modifier = Modifier.fillMaxHeight().padding(end = 8.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Text(text = formatOneDecimal(maxValue), style = HrType.caption, color = HrColors.TextLow)
                Text(text = formatOneDecimal(minValue), style = HrType.caption, color = HrColors.TextLow)
            }
            Canvas(modifier = Modifier.weight(1f).fillMaxHeight()) {
                val gap = 5.dp.toPx()
                // X by real date, so irregular check-ins aren't drawn as if evenly spaced.
                val firstDay = points.first().date.toEpochDay()
                val spanDays = (points.last().date.toEpochDay() - firstDay).coerceAtLeast(1)
                val usableW = size.width - gap * 2
                val usableH = size.height - gap * 2
                fun x(date: LocalDate) = gap + usableW * (date.toEpochDay() - firstDay) / spanDays.toFloat()
                fun y(v: Double): Float {
                    val f = if (isFlat) 0.5f else ((v - minValue) / (maxValue - minValue)).toFloat()
                    return gap + usableH - f * usableH
                }
                val positions = points.map { Offset(x(it.date), y(it.value)) }
                val line = Path().apply { positions.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
                val reveal = progress.value
                val visible = if (reveal >= 1f) line else Path().also { out ->
                    PathMeasure().apply { setPath(line, false); getSegment(0f, length * reveal, out, true) }
                }
                if (reveal >= 1f) {
                    val area = Path().apply {
                        addPath(line)
                        lineTo(positions.last().x, size.height)
                        lineTo(positions.first().x, size.height)
                        close()
                    }
                    drawPath(area, Brush.verticalGradient(listOf(fillTop, fillTop.copy(alpha = 0f))))
                }
                val stroke = 3.dp.toPx()
                drawIntoCanvas { canvas ->
                    val glow = FrameworkPaint().apply {
                        isAntiAlias = true
                        style = FrameworkPaint.Style.STROKE
                        strokeWidth = stroke * 3f
                        strokeCap = FrameworkPaint.Cap.ROUND
                        strokeJoin = FrameworkPaint.Join.ROUND
                        color = accent.copy(alpha = 0.3f).toArgb()
                        maskFilter = BlurMaskFilter(stroke * 2.5f, BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.nativeCanvas.drawPath(visible.asAndroidPath(), glow)
                }
                drawPath(visible, accent, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                val revealX = positions.first().x + (positions.last().x - positions.first().x) * reveal
                positions.forEach { p -> if (reveal >= 1f || p.x <= revealX) drawCircle(accent, radius = 4.dp.toPx(), center = p) }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = shortDate(points.first().date), style = HrType.caption, color = HrColors.TextLow)
            Text(text = shortDate(points.last().date), style = HrType.caption, color = HrColors.TextLow)
        }
    }
}

fun shortDate(date: LocalDate): String = "${date.dayOfMonth}/${date.monthValue}"
