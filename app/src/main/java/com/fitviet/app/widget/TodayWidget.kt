package com.fitviet.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.Text
import com.fitviet.app.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import androidx.compose.runtime.collectAsState

/**
 * W2-A "Hôm nay": today's session and one tap to train. 2×2 shows the session and a "Tập" pill;
 * 4×2 adds kcal left for the day and a large round action. Rest days say "Hôm nay nghỉ, mai: …";
 * an open session offers "Tiếp tục".
 */
class TodayWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(SMALL, WIDE))
    override val previewSizeMode = SizeMode.Responsive(setOf(SMALL, WIDE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val source = WidgetEnvironment.dataSource(context)
        val initial = source?.let { runCatching { it.load() }.onFailure { e -> android.util.Log.w("FitVietWidget", "Loading widget data failed", e) }.getOrNull() }
        provideContent {
            val flow: Flow<WidgetSnapshot?> = remember { source?.observeToday() ?: flowOf(null) }
            val snapshot by flow.collectAsState(initial)
            TodayContentUi(snapshot ?: WidgetSamples.unavailable(context))
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        provideContent { TodayContentUi(WidgetSamples.preview(context)) }
    }

    companion object {
        val SMALL = DpSize(110.dp, 110.dp)
        val WIDE = DpSize(250.dp, 110.dp)
    }
}

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWidget()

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
private fun TodayContentUi(snapshot: WidgetSnapshot) {
    val context = LocalContext.current
    val res = remember(snapshot.english) { WidgetText.localized(context, snapshot.english).resources }
    val view = WidgetText.today(WidgetStateBuilder.today(snapshot.inputs), res)
    val size = LocalSize.current
    val open = actionStartActivity(WidgetLinks.intent(context, view.link))
    WidgetCard(onClick = open) {
        if (size.width >= TodayWidget.WIDE.width) WideToday(view) else SmallToday(view, tall = size.height >= 150.dp)
    }
}

@Composable
private fun ColumnScope.SmallToday(view: TodayView, tall: Boolean) {
    val context = LocalContext.current
    Eyebrow(view.eyebrow)
    Spacer(GlanceModifier.height(6.dp))
    Text(view.title, style = WType.title, maxLines = if (tall) 2 else 1)
    view.subtitle?.let { Text(it, style = WType.body, maxLines = 1) }
    Spacer(GlanceModifier.defaultWeight())
    if (view.actionLabel != null) {
        PrimaryPill(view.actionLabel, view.actionIcon, actionStartActivity(WidgetLinks.intent(context, view.link)), GlanceModifier.fillMaxWidth())
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            view.statusIcon?.let { Glyph(it, WColors.Accent, 18.dp) }
            Spacer(GlanceModifier.width(6.dp))
            Text(view.detail ?: "", style = WType.caption, maxLines = 1)
        }
    }
}

@Composable
private fun WideToday(view: TodayView) {
    val context = LocalContext.current
    Row(modifier = GlanceModifier.fillMaxWidth().fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = GlanceModifier.defaultWeight().fillMaxHeight()) {
            Eyebrow(view.eyebrow)
            Spacer(GlanceModifier.height(6.dp))
            Text(view.title, style = WType.titleWide, maxLines = 2)
            view.subtitle?.let { Text(it, style = WType.body, maxLines = 1) }
            view.detail?.let { Text(it, style = WType.caption, maxLines = 1) }
            Spacer(GlanceModifier.defaultWeight())
            view.kcal?.let { KcalRow(it, context) }
        }
        Spacer(GlanceModifier.width(12.dp))
        val action = actionStartActivity(WidgetLinks.intent(context, view.link))
        if (view.actionLabel != null) {
            RoundAction(view.actionLabel, view.actionIcon, filled = true, onClick = action)
        } else {
            RoundAction(label = null, icon = view.statusIcon ?: R.drawable.w2a_ic_check, filled = false, onClick = action)
        }
    }
}

@Composable
private fun KcalRow(kcal: KcalView, context: Context) {
    Column(
        modifier = GlanceModifier
            .fillMaxWidth()
            .clickable(actionStartActivity(WidgetLinks.intent(context, WidgetLink.Nutrition)))
            .semantics { contentDescription = kcal.contentDescription },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Glyph(R.drawable.w2a_ic_bowl, if (kcal.over) WColors.TextLow else WColors.Accent, 16.dp)
            Spacer(GlanceModifier.width(6.dp))
            Text(kcal.text, style = WType.caption.copy(color = WColors.TextMid), maxLines = 1)
        }
        Spacer(GlanceModifier.height(6.dp))
        LinearProgressIndicator(
            progress = kcal.fraction,
            modifier = GlanceModifier.fillMaxWidth().height(6.dp).cornerRadius(3.dp),
            color = if (kcal.over) WColors.TextLow else WColors.Accent,
            backgroundColor = WColors.Track,
        )
    }
}
