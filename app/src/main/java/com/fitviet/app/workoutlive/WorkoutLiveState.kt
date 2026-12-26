package com.fitviet.app.workoutlive

/**
 * W1-B — what the "buổi tập đang diễn ra" notification shows, decoupled from the workout screen.
 *
 * [com.fitviet.app.ui.workout.WorkoutViewModel] turns its UI state into one of these (see
 * [WorkoutLiveStateMapper]) and hands it to a [WorkoutLiveSink] whenever something the notification
 * shows changes. It is event driven: the countdown and the elapsed time are drawn by the system
 * chronometer from the two clock anchors below, so nothing has to tick while the app is in the
 * background, and the notification keeps counting after the process is killed.
 *
 * Clock anchors are on the `SystemClock.elapsedRealtime` clock (the one the ViewModel and the rest
 * alarm use), never the wall clock, so a clock change mid-rest can't move the deadline. The
 * notification layer converts them to wall time when it renders.
 */
sealed interface WorkoutLiveState {
    /** The session's title, e.g. "Thân trên A". */
    val sessionTitle: String

    /** Set rows logged so far / all set rows of the session (warm-ups included). */
    val doneSets: Int
    val totalSets: Int

    /** Set rows per block, in order: the progress bar's segments (one per exercise or superset). */
    val blockSetCounts: List<Int>

    /** `elapsedRealtime` the session started at (the elapsed-time chronometer's base). */
    val sessionStartElapsedMillis: Long

    /** Logging a set. [current] is null when there is nothing to log right now (an empty free
     * session, or a superset block that is done and waits for "next"). */
    data class Working(
        override val sessionTitle: String,
        override val doneSets: Int,
        override val totalSets: Int,
        override val blockSetCounts: List<Int>,
        override val sessionStartElapsedMillis: Long,
        val current: LiveSetInfo?,
    ) : WorkoutLiveState

    /** Resting until [restEndsAtElapsedMillis]; [next] is what comes after the rest. */
    data class Resting(
        override val sessionTitle: String,
        override val doneSets: Int,
        override val totalSets: Int,
        override val blockSetCounts: List<Int>,
        override val sessionStartElapsedMillis: Long,
        val restEndsAtElapsedMillis: Long,
        val restTotalSeconds: Int,
        val next: LiveSetInfo?,
        /** Rest between superset rounds (the screen has its own rest controls for it). */
        val isSupersetRest: Boolean = false,
    ) : WorkoutLiveState {
        /** The state once this rest is over, used when the rest ran out (or was skipped) while
         * nobody was around to publish a fresh state, e.g. after the process was killed. */
        fun afterRest(): Working = Working(sessionTitle, doneSets, totalSets, blockSetCounts, sessionStartElapsedMillis, next)

        /** "+15 giây" applied without the ViewModel: from now if the deadline already slipped past. */
        fun extendedBy(deltaMillis: Long, nowElapsedMillis: Long): Resting = copy(
            restEndsAtElapsedMillis = maxOf(restEndsAtElapsedMillis, nowElapsedMillis) + deltaMillis,
            restTotalSeconds = restTotalSeconds + (deltaMillis / 1_000L).toInt(),
        )
    }
}

/** One set as the notification describes it: "Set 3/4 · 60 kg × 8". */
data class LiveSetInfo(
    val exerciseNameVi: String,
    val exerciseNameEn: String,
    /** 1-based number of this set within its exercise (round for a superset), and how many there are. */
    val setNumber: Int,
    val setCount: Int,
    val weightKg: Double,
    val reps: Int,
    val isWarmup: Boolean = false,
    /** W2-G — a drop set; [setNumber] is then the working set it continues. */
    val isDrop: Boolean = false,
    /** A superset round counts rounds, not sets. */
    val isSupersetRound: Boolean = false,
)

/** The notification actions, as the receiver hands them to whoever owns the rest timer. */
interface WorkoutRestControls {
    /** "+15 giây". */
    fun addRestTime()

    /** "Bỏ qua". */
    fun skipRest()
}

/**
 * Where [com.fitviet.app.ui.workout.WorkoutViewModel] sends its live state. Behind an interface so
 * ViewModel tests record calls instead of posting notifications.
 */
interface WorkoutLiveSink {
    /** Shows (or updates) the notification for [state]. */
    fun publish(state: WorkoutLiveState)

    /** The session ended, was discarded or the screen went away: removes the notification. */
    fun clear()

    /** The running session's rest controls, for the notification actions; null when it goes away.
     * [owner] is the caller's identity so a late detach can't unhook a newer session. */
    fun attachControls(owner: Any, controls: WorkoutRestControls?)
}

/** No notification at all: tests and previews. */
object NoOpWorkoutLiveSink : WorkoutLiveSink {
    override fun publish(state: WorkoutLiveState) = Unit
    override fun clear() = Unit
    override fun attachControls(owner: Any, controls: WorkoutRestControls?) = Unit
}
