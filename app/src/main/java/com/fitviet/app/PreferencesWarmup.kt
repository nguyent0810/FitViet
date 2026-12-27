package com.fitviet.app

import android.content.Context
import java.io.File
import kotlin.concurrent.thread

/**
 * W3-D start-up: the first read of a SharedPreferences file blocks until its XML is loaded. Several
 * are first read on the main thread while the first frame is composed (feedback/haptics, skills,
 * highlights, legal...), which StrictMode flagged as main-thread disk reads on a cold start. This
 * asks for every existing preferences file from a background thread as the process starts, so the
 * framework's own background load is done by the time the UI reads them. Files that do not exist
 * yet are asked for too ([READ_AT_START]): otherwise the main thread still pays for resolving their
 * path. Nothing is written here, and a wrong name only means that file is not warmed.
 */
internal object PreferencesWarmup {
    fun start(context: Context) {
        val appContext = context.applicationContext
        thread(name = "prefs-warmup", priority = Thread.NORM_PRIORITY - 1) {
            runCatching {
                val onDisk = File(appContext.applicationInfo.dataDir, "shared_prefs")
                    .listFiles { file -> file.name.endsWith(SUFFIX) }
                    ?.map { file -> file.name.removeSuffix(SUFFIX) }
                    .orEmpty()
                (READ_AT_START + onDisk).distinct().forEach { name ->
                    appContext.getSharedPreferences(name, Context.MODE_PRIVATE).all
                }
            }
        }
    }

    private const val SUFFIX = ".xml"

    /** Files the first screens read on the main thread (see each store's PREFS_NAME/FILE). */
    private val READ_AT_START = listOf(
        "display", "feedback", "skills", "week_streak", "highlights", "legal", "help", "goal",
        "programs", "workout_player", "crash_reporting", "health_connect",
    )
}
