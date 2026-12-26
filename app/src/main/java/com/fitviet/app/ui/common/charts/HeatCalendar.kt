package com.fitviet.app.ui.common.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.domain.ActivityHeatmap
import com.fitviet.app.domain.ActivityHeatmapCalculator
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrType
import java.time.LocalDate

private val Cell = 13.dp
private val Gap = 3.dp
private val MonthRow = 18.dp

/**
 * 52-week × 7-day activity calendar (W2-H), Monday on top, today's week at the right edge (scrolled
 * into view on first show). Four strength levels from [HeatRamp]; today has a ring; the selected day
 * an outline. Tap a day → [onSelectDay]. TalkBack reads [description] (the summary sentence); the
 * day read-out the caller shows under the grid is ordinary text.
 */
@Composable
fun HeatCalendar(
    heatmap: ActivityHeatmap,
    selectedDate: LocalDate?,
    onSelectDay: (LocalDate) -> Unit,
    description: String,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val scroll = rememberScrollState()
    LaunchedEffect(scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
    val months = stringArrayResource(R.array.w2h_month_short)
    val measurer = rememberTextMeasurer()
    val ramp = HeatRamp.colors(HrColors.palette)
    val ring = HrColors.TextHi
    val monthStyle = HrType.caption.copy(color = HrColors.TextFaint)
    val monthStarts = ActivityHeatmapCalculator.monthStarts(heatmap)
    val columns = heatmap.weeks.size
    val dayLabels = listOf(
        stringResource(R.string.w2h_heat_day_mon),
        "",
        stringResource(R.string.w2h_heat_day_wed),
        "",
        stringResource(R.string.w2h_heat_day_fri),
        "",
        "",
    )

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description }) {
            Column(modifier = Modifier.padding(top = MonthRow, end = 6.dp), verticalArrangement = Arrangement.spacedBy(Gap)) {
                dayLabels.forEach { label ->
                    Box(modifier = Modifier.height(Cell), contentAlignment = Alignment.CenterStart) {
                        Text(text = label, style = HrType.caption, color = HrColors.TextFaint, maxLines = 1, softWrap = false)
                    }
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    // Soft fade on the left edge while older weeks are scrolled out of view.
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        if (scroll.value > 0) {
                            val fade = 28.dp.toPx()
                            drawRect(
                                brush = Brush.horizontalGradient(0f to Color.Transparent, fade / size.width to Color.Black),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                    }
                    .horizontalScroll(scroll),
            ) {
                Canvas(
                    modifier = Modifier
                        .testTag("heat_calendar")
                        .width((Cell + Gap) * columns)
                        .height(MonthRow + (Cell + Gap) * 7)
                        .pointerInput(heatmap) {
                            detectTapGestures { offset ->
                                val pitch = (Cell + Gap).toPx()
                                val col = (offset.x / pitch).toInt()
                                val row = ((offset.y - MonthRow.toPx()) / pitch).toInt()
                                val day = heatmap.weeks.getOrNull(col)?.getOrNull(row) ?: return@detectTapGestures
                                if (day.isFuture) return@detectTapGestures
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectDay(day.date)
                            }
                        },
                ) {
                    val pitch = (Cell + Gap).toPx()
                    val cell = Cell.toPx()
                    val top = MonthRow.toPx()
                    val radius = CornerRadius(3.dp.toPx())
                    monthStarts.forEach { (col, month) ->
                        val layout = measurer.measure(months[month.monthValue - 1], monthStyle)
                        if (col * pitch + layout.size.width <= size.width) drawText(layout, topLeft = Offset(col * pitch, 0f))
                    }
                    heatmap.weeks.forEachIndexed { c, week ->
                        week.forEachIndexed { r, day ->
                            if (day.isFuture) return@forEachIndexed
                            val tl = Offset(c * pitch, top + r * pitch)
                            drawRoundRect(ramp[day.level], topLeft = tl, size = Size(cell, cell), cornerRadius = radius)
                            val outlined = day.date == selectedDate || day.date == heatmap.today
                            if (outlined) {
                                val stroke = (if (day.date == selectedDate) 2f else 1.25f).dp.toPx()
                                drawRoundRect(
                                    ring,
                                    topLeft = tl - Offset(stroke / 2, stroke / 2),
                                    size = Size(cell + stroke, cell + stroke),
                                    cornerRadius = CornerRadius(4.dp.toPx()),
                                    style = Stroke(stroke),
                                )
                            }
                        }
                    }
                }
            }
        }
        HeatLegend(ramp = ramp)
    }
}

/** "Ít ▢▢▢▢▢ Nhiều" — decorative; the summary sentence already says it. */
@Composable
fun HeatLegend(ramp: List<Color>, modifier: Modifier = Modifier, lowLabel: String? = null, highLabel: String? = null) {
    Row(
        modifier = modifier.clearAndSetSemantics { },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Spacer(Modifier.weight(1f))
        Text(text = lowLabel ?: stringResource(R.string.w2h_legend_less), style = HrType.caption, color = HrColors.TextFaint)
        ramp.forEach { color ->
            Box(Modifier.size(11.dp).clip(RoundedCornerShape(3.dp)).background(color))
        }
        Text(text = highLabel ?: stringResource(R.string.w2h_legend_more), style = HrType.caption, color = HrColors.TextFaint)
    }
}
