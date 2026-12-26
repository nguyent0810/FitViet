package com.fitviet.app.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.color.ColorProvider
import androidx.glance.unit.ColorProvider as GlanceColor
import androidx.compose.ui.graphics.Color
import com.fitviet.app.ui.theme.HrPalettes
import com.fitviet.app.R
import com.fitviet.app.ui.theme.HrType
import kotlin.math.PI
import kotlin.math.max

/**
 * Widget colours: the app's own palettes ([HrPalettes.Light] by day, [HrPalettes.Dark] by night).
 * Day/night providers are applied natively by the launcher on Android 12+, so a placed widget follows
 * the home screen's theme without the app running. The drawables (card, pill) use the same values
 * through `colors_w2a.xml` / `values-night`.
 */
internal object WColors {
    private val light = HrPalettes.Light
    private val dark = HrPalettes.Dark
    val TextHi = ColorProvider(day = light.textHi, night = dark.textHi)
    val TextMid = ColorProvider(day = light.textMid, night = dark.textMid)
    val TextLow = ColorProvider(day = light.textLow, night = dark.textLow)
    val Accent = ColorProvider(day = light.accent, night = dark.accent)
    val AccentFill = ColorProvider(day = light.accentFill, night = dark.accentFill)
    val OnAccent = ColorProvider(day = light.onAccent, night = dark.onAccent)
    /** Ring track, empty day cells, kcal bar track: a step darker than the card on either theme. */
    val Track = ColorProvider(day = Color(0xFFD3DEB4), night = Color(0xFF2A3320))
    val Chip = ColorProvider(day = light.surface, night = dark.btnCircle)
}

