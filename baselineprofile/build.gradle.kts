// P1-13 baseline profile generator. Produces app/src/release/generated/baselineProfiles/ when run
// on a device:
//   ANDROID_SERIAL=<serial> ./gradlew :app:generateReleaseBaselineProfile
// Needs Android 13+ (API 33) or a rooted device (API 28+). ANDROID_SERIAL limits the run to one
// device; without it, every connected device is used. See docs/perf/2026-12-26-baseline.md.
plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.baselineprofile)
}

android {
    namespace = "com.fitviet.baselineprofile"
    // Compose 1.13 (BOM 2026.12) needs compile SDK 37.1 or later; 37.2 is the newest stable platform.
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        minSdk = 28
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    targetProjectPath = ":app"
}

baselineProfile {
    // No Gradle-managed device: use the connected device selected with ANDROID_SERIAL.
    useConnectedDevices = true
}

dependencies {
    implementation(libs.androidx.test.junit)
    implementation(libs.androidx.test.runner)
    implementation(libs.androidx.uiautomator)
    implementation(libs.androidx.benchmark.macro.junit4)
}
