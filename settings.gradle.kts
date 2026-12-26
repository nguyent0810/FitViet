pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "FitViet"
include(":app")
// P1-13 performance: baseline profile generator and macrobenchmarks (run on a device, not in CI).
include(":baselineprofile")
include(":macrobenchmark")
