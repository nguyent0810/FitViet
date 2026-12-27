package com.fitviet.app.ui.exercise.motion

import android.content.Context
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.domain.MuscleRegion
import java.util.concurrent.ConcurrentHashMap
import org.json.JSONArray
import org.json.JSONObject

/**
 * One exercise's animation entry: which library exercise (by its stable `catalogKey`, see
 * assets/exercises/catalog.json), its Vietnamese name for humans, and the template request.
 */
data class MotionEntry(val key: String, val nameVi: String, val request: PatternRequest)

/** One spec file: its explicit entries and its documented `unsupported` keys (key → reason). */
data class MotionSpecFile(val entries: List<MotionEntry>, val unsupported: Map<String, String>)

/** All spec files merged: explicit entries by catalog key, and the documented unsupported keys. */
data class MotionLibraryData(val entries: Map<String, MotionEntry>, val unsupported: Map<String, String>)

/**
 * Parses the spec files in `assets/motion/specs/` (one per pattern group). Every entry names a movement pattern plus optional body
 * position, implement, parameter overrides, muscles (MuscleRegion names) and camera:
 *
 * ```json
 * { "version": 1, "exercises": [
 *   { "key": "barbell-squat", "nameVi": "Squat tạ đòn", "id": "back_squat", "pattern": "squat", "implement": "barbell",
 *     "params": { "barPosition": "back", "depth": 45, "ecc": 2.0 },
 *     "primary": ["QUADS", "GLUTES"], "camera": { "yaw": 22, "pitch": 8 } } ] }
 * ```
 * Unknown patterns, positions, implements or muscle names are errors (fail loudly at test time, not
 * silently at runtime).
 */
object MotionLibraryJson {
    const val VERSION = 1

    fun parse(text: String): List<MotionEntry> = parseFile(text).entries

    fun parseFile(text: String): MotionSpecFile {
        val root = JSONObject(text)
        val version = root.optInt("version", 0)
        require(version == VERSION) { "motion library version $version, expected $VERSION" }
        val list = root.optJSONArray("exercises") ?: JSONArray()
        val entries = (0 until list.length()).map { parseEntry(list.getJSONObject(it)) }
        val unsupported = LinkedHashMap<String, String>()
        root.optJSONArray("unsupported")?.let { u ->
            for (i in 0 until u.length()) {
                val o = u.getJSONObject(i)
                unsupported[o.getString("key")] = o.optString("reason", "")
            }
        }
        return MotionSpecFile(entries, unsupported)
    }

    /** Merges spec files (name → JSON text). A catalog key defined twice, in one file or across files, is an error. */
    fun merge(files: Map<String, String>): MotionLibraryData {
        val entries = LinkedHashMap<String, MotionEntry>()
        val unsupported = LinkedHashMap<String, String>()
        val origin = HashMap<String, String>()
        for ((name, text) in files.toSortedMap()) {
            val file = try {
                parseFile(text)
            } catch (e: Exception) {
                throw IllegalArgumentException("$name: ${e.message}", e)
            }
            for (e in file.entries) {
                origin[e.key]?.let { throw IllegalArgumentException("duplicate catalogKey '${e.key}' in $name (already in $it)") }
                origin[e.key] = name
                entries[e.key] = e
            }
            for ((k, reason) in file.unsupported) {
                require(k !in unsupported) { "duplicate unsupported key '$k' in $name" }
                unsupported[k] = reason
            }
        }
        return MotionLibraryData(entries, unsupported)
    }

    fun parseEntry(o: JSONObject): MotionEntry {
        val key = o.getString("key")
        val id = o.optString("id", key)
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
        val equipment = o.optJSONArray("equipment")?.let { a ->
            (0 until a.length()).mapTo(LinkedHashSet()) { i -> requireNotNull(Implement.of(a.getString(i))) { "$id: unknown equipment '${a.getString(i)}'" } }
        } ?: emptySet()
        val camera = o.optJSONObject("camera")?.let { c ->
            val d = Camera()
            Camera(yaw = c.optDouble("yaw", d.yaw.toDouble()).toFloat(), pitch = c.optDouble("pitch", d.pitch.toDouble()).toFloat())
        }
        return MotionEntry(
            key = key,
            nameVi = o.optString("nameVi", key),
            request = PatternRequest(
                id = id,
                pattern = pattern,
                position = position,
                implement = implement,
                params = MotionParams(params),
                primary = o.optJSONArray("primary")?.toRegions(id),
                secondary = o.optJSONArray("secondary")?.toRegions(id),
                camera = camera,
                equipment = equipment,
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
 * Process-wide registry of exercise animations, loaded once from `assets/motion/specs/`. Specs are
 * built lazily per exercise and cached (building one solves a few dozen poses: well under a
 * millisecond). Rows without an explicit entry are derived from their catalog fields
 * ([MotionDerivation]); keys on a spec file's `unsupported` list have no animation yet.
 */
object MotionLibrary {
    const val SPEC_DIR = "motion/specs"

    @Volatile private var data: MotionLibraryData? = null
    private val runtimes = ConcurrentHashMap<String, MotionRuntime>()

    fun load(context: Context): MotionLibraryData {
        data?.let { return it }
        synchronized(this) {
            data?.let { return it }
            val assets = context.applicationContext.assets
            val names = assets.list(SPEC_DIR).orEmpty().filter { it.endsWith(".json") }
            val texts = names.associateWith { n -> assets.open("$SPEC_DIR/$n").bufferedReader().use { it.readText() } }
            val parsed = MotionLibraryJson.merge(texts)
            data = parsed
            return parsed
        }
    }

    /** The animation for the exercise with this catalog key when it has an explicit entry, else null. */
    fun runtimeFor(context: Context, catalogKey: String): MotionRuntime? {
        runtimes[catalogKey]?.let { return it }
        val entry = load(context).entries[catalogKey] ?: return null
        return runtimes.getOrPut(catalogKey) { MotionRuntime(MotionPatterns.build(entry.request)) }
    }

    /** The animation for a library exercise: explicit or derived from its catalog fields; null when unsupported. */
    fun runtimeFor(context: Context, exercise: ExerciseEntity): MotionRuntime? {
        val row = MotionRow.of(exercise) ?: return null
        runtimes[row.key]?.let { return it }
        val lib = load(context)
        if (row.key in lib.unsupported) return null
        val req = MotionDerivation.resolve(row, lib.entries) ?: return null
        val spec = try {
            MotionPatterns.build(req)
        } catch (_: IllegalArgumentException) {
            return null
        }
        return runtimes.getOrPut(row.key) { MotionRuntime(spec) }
    }
}
