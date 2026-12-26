package com.fitviet.app.domain

import org.json.JSONArray
import org.json.JSONObject

/** One exercise target inside a [ProgramTransferDay]. Identified by [nameVi], not a database id —
 * ids aren't portable across installs; the importing device resolves names against its own
 * exercise library (see `ProgramRepository.importProgram`). */
data class ProgramTransferExercise(
    val nameVi: String,
    val targetSets: Int,
    val targetRepsMin: Int,
    val targetRepsMax: Int,
)

data class ProgramTransferDay(
    /** ISO day-of-week value: 1=Monday..7=Sunday, same convention as [ProgramDayEntity][com.fitviet.app.data.local.entity.ProgramDayEntity]. */
    val dayOfWeek: Int,
    val titleVi: String,
    val isRestDay: Boolean,
    val exercises: List<ProgramTransferExercise>,
)

data class ProgramTransferData(
    val titleVi: String,
    val durationWeeks: Int,
    val sessionsPerWeek: Int,
    val level: String,
    val equipment: String,
    val days: List<ProgramTransferDay>,
    /** Redesign Gate 2b — [TrainingGoal]/[SplitTemplate] `.name`, the same generation-input columns
     * [com.fitviet.app.data.local.entity.ProgramEntity.goal]/`.splitTemplate` carry. Optional (not
     * present in a pre-Gate-2b export, or a hand-crafted file) so [decode] doesn't reject those —
     * `RoomProgramRepository.importTransaction` falls back to `ProgramEntity`'s own defaults
     * (HYPERTROPHY/FULL_BODY) when either is null, exactly as a fresh row would without this gate. */
    val goal: String? = null,
    val splitTemplate: String? = null,
    /** W2-I — the built-in program this file was exported from ([ProgramPreset.key]), so the
     * receiver shows its localized title and generates it with the full preset. Null for an
     * imported program re-shared, and in files from before W2-I. */
    val presetKey: String? = null,
)

/** W2-I — what [ProgramTransfer.inspect] found in a file. */
sealed interface ProgramFileContent {
    data class Valid(val data: ProgramTransferData) : ProgramFileContent

    /** Not a FitViet program, or one with missing/nonsensical fields. */
    data object Invalid : ProgramFileContent

    /** A FitViet program written by a newer app ([version] > [ProgramTransfer.SCHEMA_VERSION]):
     * the user should update the app rather than get a half-read program. */
    data class NewerVersion(val version: Int) : ProgramFileContent
}

/**
 * JSON encode/decode for a program's real weekly schedule (feature #1: export/import via the
 * Android share sheet). Pure and framework-free so the round-trip is directly unit-testable, and
 * so [decode] can be exercised against malformed/adversarial input without any Room or Android
 * dependency — the input crosses a real trust boundary (a file the user picked, which may have
 * come from another app or another person entirely).
 */
object ProgramTransfer {
    private const val FORMAT_TAG = "fitviet-program-v1"

    /** W2-I — version of the fields inside [FORMAT_TAG]. 1 = files without the field (before
     * W2-I); 2 adds `schemaVersion` and the optional `presetKey`. Bump it when a change would make
     * an older app misread a file; older apps then say "update FitViet" instead of importing junk. */
    const val SCHEMA_VERSION = 2

    fun encode(data: ProgramTransferData): String {
        val root = JSONObject()
        root.put("format", FORMAT_TAG)
        root.put("schemaVersion", SCHEMA_VERSION)
        data.presetKey?.let { root.put("presetKey", it) }
        root.put("titleVi", data.titleVi)
        root.put("durationWeeks", data.durationWeeks)
        root.put("sessionsPerWeek", data.sessionsPerWeek)
        root.put("level", data.level)
        root.put("equipment", data.equipment)
        data.goal?.let { root.put("goal", it) }
        data.splitTemplate?.let { root.put("splitTemplate", it) }
        root.put(
            "days",
            JSONArray().apply {
                data.days.forEach { day ->
                    put(
                        JSONObject().apply {
                            put("dayOfWeek", day.dayOfWeek)
                            put("titleVi", day.titleVi)
                            put("isRestDay", day.isRestDay)
                            put(
                                "exercises",
                                JSONArray().apply {
                                    day.exercises.forEach { exercise ->
                                        put(
                                            JSONObject().apply {
                                                put("nameVi", exercise.nameVi)
                                                put("targetSets", exercise.targetSets)
                                                put("targetRepsMin", exercise.targetRepsMin)
                                                put("targetRepsMax", exercise.targetRepsMax)
                                            },
                                        )
                                    }
                                },
                            )
                        },
                    )
                }
            },
        )
        return root.toString(2)
    }

