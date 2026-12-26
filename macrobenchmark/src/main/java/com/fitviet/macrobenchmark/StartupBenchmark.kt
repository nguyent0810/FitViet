package com.fitviet.macrobenchmark

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fitviet.macrobenchmark.FitVietUi.ensureOnboarded
import com.fitviet.macrobenchmark.FitVietUi.waitForHome
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Cold start to Home (P1-13, target TTID ≤ 700 ms on a mid-range phone). Compares no AOT
 * compilation with the bundled baseline profile; the difference is what the profile buys.
 */
@RunWith(AndroidJUnit4::class)
class StartupBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun coldStartNoCompilation() = startup(CompilationMode.None())

    @Test
    fun coldStartBaselineProfile() = startup(CompilationMode.Partial(BaselineProfileMode.Require))

    private fun startup(mode: CompilationMode) = rule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = mode,
        startupMode = StartupMode.COLD,
        iterations = ITERATIONS,
        setupBlock = { ensureOnboarded() },
    ) {
        pressHome()
        startActivityAndWait()
        waitForHome()
    }

    private companion object {
        const val ITERATIONS = 10
    }
}
