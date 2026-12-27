package com.fitviet.app.ui.exercise.motion

import android.content.Context
import com.fitviet.app.domain.MuscleRegion
import java.util.concurrent.ConcurrentHashMap
import org.json.JSONArray
import org.json.JSONObject

/** One exercise's animation entry: which seed exercise (by Vietnamese name) and the template request. */
data class MotionEntry(val exercise: String, val request: PatternRequest)

/**
 * Parses `assets/motion/exercises.json`. Every entry names a movement pattern plus optional body
 * position, implement, parameter overrides, muscles (MuscleRegion names) and camera:
 *
 * ```json
 * { "version": 1, "exercises": [
 *   { "exercise": "Squat tạ đòn", "id": "back_squat", "pattern": "squat", "implement": "barbell",
 *     "params": { "barPosition": "back", "depth": 45, "ecc": 2.0 },
 *     "primary": ["QUADS", "GLUTES"], "camera": { "yaw": 22, "pitch": 8 } } ] }
 * ```
 * Unknown patterns, positions, implements or muscle names are errors (fail loudly at test time, not
 * silently at runtime).
 */
object MotionLibraryJson {
    const val VERSION = 1

    fun parse(text: String): List<MotionEntry> {
        val root = JSONObject(text)
        val version = root.optInt("version", 0)
        require(version == VERSION) { "motion library version $version, expected $VERSION" }
        val list = root.getJSONArray("exercises")
        return (0 until list.length()).map { parseEntry(list.getJSONObject(it)) }
    }

    fun parseEntry(o: JSONObject): MotionEntry {
        val exercise = o.getString("exercise")
        val id = o.optString("id", exercise)
        val patternKey = o.getString("pattern")
        val pattern = requireNotNull(MovementPattern.of(patternKey)) { "$id: unknown pattern '$patternKey'" }
        val position = o.optStringOrNull("position")?.let { requireNotNull(BodyPosition.of(it)) { "$id: unknown position '$it'" } }
        val implement = o.optStringOrNull("implement")?.let { requireNotNull(Implement.of(it)) { "$id: unknown implement '$it'" } }
        val params = o.optJSONObject("params")?.let { p ->
            p.keys().asSequence().associateWith { k ->
                when (val v = p.get(k)) {
                    is Number -> v.toFloat()
                    is String -> v
                    is Boolean -> v
                    else -> throw IllegalArgumentException("$id: param '$k' must be a number, word or boolean")
                }
            }
        } ?: emptyMap()
        val camera = o.optJSONObject("camera")?.let { c ->
            val d = Camera()
            Camera(yaw = c.optDouble("yaw", d.yaw.toDouble()).toFloat(), pitch = c.optDouble("pitch", d.pitch.toDouble()).toFloat())
        }
        return MotionEntry(
            exercise = exercise,
            request = PatternRequest(
                id = id,
                pattern = pattern,
                position = position,
                implement = implement,
                params = MotionParams(params),
                primary = o.optJSONArray("primary")?.toRegions(id),
                secondary = o.optJSONArray("secondary")?.toRegions(id),
                camera = camera,
            ),
        )
    }

    private fun JSONObject.optStringOrNull(key: String): String? = if (has(key) && !isNull(key)) getString(key) else null

    private fun JSONArray.toRegions(id: String): Set<MuscleRegion> = (0 until length()).mapTo(LinkedHashSet()) { i ->
        val name = getString(i)
        requireNotNull(MuscleRegion.entries.firstOrNull { it.name == name }) { "$id: unknown muscle '$name'" }
    }
}

/**
 * Process-wide registry of exercise animations, loaded once from assets. Specs are built lazily per
 * exercise and cached (building one solves a few dozen poses: well under a millisecond).
 */
object MotionLibrary {
    const val ASSET = "motion/exercises.json"

    @Volatile private var entries: Map<String, MotionEntry>? = null
    private val runtimes = ConcurrentHashMap<String, MotionRuntime>()

    fun load(context: Context): Map<String, MotionEntry> {
        entries?.let { return it }
        synchronized(this) {
            entries?.let { return it }
            val text = context.applicationContext.assets.open(ASSET).bufferedReader().use { it.readText() }
            val parsed = MotionLibraryJson.parse(text).associateBy { it.exercise }
            entries = parsed
            return parsed
        }
    }

    /** The animation for the exercise with this Vietnamese name, or null when it has none yet. */
    fun runtimeFor(context: Context, exerciseNameVi: String): MotionRuntime? {
        runtimes[exerciseNameVi]?.let { return it }
        val entry = load(context)[exerciseNameVi] ?: return null
        return runtimes.getOrPut(exerciseNameVi) { MotionRuntime(MotionPatterns.build(entry.request)) }
    }
}
