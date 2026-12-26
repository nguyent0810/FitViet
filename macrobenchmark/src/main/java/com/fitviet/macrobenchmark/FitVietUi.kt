package com.fitviet.macrobenchmark

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until

/** The app under test: the `benchmark` build type (see app/build.gradle.kts). */
const val TARGET_PACKAGE = "com.fitviet.app.benchmark"

private const val WAIT_MS = 10_000L

/**
 * UI steps shared by the benchmarks. Elements are found by their Vietnamese labels (the app's
 * default language), so a fresh install with default settings is assumed.
 */
object FitVietUi {
    /** On a fresh install: finish onboarding with the pre-selected answers and accept the health
     * notice, so later iterations start on Home. Does nothing once onboarding is done. */
    fun MacrobenchmarkScope.ensureOnboarded() {
        pressHome()
        startActivityAndWait()
        repeat(3) {
            val next = device.wait(Until.findObject(By.text("Tiếp tục")), 3_000L) ?: return@repeat
            next.click()
            device.waitForIdle()
        }
        device.wait(Until.findObject(By.text("Tạo plan, tập sau")), 2_000L)?.click()
        device.wait(Until.findObject(By.text("Tôi đã hiểu")), 3_000L)?.click()
        waitForHome()
    }

    fun MacrobenchmarkScope.waitForHome() {
        device.wait(Until.hasObject(By.text("Trang chủ")), WAIT_MS)
    }

    fun MacrobenchmarkScope.openTab(label: String) {
        val tab = device.wait(Until.findObject(By.text(label)), WAIT_MS) ?: error("Tab '$label' not found")
        tab.click()
        device.waitForIdle()
    }

    fun MacrobenchmarkScope.openExerciseLibrary() {
        openTab("Giáo án")
        val entry = scrollUntilFound("Thư viện bài tập") ?: error("Exercise library entry not found")
        entry.click()
        device.wait(Until.hasObject(By.text("Cẩm nang")), WAIT_MS)
        device.waitForIdle()
    }

    fun MacrobenchmarkScope.openNutritionQuickAdd() {
        openTab("Dinh dưỡng")
        val quickAdd = device.wait(Until.findObject(By.text("Thêm nhanh")), WAIT_MS) ?: error("Quick add not found")
        quickAdd.click()
        device.wait(Until.hasObject(By.text("Gần đây")), WAIT_MS)
    }

    /** Flings the main scrollable down and back up, the frame-timing workload. */
    fun MacrobenchmarkScope.flingMainList() {
        val list = device.findObject(By.scrollable(true)) ?: error("No scrollable list on screen")
        list.setGestureMargin(device.displayWidth / 5)
        repeat(2) {
            list.fling(Direction.DOWN)
            device.waitForIdle()
        }
        list.fling(Direction.UP)
        device.waitForIdle()
    }

    private fun MacrobenchmarkScope.scrollUntilFound(text: String): UiObject2? {
        device.wait(Until.findObject(By.text(text)), 2_000L)?.let { return it }
        val list = device.findObject(By.scrollable(true)) ?: return null
        repeat(6) {
            list.scroll(Direction.DOWN, 0.8f)
            device.findObject(By.text(text))?.let { return it }
        }
        return null
    }
}
