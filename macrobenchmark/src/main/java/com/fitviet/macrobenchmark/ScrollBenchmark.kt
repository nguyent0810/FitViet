package com.fitviet.macrobenchmark

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fitviet.macrobenchmark.FitVietUi.ensureOnboarded
import com.fitviet.macrobenchmark.FitVietUi.flingMainList
import com.fitviet.macrobenchmark.FitVietUi.openExerciseLibrary
import com.fitviet.macrobenchmark.FitVietUi.openNutritionQuickAdd
import com.fitviet.macrobenchmark.FitVietUi.openTab
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Frame timing (P1-13 targets: P50 ≤ 8 ms, P90 ≤ 16 ms, P99 ≤ 32 ms) for the main lists and the
 * quick-add sheet, with the baseline profile applied. */
@RunWith(AndroidJUnit4::class)
class ScrollBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun scrollProgramsList() = frames(setup = { openTab("Giáo án") }) { flingMainList() }

    @Test
    fun scrollExerciseLibrary() = frames(setup = { openExerciseLibrary() }) { flingMainList() }

    @Test
    fun openNutritionQuickAdd() = frames(setup = { openTab("Trang chủ") }) { openNutritionQuickAdd() }

    private fun frames(
        setup: androidx.benchmark.macro.MacrobenchmarkScope.() -> Unit,
        measure: androidx.benchmark.macro.MacrobenchmarkScope.() -> Unit,
    ) = rule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(BaselineProfileMode.Require),
        startupMode = StartupMode.WARM,
        iterations = ITERATIONS,
        setupBlock = {
            ensureOnboarded()
            setup()
        },
        measureBlock = measure,
    )

    private companion object {
        const val ITERATIONS = 5
    }
}