    /**
     * Returns null for anything that isn't a well-formed FitViet program export: invalid JSON,
     * missing/wrong-typed fields, a missing/mismatched [FORMAT_TAG], a `dayOfWeek` outside 1..7
     * (would otherwise crash later at `DayOfWeek.of()` inside [ProgramScheduleCalculator.build]
     * once the bad row reached the schedule screen), a duplicate `dayOfWeek` (would violate
     * `ProgramDayEntity`'s unique `(programId, dayOfWeek)` index mid-import), or content that
     * decodes structurally but is nonsensical — non-positive `durationWeeks`/`sessionsPerWeek`,
     * blank names, non-positive `targetSets`/`targetRepsMin`, `targetRepsMin > targetRepsMax`, a
     * training day with no exercises, or a rest day with exercises, or a present-but-unrecognized
     * `goal`/`splitTemplate` (or `splitTemplate` == CUSTOM). Not rejected: a program with zero days — a legitimate empty schedule (see `ProgramRepository.exportProgram`'s doc
     * comment), just not a useful one until edited. Catches broadly on purpose — this parses
     * arbitrary external content, not internal app state.
     */
    fun decode(json: String): ProgramTransferData? = (inspect(json) as? ProgramFileContent.Valid)?.data

    /** W2-I — [decode] plus the reason a file can't be imported: a file from a newer app version
     * ([ProgramFileContent.NewerVersion]) is told apart from a broken one. */
    fun inspect(json: String): ProgramFileContent {
        val root = try {
            JSONObject(json)
        } catch (e: Exception) {
            return ProgramFileContent.Invalid
        }
        if (root.optString("format") != FORMAT_TAG) return ProgramFileContent.Invalid
        val version = if (root.has("schemaVersion")) {
            (root.opt("schemaVersion") as? Number)?.toInt()?.takeIf { it >= 1 } ?: return ProgramFileContent.Invalid
        } else {
            1
        }
        if (version > SCHEMA_VERSION) return ProgramFileContent.NewerVersion(version)
        return decodeFields(root)?.let(ProgramFileContent::Valid) ?: ProgramFileContent.Invalid
    }

    private fun decodeFields(root: JSONObject): ProgramTransferData? = try {
        run {
            val days = root.getJSONArray("days").let { daysArray ->
                List(daysArray.length()) { i ->
                    val dayObj = daysArray.getJSONObject(i)
                    val exercisesArray = dayObj.optJSONArray("exercises") ?: JSONArray()
                    val exercises = List(exercisesArray.length()) { j ->
                        val exerciseObj = exercisesArray.getJSONObject(j)
                        ProgramTransferExercise(
                            nameVi = exerciseObj.getString("nameVi"),
                            targetSets = exerciseObj.getInt("targetSets"),
                            targetRepsMin = exerciseObj.getInt("targetRepsMin"),
                            targetRepsMax = exerciseObj.getInt("targetRepsMax"),
                        )
                    }
                    ProgramTransferDay(
                        dayOfWeek = dayObj.getInt("dayOfWeek"),
                        titleVi = dayObj.getString("titleVi"),
                        isRestDay = dayObj.getBoolean("isRestDay"),
                        exercises = exercises,
                    )
                }
            }
            val titleVi = root.getString("titleVi")
            val durationWeeks = root.getInt("durationWeeks")
            val sessionsPerWeek = root.getInt("sessionsPerWeek")
            val level = root.getString("level")
            val equipment = root.getString("equipment")
            // Redesign Gate 2b — optional (absent in a pre-2b export or a hand-crafted file, see
            // ProgramTransferData's own doc). If present, must resolve to a real enum value the
            // generator can use — CUSTOM is rejected specifically, since it requires
            // customSplitDays a plain program transfer never carries, and generateFromProgram would
            // otherwise crash trying to generate from it.
            val goal = if (root.has("goal")) root.getString("goal") else null
            val splitTemplate = if (root.has("splitTemplate")) root.getString("splitTemplate") else null
            // Unknown keys (a preset this build doesn't ship) are dropped, not rejected: the
            // program still imports from its own stored values.
            val presetKey = root.optString("presetKey").takeIf { it.isNotBlank() && ProgramPresets.forKey(it) != null }

            val dayOfWeekValues = days.map { it.dayOfWeek }
            val isValid = dayOfWeekValues.all { it in 1..7 } &&
                dayOfWeekValues.size == dayOfWeekValues.distinct().size &&
                titleVi.isNotBlank() && level.isNotBlank() && equipment.isNotBlank() &&
                durationWeeks > 0 && sessionsPerWeek > 0 &&
                (goal == null || TrainingGoal.entries.any { it.name == goal }) &&
                (splitTemplate == null || SplitTemplate.entries.any { it.name == splitTemplate && it != SplitTemplate.CUSTOM }) &&
                days.all { day ->
                    day.titleVi.isNotBlank() &&
                        (if (day.isRestDay) day.exercises.isEmpty() else day.exercises.isNotEmpty()) &&
                        day.exercises.all { exercise ->
                            exercise.nameVi.isNotBlank() &&
                                exercise.targetSets > 0 &&
                                exercise.targetRepsMin > 0 &&
                                exercise.targetRepsMin <= exercise.targetRepsMax
                        }
                }

            if (isValid) {
                ProgramTransferData(
                    titleVi = titleVi,
                    durationWeeks = durationWeeks,
                    sessionsPerWeek = sessionsPerWeek,
                    level = level,
                    equipment = equipment,
                    days = days,
                    goal = goal,
                    splitTemplate = splitTemplate,
                    presetKey = presetKey,
                )
            } else {
                null
            }
        }
    } catch (e: Exception) {
        null
    }
}
