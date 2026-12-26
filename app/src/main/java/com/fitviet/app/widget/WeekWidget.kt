package com.fitviet.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import com.fitviet.app.R
import com.fitviet.app.domain.WeekDayCellState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * W2-A "Tuần này": sessions this calendar week as a segmented ring (one segment per planned session)
 * and the week streak, the same numbers as Home's "Tuần này" card. 4×2 adds the status line and, when
 * tall enough, Monday to Sunday.
 */
class WeekWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(SMALL, WIDE, WIDE_TALL))
    override val previewSizeMode = SizeMode.Responsive(setOf(SMALL, WIDE_TALL))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val source = WidgetEnvironment.dataSource(context)
        val initial = source?.let { runCatching { it.load() }.onFailure { e -> android.util.Log.w("FitVietWidget", "Loading widget data failed", e) }.getOrNull() }
        provideContent {
            val flow: Flow<WidgetSnapshot?> = remember { source?.observeToday() ?: flowOf(null) }
            val snapshot by flow.collectAsState(initial)
            WeekContentUi(snapshot ?: WidgetSamples.unavailable(context))
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        provideContent { WeekContentUi(WidgetSamples.preview(context)) }
    }

    companion object {
        val SMALL = DpSize(110.dp, 110.dp)
        val WIDE = DpSize(250.dp, 110.dp)
        val WIDE_TALL = DpSize(250.dp, 170.dp)
    }
}

class WeekWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeekWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetSync.onWidgetsChanged(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WidgetSync.onWidgetsChanged(context)
    }
}

@Composable
private fun WeekContentUi(snapshot: WidgetSnapshot) {
    val context = LocalContext.current
    val res = remember(snapshot.english) { WidgetText.localized(context, snapshot.english).resources }
    val view = WidgetText.week(WidgetStateBuilder.week(snapshot.inputs), res)
    val size = LocalSize.current
    // The streak lives on Home ("Tuần này" card and its sheet).
    WidgetCard(onClick = actionStartActivity(WidgetLinks.intent(context, WidgetLink.OpenApp))) {
        if (size.width >= WeekWidget.WIDE.width) {
            WideWeek(view, context, showDays = size.height >= WeekWidget.WIDE_TALL.height)
        } else {
            SmallWeek(view, context, size)
        }
    }
}

@Composable
private fun ColumnScope.SmallWeek(view: WeekView, context: Context, size: DpSize) {
    Eyebrow(view.eyebrow)
    Spacer(GlanceModifier.defaultWeight())
    val ring: Dp = (minOf(size.width, size.height) - 64.dp).coerceIn(64.dp, 104.dp)
    Row(modifier = GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        WeekRing(context, view, ring)
    }
    Spacer(GlanceModifier.defaultWeight())
    Row(modifier = GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
        Glyph(view.streakIcon, if (view.paused) WColors.TextLow else WColors.Accent, 16.dp)
        Spacer(GlanceModifier.width(4.dp))
        // Two lines: narrow hosts (1-column placements) would otherwise cut the streak off.
        Text(view.streak, style = WType.caption.copy(color = WColors.TextHi, textAlign = TextAlign.Center), maxLines = 2)
    }
}

@Composable
private fun ColumnScope.WideWeek(view: WeekView, context: Context, showDays: Boolean) {
    Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
        WeekRing(context, view, if (showDays) 88.dp else 80.dp)
        Spacer(GlanceModifier.width(14.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            Eyebrow(view.eyebrow)
            Spacer(GlanceModifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Glyph(view.streakIcon, if (view.paused) WColors.TextLow else WColors.Accent, 20.dp)
                Spacer(GlanceModifier.width(4.dp))
                Text(view.streak, style = WType.title, maxLines = 2)
            }
            view.status?.let { Text(it, style = WType.body, maxLines = 1) }
            view.extra?.let { Text(it, style = WType.caption, maxLines = 1) }
        }
    }
    if (showDays) {
        Spacer(GlanceModifier.height(10.dp))
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            view.days.forEachIndexed { index, state ->
                Box(modifier = GlanceModifier.defaultWeight(), contentAlignment = Alignment.Center) {
                    DayCell(view.dayLabels.getOrElse(index) { "" }, state)
                }
            }
        }
    }
}

/** One weekday: lime disc when trained, outlined for today still open, muted otherwise. */
@Composable
private fun DayCell(label: String, state: WeekDayCellState) {
    val done = state == WeekDayCellState.DONE || state == WeekDayCellState.TODAY_DONE
    val today = state == WeekDayCellState.TODAY_PENDING
    val background = when {
        done -> ImageProvider(R.drawable.w2a_dot_fill) to WColors.AccentFill
        today -> ImageProvider(R.drawable.w2a_dot_ring) to WColors.Accent
        else -> ImageProvider(R.drawable.w2a_dot_fill) to WColors.Track
    }
    val textColor = when {
        done -> WColors.OnAccent
        today -> WColors.Accent
        state == WeekDayCellState.PAUSED || state == WeekDayCellState.UPCOMING -> WColors.TextLow
        else -> WColors.TextMid
    }
    Box(
        modifier = GlanceModifier.size(28.dp).background(background.first, colorFilter = ColorFilter.tint(background.second)),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = WType.day.copy(color = textColor), maxLines = 1)
    }
}
