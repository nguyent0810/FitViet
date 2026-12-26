package com.fitviet.app.data.importer

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.room.withTransaction
import com.fitviet.app.data.local.FitVietDatabase
import com.fitviet.app.domain.CustomExerciseInput
import com.fitviet.app.domain.CustomExerciseRules
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A read file, ready for the review step. */
data class ImportPreview(
    val parsed: ParsedImport,
    val items: List<ImportReviewItem>,
    val library: List<LibraryExercise>,
    /** Session uuids of workouts in the file that are already in FitViet (imported before). */
    val existingSessionUuids: Set<String>,
) {
    /** Workouts the import would add. */
    val newWorkoutList: List<ImportedWorkout> =
        parsed.workouts.filter { ImportPlanner.sessionUuid(parsed.source, it) !in existingSessionUuids }
    val alreadyImported: Int get() = parsed.workouts.size - newWorkoutList.size
    val newWorkouts: Int get() = newWorkoutList.size

    /** Sets the import would add given [choices] (skipped exercises and known workouts left out). */
    fun setsToImport(choices: Map<String, ExerciseChoice>): Int =
        newWorkoutList.sumOf { w -> w.exercises.filter { choices[it.name] !is ExerciseChoice.Skip }.sumOf { it.sets.size } }
    val firstStartedAt: Long? get() = parsed.workouts.minOfOrNull { it.startedAt }
    val lastStartedAt: Long? get() = parsed.workouts.maxOfOrNull { it.startedAt }
}

sealed interface ImportReadResult {
    data class Ready(val preview: ImportPreview) : ImportReadResult

    data object UnknownFormat : ImportReadResult

    data object NoWorkouts : ImportReadResult

    data object TooLarge : ImportReadResult

    data object IoError : ImportReadResult
}

data class ImportResult(val sessions: Int, val sets: Int, val duplicates: Int, val createdExercises: Int)

/**
 * W3-G — Settings › Dữ liệu › Nhập từ Hevy/Strong. Reads a user-picked CSV ([read]), then writes
 * the reviewed result in one transaction ([import]): either everything lands or nothing does.
 */
class WorkoutImporter(
    private val context: Context,
    private val database: FitVietDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val parser = WorkoutCsvParser()

    suspend fun read(uri: Uri): ImportReadResult = withContext(ioDispatcher) {
        try {
            val text = readText(uri) ?: return@withContext ImportReadResult.TooLarge
            when (val outcome = parser.parse(text)) {
                ParseOutcome.UnknownFormat -> ImportReadResult.UnknownFormat
                ParseOutcome.NoWorkouts -> ImportReadResult.NoWorkouts
                is ParseOutcome.Parsed -> {
                    val library = loadLibrary()
                    val parsed = outcome.import
                    val existing = existingSessionUuids(parsed.workouts.map { ImportPlanner.sessionUuid(parsed.source, it) })
                    ImportReadResult.Ready(
                        ImportPreview(
                            parsed = parsed,
                            items = ImportPlanner.reviewItems(parsed, ExerciseMatcher(library)),
                            library = library,
                            existingSessionUuids = existing,
                        ),
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Could not read the import file", e)
            ImportReadResult.IoError
        }
    }

    /** Writes [preview] with the user's [choices] (by imported name) and weight [unit]. */
    suspend fun import(
        preview: ImportPreview,
        choices: Map<String, ExerciseChoice>,
        unit: WeightUnit,
        defaultTitle: String,
    ): ImportResult = withContext(ioDispatcher) {
        database.withTransaction {
            val now = clock()
            val exerciseDao = database.exerciseDao()
            val ids = HashMap<String, Long>()
            var created = 0
            for (item in preview.items) {
                when (val choice = choices[item.name] ?: ImportPlanner.defaultChoice(item.match)) {
                    is ExerciseChoice.Library -> ids[item.name] = choice.exerciseId
                    ExerciseChoice.CreateCustom -> {
                        val input = CustomExerciseInput(
                            name = item.name.trim().take(CustomExerciseRules.MAX_NAME_LENGTH),
                            muscleGroup = ImportPlanner.guessMuscleGroup(item.name),
                        )
                        ids[item.name] = exerciseDao.insert(CustomExerciseRules.toEntity(input).copy(updatedAt = now))
                        created++
                    }
                    ExerciseChoice.Skip -> Unit
                }
            }
            val parsed = preview.parsed
            val existing = existingSessionUuids(parsed.workouts.map { ImportPlanner.sessionUuid(parsed.source, it) })
            val batch = ImportPlanner.build(parsed, unit, ids, existing, defaultTitle, now)
            val sessionDao = database.workoutSessionDao()
            val setDao = database.setLogDao()
            for (planned in batch.sessions) {
                val sessionId = sessionDao.insert(planned.session)
                setDao.insertAll(planned.sets.map { it.copy(sessionId = sessionId) })
            }
            ImportResult(sessions = batch.sessions.size, sets = batch.setCount, duplicates = batch.duplicates, createdExercises = created)
        }
    }

    /** Null when the file is over [MAX_BYTES]: no workout export is that big, and reading it would
     * risk running out of memory. */
    private fun readText(uri: Uri): String? {
        val input = context.contentResolver.openInputStream(uri) ?: throw IOException("Provider returned no input stream")
        input.use { stream ->
            val bytes = stream.readNBytesCompat(MAX_BYTES + 1)
            if (bytes.size > MAX_BYTES) return null
            return String(bytes, Charsets.UTF_8)
        }
    }

    private fun java.io.InputStream.readNBytesCompat(limit: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        while (out.size() < limit) {
            val n = read(buffer, 0, minOf(buffer.size, limit - out.size()))
            if (n < 0) break
            out.write(buffer, 0, n)
        }
        return out.toByteArray()
    }

    private suspend fun loadLibrary(): List<LibraryExercise> =
        database.exerciseDao().getAllOnce().map { LibraryExercise(it.id, it.nameVi, it.nameEn) }

    private fun existingSessionUuids(uuids: List<String>): Set<String> {
        val found = HashSet<String>()
        uuids.distinct().chunked(SQL_CHUNK).forEach { chunk ->
            val placeholders = chunk.joinToString(",") { "?" }
            database.query("SELECT uuid FROM workout_sessions WHERE uuid IN ($placeholders)", chunk.toTypedArray()).use { c ->
                while (c.moveToNext()) found += c.getString(0)
            }
        }
        return found
    }

    private companion object {
        const val TAG = "WorkoutImporter"
        const val MAX_BYTES = 25 * 1024 * 1024
        const val SQL_CHUNK = 500
    }
}
