package com.fitviet.macrobenchmark

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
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

    /** A warm start returns to whatever screen the previous iteration left open (a sheet, the
     * exercise library): go back until the bottom navigation shows again. */
    fun MacrobenchmarkScope.backToTabs() {
        repeat(4) {
            if (device.wait(Until.hasObject(By.text("Trang chủ")), 1_500L)) return
            device.pressBack()
            device.waitForIdle()
        }
        if (!device.hasObject(By.text("Trang chủ"))) {
            startActivityAndWait()
            waitForHome()
        }
    }

    fun MacrobenchmarkScope.openTab(label: String) {
        backToTabs()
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
        val quickAdd = device.wait(Until.findObject(By.textContains("Thêm nhanh")), WAIT_MS) ?: error("Quick add not found")
        quickAdd.click()
        device.wait(Until.hasObject(By.text("Gần đây")), WAIT_MS)
    }

    /** Flings the main scrollable down twice and back up, the frame-timing workload. The node is
     * looked up again for each gesture: Compose may replace it while the list moves. */
    fun MacrobenchmarkScope.flingMainList() {
        for (direction in listOf(Direction.DOWN, Direction.DOWN, Direction.UP)) {
            try {
                val list = device.findObject(By.scrollable(true)) ?: error("No scrollable list on screen")
                list.setGestureMargin(device.displayWidth / 5)
                list.fling(direction)
            } catch (e: StaleObjectException) {
                // Re-composed mid-gesture; the next gesture looks it up again.
            }
            device.waitForIdle()
        }
    }

    private fun MacrobenchmarkScope.scrollUntilFound(text: String): UiObject2? {
        // Rows with merged semantics expose "title, subtitle" as one text, hence textContains.
        device.wait(Until.findObject(By.textContains(text)), 2_000L)?.let { return it }
        repeat(8) {
            try {
                device.findObject(By.scrollable(true))?.scroll(Direction.DOWN, 0.8f)
            } catch (e: StaleObjectException) {
                // Re-composed while scrolling; look it up again on the next round.
            }
            device.findObject(By.textContains(text))?.let { return it }
        }
        return null
    }
}
