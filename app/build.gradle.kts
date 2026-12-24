plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.fitviet.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.fitviet.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            // R8: code shrinking + optimisation + obfuscation, then resource shrinking on top (which
            // requires minification). App-specific keep rules live in proguard-rules.pro; Room,
            // Compose, lifecycle, AppCompat and coroutines ship their own consumer rules.
            // No signingConfig here on purpose — release artifacts are signed outside the repo.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }
}

// Room writes the schema of every database version to app/schemas/ (checked in). From schema v23
// on, each version bump ships a real Migration (see FitVietDatabase) and these JSON files are the
// reference a migration is written and reviewed against.
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.kotlinx.coroutines.android)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.animation)

    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    // Phase 2 checkpoint fix — ProgramTransferTest/MealPlanTemplateCodecTest call real
    // org.json.JSONObject methods (put/getString/...), which the android.jar unit-test stub throws
    // on unconditionally. A real implementation ahead of the stub on the test classpath is used
    // (rather than `unitTests.isReturnDefaultValues = true`) specifically so these codecs' actual
    // parsing/validation logic — including the new goal/splitTemplate/CUSTOM-rejection rules — is
    // genuinely exercised, not just made to not-throw.
    testImplementation("org.json:json:20240303")
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
}
