package com.fitviet.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates app/src/release/generated/baselineProfiles/baseline-prof.txt (P1-13): cold start to
 * Home, then the main tabs and lists a typical session touches (Programs, exercise library,
 * Nutrition and quick-add, Progress). Labels are the app's default Vietnamese strings.
 *
 * Needs Android 13+ or a rooted device. Run with
 *   ANDROID_SERIAL=<serial> ./gradlew :app:generateReleaseBaselineProfile
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() = rule.collect(
        packageName = TARGET_PACKAGE,
        includeInStartupProfile = true,
    ) {
        pressHome()
        startActivityAndWait()
        // Fresh install: onboarding with the pre-selected answers, then the health notice.
        repeat(3) { device.wait(Until.findObject(By.text("Tiếp tục")), 3_000L)?.click() }
        device.wait(Until.findObject(By.text("Tạo plan, tập sau")), 2_000L)?.click()
        device.wait(Until.findObject(By.text("Tôi đã hiểu")), 3_000L)?.click()
        device.wait(Until.hasObject(By.text("Trang chủ")), WAIT_MS)

        flingIfScrollable()
        tab("Giáo án")
        flingIfScrollable()
        device.findObject(By.text("Thư viện bài tập"))?.let {
            it.click()
            device.wait(Until.hasObject(By.text("Cẩm nang")), WAIT_MS)
            flingIfScrollable()
            device.pressBack()
        }
        tab("Dinh dưỡng")
        device.wait(Until.findObject(By.text("Thêm nhanh")), WAIT_MS)?.let {
            it.click()
            device.wait(Until.hasObject(By.text("Gần đây")), WAIT_MS)
            device.pressBack()
        }
        tab("Tiến độ")
        flingIfScrollable()
        tab("Trang chủ")
    }

    private fun androidx.benchmark.macro.MacrobenchmarkScope.tab(label: String) {
        device.wait(Until.findObject(By.text(label)), WAIT_MS)?.click()
        device.waitForIdle()
    }

    private fun androidx.benchmark.macro.MacrobenchmarkScope.flingIfScrollable() {
        val list = device.findObject(By.scrollable(true)) ?: return
        list.setGestureMargin(device.displayWidth / 5)
        list.fling(Direction.DOWN)
        device.waitForIdle()
        list.fling(Direction.UP)
        device.waitForIdle()
    }

    private companion object {
        /** The plugin's non-minified release variant, under its own package (app/build.gradle.kts). */
        const val TARGET_PACKAGE = "com.fitviet.app.baselineprofile"
        const val WAIT_MS = 10_000L
    }
}
