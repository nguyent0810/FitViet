package com.fitviet.app.debug

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.fitviet.app.ui.common.hrMinTouchTarget
import com.fitviet.app.ui.theme.FitVietTheme
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrPalettes
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.workout.RestBar
import java.util.Locale

/**
 * W1-E — the "type test room" (debug builds only). Shows every [HrType] tier with stacked Vietnamese
 * diacritics, the text colours on their surfaces, and the workout rest bar in its two states, so a
 * font-scale or palette change can be checked in one screenshot instead of a walk through the app.
 *
 * ```
 * adb shell am start -n com.fitviet.app/com.fitviet.app.debug.TypeTestRoomActivity --es theme light --ei part 0
 * ```
 * Add `--ef fontScale 1.3` (or 2.0) to render at another font scale without touching the device-wide
 * setting; `adb shell settings put system font_scale` works too (restore 1.0 afterwards).
 * `part`: 0 = display/headline/title tiers, 1 = label/body/caption tiers and colours, 2 = rest bar.
 */
class TypeTestRoomActivity : ComponentActivity() {
    /** Always Vietnamese (the app's default language), so the real components show their diacritics. */
    override fun attachBaseContext(newBase: Context) {
        val config = Configuration(newBase.resources.configuration).apply { setLocale(Locale("vi")) }
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val light = intent.getStringExtra("theme") == "light"
        HrColors.palette = if (light) HrPalettes.Light else HrPalettes.Dark
        val part = intent.getIntExtra("part", 0)
        val fontScaleExtra = intent.getFloatExtra("fontScale", 0f)
        setContent {
            // Optional local font scale, so the room can be shot at 1.3 / 2.0 without changing the
            // device-wide setting other apps (and other test runs) share.
            val base = LocalDensity.current
            val density = if (fontScaleExtra > 0f) Density(base.density, fontScaleExtra) else base
            CompositionLocalProvider(LocalDensity provides density) {
                FitVietTheme {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(HrColors.Bg)
                            .systemBarsPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val scale = LocalDensity.current.fontScale
                        Text(
                            text = "Phòng thử chữ · ${if (light) "Sáng" else "Tối"} · cỡ chữ ${"%.1f".format(scale)} · phần $part",
                            style = HrType.overline,
                            color = HrColors.Accent,
                        )
                        when (part) {
                            0 -> Tiers(LARGE_TIERS)
                            1 -> {
                                Tiers(SMALL_TIERS)
                                Colours()
                            }
                            else -> RestStates()
                        }
                    }
                }
            }
        }
    }
}

private const val SAMPLE = "Ễ Ẩ Ặ Ỗ Ừ Ỷ · Đẩy ngực tạ đòn 62,5 kg"

private val LARGE_TIERS: List<Pair<String, TextStyle>> = listOf(
    "displayXL 56" to HrType.displayXL,
    "displayL 48" to HrType.displayL,
    "displayM 36" to HrType.displayM,
    "displayS 30" to HrType.displayS,
    "headlineL 26" to HrType.headlineL,
    "headlineM 22" to HrType.headlineM,
    "titleL 20" to HrType.titleL,
    "titleM 18" to HrType.titleM,
    "titleS 16" to HrType.titleS,
)

private val SMALL_TIERS: List<Pair<String, TextStyle>> = listOf(
    // Smallest first: at font scale 2.0 these are the ones that must still fit on the first screen.
    "caption 12" to HrType.caption,
    "overline 12" to HrType.overline,
    "bodyXS 12" to HrType.bodyXS,
    "labelXS 12" to HrType.labelXS,
    "bodyS 13" to HrType.bodyS,
    "labelS 13" to HrType.labelS,
    "bodyM 14" to HrType.bodyM,
    "labelM 14" to HrType.labelM,
    "labelL 15" to HrType.labelL,
    "bodyL 16" to HrType.bodyL,
    "button 16" to HrType.button,
)

@Composable
private fun Tiers(tiers: List<Pair<String, TextStyle>>) {
    tiers.forEach { (name, style) ->
        Column {
            Text(text = name, style = HrType.caption, color = HrColors.TextFaint)
            Text(text = if (style == HrType.overline) SAMPLE.uppercase() else SAMPLE, style = style, color = HrColors.TextHi)
        }
    }
}

@Composable
private fun Colours() {
    val surfaces = listOf("bg" to HrColors.Bg, "surface" to HrColors.Surface, "surfaceAccent" to HrColors.SurfaceAccent)
    surfaces.forEach { (name, colour) ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(HrShapes.CardSmall)
                .background(colour)
                .border(1.dp, HrColors.Border, HrShapes.CardSmall)
                .padding(12.dp),
        ) {
            Text(text = name, style = HrType.caption, color = HrColors.TextFaint)
            Text(text = "TextHi · Ễ Ẩ ặ", style = HrType.bodyS, color = HrColors.TextHi)
            Text(text = "TextMid · Ễ Ẩ ặ", style = HrType.bodyS, color = HrColors.TextMid)
            Text(text = "TextLow · Ễ Ẩ ặ", style = HrType.bodyS, color = HrColors.TextLow)
            Text(text = "TextFaint · Ễ Ẩ ặ", style = HrType.bodyS, color = HrColors.TextFaint)
            Text(text = "Accent · Ễ Ẩ ặ", style = HrType.bodyS, color = HrColors.Accent)
            Text(text = "Danger · Ễ Ẩ ặ", style = HrType.bodyS, color = HrColors.Danger)
        }
    }
}

@Composable
private fun RestStates() {
    Text(text = "Đang nghỉ", style = HrType.labelM, color = HrColors.TextMid)
    RestBar(
        secondsRemaining = 59,
        totalSeconds = 90,
        nextLabel = "Tiếp theo: Set 3 · 62,5 kg × 8 reps",
        onSubtract = {},
        onAdd = {},
        onSkip = {},
    )
    Text(text = "Đã xong các set của bài", style = HrType.labelM, color = HrColors.TextMid)
    RestBar(
        secondsRemaining = 12,
        totalSeconds = 90,
        nextLabel = "Đã xong các set của bài này",
        onSubtract = {},
        onAdd = {},
        onSkip = {},
    )
    Text(text = "hrMinTouchTarget (48 dp)", style = HrType.labelM, color = HrColors.TextMid)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        listOf("A", "Ễ", "+15").forEach { label ->
            Box(
                modifier = Modifier
                    .hrMinTouchTarget()
                    .clip(HrShapes.ButtonSmall)
                    .border(1.dp, HrColors.BorderAccentDim, HrShapes.ButtonSmall)
                    .clickable {},
                contentAlignment = Alignment.Center,
            ) {
                Text(text = label, style = HrType.labelL, color = HrColors.Accent, modifier = Modifier.padding(horizontal = 8.dp))
            }
        }
    }
}
