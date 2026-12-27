package com.fitviet.app.debug

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.fitviet.app.ui.exercise.motion.ExerciseAnimation
import com.fitviet.app.ui.exercise.motion.MotionLibrary
import com.fitviet.app.ui.exercise.motion.MotionPatterns
import com.fitviet.app.ui.exercise.motion.MotionRenderFlags
import com.fitviet.app.ui.exercise.motion.MotionRuntime
import com.fitviet.app.ui.theme.FitVietTheme
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrPalettes
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Phase-1 exercise animation prototype gallery (debug builds only; docs/research/2026-12-27-exercise-motion-system.md).
 *
 * ```
 * adb shell am start -n <package>/com.fitviet.app.debug.MotionGalleryActivity --es theme light|dark
 *     [--es mode grid|sheet|solo] [--es id back_squat]
 * ```
 * - grid (default): all authored exercises animating, each with its 56 dp still thumbnail.
 * - sheet: one exercise frozen at 6 points of the rep plus its still (device contact sheets).
 * - solo: one exercise animating large, with the measured scene-build cost per frame.
 *
 * `--es off strokes,radials` switches draw passes off for profiling (`dumpsys gfxinfo`).
 */
class MotionGalleryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        HrColors.palette = if (intent.getStringExtra("theme") == "light") HrPalettes.Light else HrPalettes.Dark
        val mode = intent.getStringExtra("mode") ?: "grid"
        val id = intent.getStringExtra("id")
        intent.getStringExtra("off")?.split(',')?.forEach {
            when (it) {
                "strokes" -> MotionRenderFlags.strokes = false
                "radials" -> MotionRenderFlags.radials = false
            }
        }
        val entries = MotionLibrary.load(this).entries.values.toList()
        val runtimes = entries.map { it.nameVi to MotionRuntime(MotionPatterns.build(it.request)) }
        setContent {
            FitVietTheme {
                Box(Modifier.fillMaxSize().background(HrColors.Bg).systemBarsPadding()) {
                    val selected = runtimes.firstOrNull { it.second.spec.id == id } ?: runtimes.first()
                    when (mode) {
                        "sheet" -> Sheet(selected.first, selected.second)
                        "solo" -> Solo(selected.first, selected.second)
                        else -> Grid(runtimes)
                    }
                }
            }
        }
    }
}

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    Box(
        modifier
            .clip(HrShapes.CardRegular)
            .background(HrColors.IllustrationPaper)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular),
    ) { content() }
}

@Composable
private fun Grid(runtimes: List<Pair<String, MotionRuntime>>) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(runtimes, key = { it.second.spec.id }) { (name, rt) ->
            Card(Modifier.fillMaxWidth().aspectRatio(0.9f)) {
                ExerciseAnimation(rt, Modifier.fillMaxSize().padding(top = 18.dp), contentDescription = name)
                Text(name, style = HrType.caption, color = HrColors.TextMid, modifier = Modifier.padding(8.dp))
                Card(Modifier.align(Alignment.BottomEnd).padding(6.dp).size(56.dp)) {
                    ExerciseAnimation(rt, Modifier.fillMaxSize(), still = true)
                }
            }
        }
    }
}

@Composable
private fun Sheet(name: String, rt: MotionRuntime) {
    Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("$name · ${rt.spec.id}", style = HrType.labelL, color = HrColors.TextHi)
        val cycle = rt.clip.cycleSeconds
        for (row in 0 until 3) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (col in 0 until 2) {
                    val i = row * 2 + col
                    val t = cycle * i / 6f
                    Card(Modifier.weight(1f).aspectRatio(1.18f)) {
                        ExerciseAnimation(rt, Modifier.fillMaxSize(), frozenAtSeconds = t)
                        Text("%.2f s".format(t), style = HrType.caption, color = HrColors.TextLow, modifier = Modifier.padding(6.dp))
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Card(Modifier.size(56.dp)) { ExerciseAnimation(rt, Modifier.fillMaxSize(), still = true) }
            Card(Modifier.size(96.dp)) { ExerciseAnimation(rt, Modifier.fillMaxSize(), still = true) }
            Text("still · ${rt.spec.staticPose}", style = HrType.caption, color = HrColors.TextLow)
        }
    }
}

@Composable
private fun Solo(name: String, rt: MotionRuntime) {
    // Scene-build cost per frame (pose solve + IK + projection + paths), measured off the main thread.
    val cost by produceState("…", rt) {
        value = withContext(Dispatchers.Default) {
            repeat(120) { rt.scene(it / 60f) }
            val n = 600
            val t0 = System.nanoTime()
            repeat(n) { rt.scene(rt.clip.cycleSeconds * it / n) }
            "%.2f ms / frame (build)".format((System.nanoTime() - t0) / 1e6 / n)
        }
    }
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(name, style = HrType.labelL, color = HrColors.TextHi)
        Card(Modifier.fillMaxWidth().height(420.dp)) {
            ExerciseAnimation(rt, Modifier.fillMaxSize(), contentDescription = name)
        }
        Text(cost, style = HrType.caption, color = HrColors.TextLow)
    }
}