/** Widget text sizes, taken from the app's [HrType] tiers so both speak the same scale. */
internal object WType {
    val eyebrow = TextStyle(color = WColors.Accent, fontSize = HrType.overline.fontSize, fontWeight = FontWeight.Bold)
    val titleWide = TextStyle(color = WColors.TextHi, fontSize = HrType.headlineM.fontSize, fontWeight = FontWeight.Bold)
    val title = TextStyle(color = WColors.TextHi, fontSize = HrType.titleL.fontSize, fontWeight = FontWeight.Bold)
    val body = TextStyle(color = WColors.TextMid, fontSize = HrType.bodyS.fontSize)
    val caption = TextStyle(color = WColors.TextLow, fontSize = HrType.caption.fontSize, fontWeight = FontWeight.Medium)
    val button = TextStyle(color = WColors.OnAccent, fontSize = HrType.labelM.fontSize, fontWeight = FontWeight.Bold)
    val ringValue = TextStyle(color = WColors.TextHi, fontSize = HrType.headlineM.fontSize, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    val ringValueLarge = ringValue.copy(fontSize = HrType.headlineL.fontSize)
    val ringUnit = TextStyle(color = WColors.TextLow, fontSize = HrType.caption.fontSize, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
    val day = TextStyle(color = WColors.TextLow, fontSize = HrType.labelXS.fontSize, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
}

/** The widget surface: the app's Today-card gradient, launcher corner radius, whole card tappable. */
@Composable
internal fun WidgetCard(onClick: Action, contentDescription: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val base = GlanceModifier
        .fillMaxSize()
        .appWidgetBackground()
        .cornerRadius(R.dimen.w2a_widget_radius)
        .background(ImageProvider(R.drawable.w2a_widget_bg))
        .clickable(onClick)
    Column(
        modifier = (if (contentDescription != null) base.semantics { this.contentDescription = contentDescription } else base)
            .padding(14.dp),
        content = content,
    )
}

@Composable
internal fun Glyph(@DrawableRes res: Int, color: GlanceColor, size: Dp, modifier: GlanceModifier = GlanceModifier) {
    Image(
        provider = ImageProvider(res),
        contentDescription = null,
        modifier = modifier.size(size),
        colorFilter = ColorFilter.tint(color),
    )
}

/** Brand mark + overline ("HÔM NAY"). */
@Composable
internal fun Eyebrow(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        // The tight-cropped Folded F (the launcher layer is mostly safe-zone padding at this size).
        Glyph(R.drawable.ic_brand_mark_mono, WColors.Accent, 14.dp)
        Spacer(GlanceModifier.width(6.dp))
        Text(text, style = WType.eyebrow, maxLines = 1)
    }
}

/** Lime pill with an icon and label (the primary action). */
@Composable
internal fun PrimaryPill(label: String, @DrawableRes icon: Int, onClick: Action, modifier: GlanceModifier = GlanceModifier) {
    Box(
        modifier = modifier
            .height(40.dp)
            .cornerRadius(20.dp)
            .background(ImageProvider(R.drawable.w2a_pill))
            .clickable(onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = GlanceModifier.padding(horizontal = 14.dp)) {
            Glyph(icon, WColors.OnAccent, 18.dp)
            Spacer(GlanceModifier.width(6.dp))
            Text(label, style = WType.button, maxLines = 1)
        }
    }
}

/** Large round action (wide layouts): a lime disc with the icon, label underneath. */
@Composable
internal fun RoundAction(label: String?, @DrawableRes icon: Int, filled: Boolean, onClick: Action) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = GlanceModifier.clickable(onClick)) {
        Box(
            modifier = GlanceModifier
                .size(60.dp)
                .cornerRadius(30.dp)
                .background(
                    imageProvider = ImageProvider(R.drawable.w2a_dot_fill),
                    colorFilter = ColorFilter.tint(if (filled) WColors.AccentFill else WColors.Chip),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Glyph(icon, if (filled) WColors.OnAccent else WColors.Accent, 28.dp)
        }
        if (label != null) {
            Spacer(GlanceModifier.height(6.dp))
            Text(label, style = WType.caption.copy(color = WColors.TextHi, fontWeight = FontWeight.Bold), maxLines = 1)
        }
    }
}

/** Week ring: one arc segment per planned session (continuous when the goal is large), with the
 * count in the middle. Two white alpha bitmaps tinted by launcher-resolved colours, so the ring
 * follows day/night like the rest of the widget. */
@Composable
internal fun WeekRing(context: Context, view: WeekView, size: Dp) {
    val bitmaps = RingBitmaps.render(context, size, segments = view.target, filled = view.sessions, fraction = view.fraction)
    Box(
        modifier = GlanceModifier.size(size).semantics { contentDescription = view.ringContentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Image(ImageProvider(bitmaps.track), contentDescription = null, modifier = GlanceModifier.size(size), colorFilter = ColorFilter.tint(WColors.Track))
        Image(
            ImageProvider(bitmaps.progress),
            contentDescription = null,
            modifier = GlanceModifier.size(size),
            colorFilter = ColorFilter.tint(if (view.paused) WColors.TextLow else WColors.Accent),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(view.ringValue, style = if (size >= 88.dp) WType.ringValueLarge else WType.ringValue, maxLines = 1)
            Text(view.ringUnit, style = WType.ringUnit, maxLines = 1)
        }
    }
}

internal object RingBitmaps {
    data class Ring(val track: Bitmap, val progress: Bitmap)

    private const val MAX_SEGMENTS = 7
    private const val GAP_DEGREES = 14f

    fun render(context: Context, size: Dp, segments: Int, filled: Int, fraction: Float): Ring {
        val density = context.resources.displayMetrics.density
        val px = max(1, (size.value * density).toInt())
        val stroke = px * 0.085f
        val inset = stroke / 2f + 1f
        val oval = RectF(inset, inset, px - inset, px - inset)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
            color = android.graphics.Color.WHITE
        }
        val track = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val progress = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val trackCanvas = Canvas(track)
        val progressCanvas = Canvas(progress)
        if (segments in 2..MAX_SEGMENTS) {
            // Round caps reach past each arc's end by half the stroke; leave room for them in the gap.
            val radius = oval.width() / 2f
            val capDegrees = (stroke / 2f) / radius * (180f / PI.toFloat())
            val slot = 360f / segments
            val sweep = (slot - GAP_DEGREES - 2 * capDegrees).coerceAtLeast(1f)
            for (i in 0 until segments) {
                val start = -90f + i * slot + GAP_DEGREES / 2f + capDegrees
                val canvas = if (i < filled) progressCanvas else trackCanvas
                canvas.drawArc(oval, start, sweep, false, paint)
            }
        } else {
            trackCanvas.drawArc(oval, 0f, 360f, false, paint)
            if (fraction > 0f) progressCanvas.drawArc(oval, -90f, 360f * fraction.coerceIn(0f, 1f), false, paint)
        }
        return Ring(track, progress)
    }
}
