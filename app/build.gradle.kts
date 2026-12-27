plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    // P1-13: consumes the baseline profile produced by :baselineprofile (see baselineprofile/).
    alias(libs.plugins.baselineprofile)
}

// Release signing and version code come from outside the repo, so no secret is ever committed.
// Each value is read from an environment variable first (CI secrets), then from a Gradle property
// (~/.gradle/gradle.properties or -P on the command line). Nothing set = an unsigned release build,
// which is what CI produces on pull requests.
//   FITVIET_KEYSTORE_PATH      path to the upload keystore (.jks)
//   FITVIET_KEYSTORE_PASSWORD  keystore password
//   FITVIET_KEY_ALIAS          key alias inside the keystore
//   FITVIET_KEY_PASSWORD       key password (falls back to the keystore password)
//   FITVIET_VERSION_CODE       integer version code, e.g. the CI run number
fun releaseValue(name: String): String? =
    System.getenv(name)?.takeIf { it.isNotBlank() }
        ?: (project.findProperty(name) as String?)?.takeIf { it.isNotBlank() }

val releaseKeystorePath = releaseValue("FITVIET_KEYSTORE_PATH")
val releaseKeystorePassword = releaseValue("FITVIET_KEYSTORE_PASSWORD")
val releaseKeyAlias = releaseValue("FITVIET_KEY_ALIAS")
val releaseKeyPassword = releaseValue("FITVIET_KEY_PASSWORD") ?: releaseKeystorePassword
val hasReleaseSigning = releaseKeystorePath != null && releaseKeystorePassword != null && releaseKeyAlias != null

/** Last hand-set version code; CI overrides it with a strictly increasing run number. */
val fallbackVersionCode = 1
val ciVersionCode = releaseValue("FITVIET_VERSION_CODE")?.let { raw ->
    raw.toIntOrNull()?.takeIf { it > 0 } ?: throw GradleException("FITVIET_VERSION_CODE must be a positive integer, was '$raw'")
}

android {
    namespace = "com.fitviet.app"
    // Compose 1.13 (BOM 2026.12) needs compile SDK 37.1 or later; 37.2 is the newest stable platform.
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.fitviet.app"
        minSdk = 26
        targetSdk = 36
        versionCode = ciVersionCode ?: fallbackVersionCode
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseKeystorePath!!)
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            // R8: code shrinking + optimisation + obfuscation, then resource shrinking on top (which
            // requires minification). App-specific keep rules live in proguard-rules.pro; Room,
            // Compose, lifecycle, AppCompat and coroutines ship their own consumer rules.
            // Signed only when the FITVIET_* signing values above are present; otherwise the
            // release build is left unsigned (CI on pull requests, local checks).
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        // P1-13: what :macrobenchmark measures. Same code and R8 setup as release, but signed with
        // the debug key so it installs anywhere, and under its own package so a benchmark run never
        // replaces (or wipes) a development or personal install.
        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            applicationIdSuffix = ".benchmark"
            matchingFallbacks += listOf("release")
            isDebuggable = false
        }
    }

    // The generated profile lives in the release source set; the benchmark build type measures the
    // same code, so it ships the same profile (BaselineProfileMode.Require in :macrobenchmark).
    sourceSets.getByName("benchmark") {
        baselineProfiles.directories += "src/release/generated/baselineProfiles"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // Warnings that existed when CI was introduced are recorded in lint-baseline.xml, so CI fails
    // only on new errors. Regenerate it with `./gradlew updateLintBaseline` only to shrink it after
    // fixing old issues, never to hide a new one.
    lint {
        baseline = file("lint-baseline.xml")
        abortOnError = true
        checkReleaseBuilds = true
        // Reports that a library's bundled lint checks were built for an older lint. Not actionable
        // here, and its message embeds machine-specific cache paths, so it cannot be baselined.
        disable += "ObsoleteLintCustomCheck"
    }
}

// P1-13: java.time value types are immutable; tell the Compose compiler so composables taking them
// can skip recomposition (see compose_stability.conf).
composeCompiler {
    stabilityConfigurationFiles.add(rootProject.layout.projectDirectory.file("compose_stability.conf"))
}

// P1-13: the baselineprofile plugin adds a `nonMinifiedRelease` build type that the generator in
// :baselineprofile installs and drives. Give it its own package too, so generating a profile on a
// shared device never replaces a development or personal install of com.fitviet.app.
androidComponents {
    onVariants(selector().withBuildType("nonMinifiedRelease")) { variant ->
        variant.applicationId.set("com.fitviet.app.baselineprofile")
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
    // P1-10 Health Connect (optional sync of workouts and weight; see health/).
    implementation(libs.androidx.health.connect)
    // P1-15 crash reports: ACRA dialog + email hand-off only (no acra-http, no INTERNET permission).
    // ACRA publishes the AutoService *annotation processor* (and Guava through it) as a runtime
    // dependency. Its service files are generated when ACRA itself is built, so the processor is
    // dead weight in the APK and breaks R8 (missing javax.annotation.processing classes).
    implementation(libs.acra.mail) { exclude(group = "com.google.auto.service", module = "auto-service") }
    implementation(libs.acra.dialog) { exclude(group = "com.google.auto.service", module = "auto-service") }
    // P1-13 splash screen + installs the bundled baseline profile on devices without Play.
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.profileinstaller)
    baselineProfile(project(":baselineprofile"))
    // W2-A home-screen widgets (widget/): Glance, plus WorkManager for the midnight refresh.
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.work.runtime)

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
    // P0-2 — FitVietMigrationTest runs the real Room Migration objects against a real SQLite
    // database on the JVM (through a tiny SupportSQLiteDatabase adapter), without Robolectric.
    testImplementation("org.xerial:sqlite-jdbc:3.41.2.2")
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
}

// Motion spec tests read the bundled spec files and catalog from the source tree: make them test
// inputs so editing only JSON re-runs the tests instead of reporting them up to date.
tasks.withType<Test>().configureEach {
    inputs.dir("src/main/assets/motion").withPropertyName("motionSpecs").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file("src/main/assets/exercises/catalog.json").withPropertyName("exerciseCatalog").withPathSensitivity(PathSensitivity.RELATIVE)
}
