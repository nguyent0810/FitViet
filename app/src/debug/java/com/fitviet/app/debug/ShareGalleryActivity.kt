package com.fitviet.app.debug

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.domain.achievements.AchievementCatalog
import com.fitviet.app.domain.achievements.AchievementItem
import com.fitviet.app.domain.achievements.AchievementProgress
import com.fitviet.app.ui.achievements.FinishNewBadgesCard
import com.fitviet.app.ui.common.HrFeedbackProvider
import com.fitviet.app.ui.share.ShareCardInput
import com.fitviet.app.ui.share.ShareCardModel
import com.fitviet.app.ui.share.ShareCardPreview
import com.fitviet.app.ui.share.ShareCardSheet
import com.fitviet.app.ui.share.ShareCardStyle
import com.fitviet.app.ui.share.SharePr
import com.fitviet.app.ui.share.ShareRatio
import com.fitviet.app.ui.share.ShareTemplate
import com.fitviet.app.ui.share.ShareTheme
import com.fitviet.app.ui.theme.FitVietTheme
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrPalettes
import com.fitviet.app.ui.workout.LivePr
import com.fitviet.app.ui.workout.PlannedSet
import com.fitviet.app.ui.workout.finish.ExerciseComparison
import com.fitviet.app.ui.workout.finish.FinishComparison
import com.fitviet.app.ui.workout.finish.FinishExtras
import com.fitviet.app.ui.workout.finish.FinishSummary
import com.fitviet.app.ui.workout.finish.FinishWeek
import com.fitviet.app.ui.workout.finish.SessionFinishedScreen
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.delay

/**
 * W1-A / W2-D gallery (debug builds only): renders the share cards and the finish screen from sample
 * data, so every variant can be exported or screenshotted without training a session first.
 *
 * Export all 12 share cards (3 templates × 2 ratios × 2 themes) as the real 1080-px PNGs, through the
 * same capture path as the share sheet, into the app's external files dir (`files/share/`):
 * ```
 * adb shell am start -n <pkg>/com.fitviet.app.debug.ShareGalleryActivity --es mode cards
 * adb pull /sdcard/Android/data/<pkg>/files/share/
 * ```
 * `--es sample bodyweight|long|nopr` swaps the sample session.
 *
 * Finish screen: `--es mode finish --es variant plain|pr|week|first --es theme light`, optionally
 * `--ef fontScale 2.0` and `--ez small true` (360×640 dp frame), `--ez sheet true` (opens the sheet),
 * `--ez badges true` (the "Huy hiệu mới" card with three sample badges).
 */
class ShareGalleryActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        val config = Configuration(newBase.resources.configuration).apply { setLocale(Locale.forLanguageTag("vi")) }
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val light = intent.getStringExtra("theme") == "light"
        HrColors.palette = if (light) HrPalettes.Light else HrPalettes.Dark
        val mode = intent.getStringExtra("mode") ?: "cards"
        val sample = intent.getStringExtra("sample") ?: "full"
        val variant = intent.getStringExtra("variant") ?: "pr"
        val fontScale = intent.getFloatExtra("fontScale", 0f)
        val small = intent.getBooleanExtra("small", false)
        val sheet = intent.getBooleanExtra("sheet", false)
        val badges = intent.getBooleanExtra("badges", false)
        val outDir = File(getExternalFilesDir(null), "share").apply { mkdirs() }
        setContent {
            val base = LocalDensity.current
            val density = if (fontScale > 0f) Density(base.density, fontScale) else base
            CompositionLocalProvider(LocalDensity provides density) {
                FitVietTheme {
                    HrFeedbackProvider {
                        Box(Modifier.fillMaxSize().background(HrColors.BgDeep).systemBarsPadding(), contentAlignment = Alignment.TopStart) {
                            when (mode) {
                                "finish" -> {
                                    val frame = if (small) Modifier.requiredSize(360.dp, 640.dp) else Modifier.fillMaxSize()
                                    Box(frame.background(HrColors.BgDeep)) { FinishSample(variant, openSheet = sheet, withBadges = badges) }
                                }
                                else -> CardExporter(sampleModel(sample), sample, outDir)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CardExporter(model: ShareCardModel, sample: String, outDir: File) {
    val styles = remember {
        ShareTemplate.entries.flatMap { t -> ShareRatio.entries.flatMap { r -> ShareTheme.entries.map { th -> ShareCardStyle(t, r, th) } } }
            .filter { it.template in model.availableTemplates }
    }
    var index by remember { mutableIntStateOf(0) }
    val layer = rememberGraphicsLayer()
    val style = styles[index]
    ShareCardPreview(model = model, style = style, layer = layer, modifier = Modifier.fillMaxSize())
    LaunchedEffect(index) {
        delay(600) // fonts and first frames
        withFrameNanos { }
        val bitmap = layer.toImageBitmap().asAndroidBitmap()
        val name = "${sample}_${style.template.name.lowercase()}_${if (style.ratio == ShareRatio.STORY) "9x16" else "4x5"}_${style.theme.name.lowercase()}.png"
        FileOutputStream(File(outDir, name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        Log.i("ShareGallery", "exported $name ${bitmap.width}x${bitmap.height}")
        if (index < styles.lastIndex) index++ else Log.i("ShareGallery", "DONE ${styles.size} cards")
    }
}

private fun sampleModel(sample: String): ShareCardModel {
    val base = ShareCardInput(
        sessionTitle = "Thân trên A · Đẩy",
        date = LocalDate.of(2026, 12, 26),
        durationSeconds = 58 * 60 + 12,
        totalVolumeKg = 12_450.0,
        workingSets = 22,
        totalReps = 186,
        prs = listOf(
            SharePr("Đẩy ngực ngang với tạ đòn", 82.5),
            SharePr("Kéo xô trước ngực", 60.0),
            SharePr("Đẩy vai ngồi tạ đơn", 35.0),
        ),
        muscles = listOf(MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.DELTOIDS, MuscleGroup.TRICEPS),
        weekStreak = 6,
    )
    val input = when (sample) {
        "bodyweight" -> base.copy(
            sessionTitle = "Xà, công viên · Toàn thân",
            totalVolumeKg = 0.0,
            totalReps = 214,
            prs = listOf(SharePr("Hít xà sấp tay", 0.0, reps = 14)),
            muscles = listOf(MuscleGroup.BACK, MuscleGroup.BICEPS, MuscleGroup.ABS),
            weekStreak = 0,
        )
        "long" -> base.copy(
            sessionTitle = "Ngày Chân Siêu Nặng Ưu Tiên Mông Đùi Sau Và Bắp Chân Trước Tết",
            prs = base.prs + SharePr("Đạp đùi máy nghiêng 45 độ biên độ đầy đủ", 180.0) + SharePr("Gánh tạ đòn sau gáy", 100.0),
        )
        "nopr" -> base.copy(prs = emptyList(), weekStreak = 2)
        else -> base
    }
    return ShareCardModel.from(input)
}

@Composable
private fun FinishSample(variant: String, openSheet: Boolean, withBadges: Boolean = false) {
    val prs = listOf(LivePr(1, 1, "Đẩy ngực ngang với tạ đòn", 82.5), LivePr(2, 2, "Kéo xô trước ngực", 60.0))
    val comparison = FinishComparison(
        volumeDeltaKg = 450.0,
        repsDelta = 2,
        exercisesCompared = 5,
        rows = listOf(
            ExerciseComparison("Đẩy ngực ngang với tạ đòn", PlannedSet(80.0, 6), PlannedSet(82.5, 6), 180.0),
            ExerciseComparison("Kéo xô trước ngực", PlannedSet(57.5, 10), PlannedSet(60.0, 10), 150.0),
            ExerciseComparison("Đẩy vai ngồi tạ đơn", PlannedSet(32.5, 8), PlannedSet(32.5, 10), 65.0),
        ),
    )
    val summary = FinishSummary(
        dayLabel = "Thân trên A",
        elapsedSeconds = 58 * 60 + 12,
        volumeKg = 12_450.0,
        workingSets = 22,
        totalReps = 186,
        kcal = 290,
        prs = if (variant == "pr") prs else emptyList(),
        muscles = listOf(MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.DELTOIDS, MuscleGroup.TRICEPS),
        comparison = if (variant == "first") null else comparison,
        notes = "",
        planNumber = if (variant == "first") 1 else 7,
        planTotal = 16,
        savedTemplateName = null,
        backdatedStartMillis = null,
        streakWeeks = 5,
    )
    val week = when (variant) {
        "week" -> FinishWeek(before = 2, after = 3, target = 3, justMet = true, alreadyMet = false, streakWeeks = 6, paused = false, remaining = 0, daysLeft = 2)
        "first" -> FinishWeek(before = 0, after = 1, target = 2, justMet = false, alreadyMet = false, streakWeeks = 0, paused = false, remaining = 1, daysLeft = 3)
        else -> FinishWeek(before = 1, after = 2, target = 4, justMet = false, alreadyMet = false, streakWeeks = 5, paused = false, remaining = 2, daysLeft = 4)
    }
    val extras = FinishExtras(loaded = true, week = week, isFirstSession = variant == "first", sessionUuid = "sample")
    var showSheet by remember { mutableStateOf(openSheet) }
    SessionFinishedScreen(
        summary = summary,
        extras = extras,
        onShare = { showSheet = true },
        onSaveTemplate = {},
        onBackToHome = {},
        onFeelChange = {},
        onNotesChange = {},
        newBadges = {
            if (withBadges) {
                val today = LocalDate.of(2026, 12, 27)
                val items = listOf("sessions_10", "pr_first", "volume_4t").map { id ->
                    val achievement = AchievementCatalog.byId(id)!!
                    AchievementItem(AchievementProgress(achievement, achievement.target, today), unlockedOn = today, isNew = true)
                }
                FinishNewBadgesCard(badges = items)
            }
        },
    )
    if (showSheet) {
        ShareCardSheet(
            model = ShareCardModel.from(summary.toShareInput("Thân trên A", 6, LocalDate.of(2026, 12, 26))),
            onDismiss = { showSheet = false },
            shareText = "Vừa hoàn thành buổi tập",
            initialStyle = ShareCardStyle(template = if (summary.prs.isNotEmpty()) ShareTemplate.PR else ShareTemplate.SUMMARY),
        )
    }
}
