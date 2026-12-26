package com.fitviet.app.ui.recap.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.fitviet.app.util.saveBitmapForSharing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Where badge and recap images go. The screens only know this interface, so the shared share
 * utility (`ui/share`, built in parallel) can replace [ShareSheetImageSharer] without touching them,
 * and tests can pass a fake.
 */
fun interface HighlightImageSharer {
    /** Hands [image] to the user's chosen app. [fileName] is a cache file name; [title] labels the share. */
    suspend fun share(image: ImageBitmap, fileName: String, title: String)
}

/**
 * Today's implementation: a PNG in the cache (via the existing FileProvider path) sent through the
 * Android share sheet, with a [ClipData] so the sheet can show a thumbnail and [Intent.EXTRA_TITLE]
 * for its headline.
 */
class ShareSheetImageSharer(private val context: Context) : HighlightImageSharer {
    override suspend fun share(image: ImageBitmap, fileName: String, title: String) {
        val uri = withContext(Dispatchers.IO) { saveBitmapForSharing(context, image.asAndroidBitmap(), fileName) }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, title)
            clipData = ClipData.newRawUri(title, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, title))
    }
}

@Composable
fun rememberShareSheetSharer(): HighlightImageSharer {
    val context = LocalContext.current
    return remember(context) { ShareSheetImageSharer(context) }
}

/** Width of the design canvas share cards are laid out on, in dp. Rendered at [SHARE_WIDTH_PX]. */
const val SHARE_CANVAS_DP = 360
const val SHARE_WIDTH_PX = 1080

/** Handle to grab the bitmap of an [OffscreenShareCard]. */
class ShareCardCapture internal constructor(internal val layer: GraphicsLayer) {
    suspend fun capture(): ImageBitmap = layer.toImageBitmap()
}

@Composable
fun rememberShareCardCapture(): ShareCardCapture {
    val graphicsContext = LocalGraphicsContext.current
    val layer = remember { graphicsContext.createGraphicsLayer() }
    DisposableEffect(layer) { onDispose { graphicsContext.releaseGraphicsLayer(layer) } }
    return remember(layer) { ShareCardCapture(layer) }
}

/**
 * Lays [content] out on a fixed [SHARE_CANVAS_DP]-wide canvas rendered at exactly [SHARE_WIDTH_PX]
 * pixels wide (and [heightPx] tall), whatever the phone's density or font scale, and records it into
 * [capture] without drawing it on screen. Hidden from accessibility services. Place it anywhere; it
 * takes no space.
 */
@Composable
fun OffscreenShareCard(capture: ShareCardCapture, heightPx: Int, content: @Composable () -> Unit) {
    val screenDensity = LocalDensity.current
    val widthDp = with(screenDensity) { SHARE_WIDTH_PX.toDp() }
    val heightDp = with(screenDensity) { heightPx.toDp() }
    val cardDensity = Density(density = SHARE_WIDTH_PX / SHARE_CANVAS_DP.toFloat(), fontScale = 1f)
    Box(modifier = Modifier.size(0.dp).clearAndSetSemantics { }) {
        Box(
            modifier = Modifier
                .wrapContentSize(align = Alignment.TopStart, unbounded = true)
                .requiredSize(widthDp, heightDp)
                .drawWithContent {
                    // DrawScope's own `GraphicsLayer.record(size)` swaps this scope's canvas for the
                    // layer's while the block runs, so drawContent() lands in the layer and nothing is
                    // drawn on screen. (The 3-argument overload would hand the block a fresh scope and
                    // drawContent() would still paint the window.)
                    with(capture.layer) { record(size = IntSize(SHARE_WIDTH_PX, heightPx)) { this@drawWithContent.drawContent() } }
                },
        ) {
            CompositionLocalProvider(LocalDensity provides cardDensity) { content() }
        }
    }
}
