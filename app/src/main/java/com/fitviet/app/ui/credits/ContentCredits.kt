package com.fitviet.app.ui.credits

import org.json.JSONObject

/** Path of the exercise-media attribution file inside the APK's assets. */
const val EXERCISE_MEDIA_CREDITS_ASSET = "credits/exercise_media.json"

/**
 * Licence id of the illustrations FitViet drew itself (tools/exercise-media/generated: a parametric figure
 * rendered from pose keyframes). They are not third-party works, so they carry no external licence or source
 * link; the credits screen lists them in their own "Hình minh hoạ do FitViet tạo" section.
 */
const val OWN_WORK_LICENSE_ID = "Own work (FitViet)"

/** A licence referenced by one or more credited files, keyed by its short id (e.g. "CC BY-SA 3.0"). */
data class CreditLicense(val id: String, val name: String, val url: String)

/**
 * Attribution for one bundled exercise image (`res/drawable-nodpi/<file>`). [modified] is always true
 * for the current set: every file was cropped, scaled and converted, which CC BY-SA requires us to say.
 */
data class MediaCredit(
    val file: String,
    val exercises: List<String>,
    val author: String,
    val authorUrl: String?,
    val licenseId: String,
    val provider: String,
    val source: String,
    val originalUrl: String,
    val modified: Boolean,
    val changes: String,
    val note: String?,
) {
    /** True for FitViet's own generated drawings ([OWN_WORK_LICENSE_ID]). */
    val isOwnWork: Boolean get() = licenseId == OWN_WORK_LICENSE_ID
}

data class ExerciseMediaCredits(val licenses: Map<String, CreditLicense>, val files: List<MediaCredit>) {
    /** Third-party files grouped by licence, licences in id order, files in exercise-name order inside each
     * group. FitViet's own drawings are excluded: see [ownWork]. */
    fun groupedByLicense(): List<Pair<CreditLicense, List<MediaCredit>>> =
        files.filterNot { it.isOwnWork }.groupBy { it.licenseId }
            .toSortedMap()
            .map { (id, credits) ->
                val license = licenses[id] ?: CreditLicense(id = id, name = id, url = "")
                license to credits.sortedBy { it.exercises.firstOrNull().orEmpty() }
            }

    /** FitViet's own generated drawings, in exercise-name order. */
    fun ownWork(): List<MediaCredit> = files.filter { it.isOwnWork }.sortedBy { it.exercises.firstOrNull().orEmpty() }

    /** Distinct exercise names illustrated by FitViet's own drawings (each exercise ships two frames). */
    fun ownWorkExercises(): List<String> = ownWork().flatMap { it.exercises }.distinct().sorted()

    companion object {
        val Empty = ExerciseMediaCredits(emptyMap(), emptyList())

        /** Parses `assets/credits/exercise_media.json`. Throws [org.json.JSONException] on malformed input. */
        fun parse(json: String): ExerciseMediaCredits {
            val root = JSONObject(json)
            val licensesJson = root.getJSONObject("licenses")
            val licenses = licensesJson.keys().asSequence().associateWith { id ->
                val l = licensesJson.getJSONObject(id)
                CreditLicense(id = id, name = l.getString("name"), url = l.getString("url"))
            }
            val filesJson = root.getJSONArray("files")
            val files = (0 until filesJson.length()).map { i ->
                val f = filesJson.getJSONObject(i)
                val exercises = f.getJSONArray("exercises")
                MediaCredit(
                    file = f.getString("file"),
                    exercises = (0 until exercises.length()).map { exercises.getString(it) },
                    author = f.getString("author"),
                    authorUrl = f.optStringOrNull("authorUrl"),
                    licenseId = f.getString("license"),
                    provider = f.getString("provider"),
                    source = f.getString("source"),
                    originalUrl = f.getString("originalUrl"),
                    modified = f.getBoolean("modified"),
                    changes = f.getString("changes"),
                    note = f.optStringOrNull("note"),
                )
            }
            return ExerciseMediaCredits(licenses, files)
        }

        private fun JSONObject.optStringOrNull(key: String): String? =
            if (!has(key) || isNull(key)) null else getString(key).takeIf { it.isNotBlank() }
    }
}

/** A bundled font and its licence. Font names and copyright lines are proper nouns, not translated. */
data class FontCredit(val name: String, val copyright: String, val projectUrl: String)

const val OFL_NAME = "SIL Open Font License 1.1"
const val OFL_URL = "https://openfontlicense.org/"

/** Mirrors licenses/fonts/OFL-*.txt (the full licence texts ship in the repo). */
val BUNDLED_FONTS: List<FontCredit> = listOf(
    FontCredit("Anton", "Copyright 2020 The Anton Project Authors", "https://github.com/googlefonts/AntonFont"),
    FontCredit("Archivo", "Copyright 2020 The Archivo Project Authors", "https://github.com/Omnibus-Type/Archivo"),
    FontCredit("Be Vietnam Pro", "Copyright 2021 The Be Vietnam Pro Project Authors", "https://github.com/bettergui/BeVietnamPro"),
    FontCredit("Bricolage Grotesque", "Copyright 2022 The Bricolage Grotesque Project Authors", "https://github.com/ateliertriay/bricolage"),
)
