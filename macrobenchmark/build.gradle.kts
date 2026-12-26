// P1-13 macrobenchmarks: cold start to Home, scrolling Programs and the exercise library, opening
// Nutrition quick-add. Runs against the app's `benchmark` build type (release + R8, debug-signed,
// package com.fitviet.app.benchmark so it never replaces a dev or user install):
//   ANDROID_SERIAL=<serial> ./gradlew :macrobenchmark:connectedBenchmarkAndroidTest
// Results: macrobenchmark/build/outputs/connected_android_test_additional_output/.
plugins {
    alias(libs.plugins.android.test)
}

android {
    namespace = "com.fitviet.macrobenchmark"
    // Compose 1.13 (BOM 2026.12) needs compile SDK 37.1 or later; 37.2 is the newest stable platform.
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        minSdk = 28
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Emulators give unreliable absolute numbers; allow them for smoke runs and say so in the
        // results (docs/perf/). Official numbers come from a real device.
        testInstrumentationRunnerArguments["androidx.benchmark.suppressErrors"] = "EMULATOR"
    }

    buildTypes {
        // Matches the app's `benchmark` build type. The test APK itself may be debuggable.
        create("benchmark") {
            isDebuggable = true
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    targetProjectPath = ":app"
    experimentalProperties["android.experimental.self-instrumenting"] = true
}

dependencies {
    implementation(libs.androidx.test.junit)
    implementation(libs.androidx.test.runner)
    implementation(libs.androidx.uiautomator)
    implementation(libs.androidx.benchmark.macro.junit4)
}

// Only the benchmark variant is meaningful here.
androidComponents {
    beforeVariants(selector().all()) { it.enable = it.buildType == "benchmark" }
}
