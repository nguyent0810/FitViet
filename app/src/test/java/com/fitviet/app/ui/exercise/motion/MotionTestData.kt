package com.fitviet.app.ui.exercise.motion

import com.fitviet.app.data.local.seed.ExerciseCatalog
import com.fitviet.app.data.local.seed.SeedData
import java.io.File

/** The shipped spec files and catalog, read from the source tree (unit tests run in the module directory). */
object MotionTestData {
    private val specDir = File("src/main/assets/motion/specs")

    fun files(): Map<String, String> =
        specDir.listFiles { f -> f.name.endsWith(".json") }.orEmpty().associate { it.name to it.readText() }

    val library: MotionLibraryData by lazy { MotionLibraryJson.merge(files()) }

    fun entries(): List<MotionEntry> = library.entries.values.toList()

    /** Every catalog row (Kotlin seeds with their overlay + JSON-only exercises) as a [MotionRow]. */
    val rows: List<MotionRow> by lazy {
        val catalog = ExerciseCatalog.parse(File("src/main/assets/${ExerciseCatalog.ASSET_PATH}").readText())
        catalog.seedRows(SeedData.exercises).mapNotNull { MotionRow.of(it) }
    }

    /** One catalog row's resolution: the request, the built spec, or why it failed. */
    class Resolved(val row: MotionRow, val request: PatternRequest?, val spec: MotionSpec?, val error: String?) {
        val ok: Boolean get() = spec != null
    }

    private val cache: List<Resolved> by lazy {
        rows.map { row ->
            val req = MotionDerivation.resolve(row, library.entries)
            if (req == null) {
                Resolved(row, null, null, "no pattern")
            } else {
                try {
                    Resolved(row, req, MotionPatterns.build(req), null)
                } catch (e: IllegalArgumentException) {
                    Resolved(row, req, null, e.message)
                } catch (e: RuntimeException) {
                    Resolved(row, req, null, "${e::class.simpleName}: ${e.message}")
                }
            }
        }
    }

    fun resolved(): List<Resolved> = cache
}
